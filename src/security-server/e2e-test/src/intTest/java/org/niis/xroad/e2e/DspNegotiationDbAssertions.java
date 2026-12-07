/*
 * The MIT License
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.niis.xroad.e2e;

import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Record-level assertions against a Security Server's ds-control-plane database for one DSP exchange,
 * shared by the scenarios that verify negotiation and transfer state beyond HTTP status
 * ({@link SsProxyDspSelfCallTest}, {@link SsProxyDspRuntimeMemberTest}, {@link SsProxyDspEncodedMemberTest}).
 *
 * <p>The asserted shape: the consumer side negotiates as the sender member's derived participant context
 * ({@code consumerMemberCtxId}) and dials the provider member's derived context
 * ({@code providerMemberCtxId}) — the context ids come from the member ids, so no host-context
 * literal ever appears in a query. Each side persists its agreement copy scoped to its own context, and the
 * pair is grouped by the wire agreement id ({@code agr_agreement_id}) the copies share: two per-context
 * copies when the contexts differ, one converged row (the store's composite-key upsert) when a same-member
 * self-call puts both sides on one context.
 *
 * <p>The pair is identified by shape rather than by recency of creation, so a warm-cache rerun that reuses
 * an existing agreement is detected exactly as reliably as a freshly negotiated one. {@code HAVING COUNT(*) = 2}
 * matters as much as the ordinary-negotiation and asset-id filters: a cross-SS call to the same asset leaves a
 * single provider-side row on this control plane (its consumer row lives on the calling SS), which can outrank
 * the scenario's own pair by recency and starve the poll on an unrelated 1-row group. The scenario-unique
 * asset-id join rules out any other asset's own negotiation pair, including one that the ordinary-negotiation
 * filter would not catch on its own — e.g. {@link SsMonitoringTest}'s getSecurityServer* calls are builtin-service
 * requests, so under the current SYSTEM-context routing their consumer row's counterparty is already excluded by
 * that filter, but a future call shape that again slips past it would still be caught here. A management or
 * builtin-service request's consumer side always negotiates on the sender's own plain member context — identical
 * in shape to an ordinary request's — so only its counterparty is distinguishable there: the provider's per-server
 * SYSTEM DID, {@code did:web:{ss-host}:v1:system} ({@link org.niis.xroad.ds.identity.ParticipantIdentifierScheme#systemDid}).
 * The provider side of the same negotiation is the mirror image: this Security Server negotiates it on its own
 * {@code system} context ({@link org.niis.xroad.ds.identity.ParticipantIdentifierScheme#SYSTEM_SEGMENT}) rather than
 * a member context, while its counterparty is the consumer's ordinary member DID — indistinguishable from a real
 * negotiation by counterparty alone, so this side is excluded by its own participant context instead.
 */
final class DspNegotiationDbAssertions {

    private static final String TYPE_CONSUMER = "CONSUMER";
    private static final String TYPE_PROVIDER = "PROVIDER";

    /** A {@code createdAfter} baseline that every negotiation is newer than. */
    static final long NO_BASELINE = 0L;

    private static final int NEGOTIATION_STATE_FINALIZED = 1200;
    private static final int EXPECTED_NEGOTIATION_COUNT = 2;

    /** Column index of {@code agr_agreement_id} in the pair query's (state, type, context, wire-id) rows. */
    private static final int WIRE_AGREEMENT_ID_COLUMN = 3;

    /**
     * Excludes management and builtin-service negotiations: the consumer side by its counterparty's SYSTEM-DID
     * suffix, the provider side by its own {@code system} participant context. The {@code -mgmt}/{@code :mgmt}
     * clauses do not match anything this Security Server itself negotiates; they stay as a harmless defensive
     * check against a federation peer whose management negotiations still use the legacy suffixed context.
     *
     * <p>Because of this exclusion, this filter — and therefore {@link DspNegotiationDbAssertions} as a
     * whole, since every query in this class applies it — cannot be reused to assert on a real SYSTEM-routed
     * negotiation: such a negotiation would match zero rows here and any caller polling for it would time out
     * even on a successful negotiation. A test verifying SYSTEM-routed negotiations end-to-end needs a
     * different DB-assertion helper.
     */
    private static final String ORDINARY_NEGOTIATION_FILTER =
            "n.participant_context_id NOT LIKE '%-mgmt' AND n.counterparty_id NOT LIKE '%:mgmt' "
                    + "AND n.counterparty_id NOT LIKE '%:v1:system' AND n.participant_context_id != 'system'";

    /**
     * X-Road repurposes the EDC data plane as a standing message-exchange channel rather than a one-shot
     * dataset pull: a transfer reaching STARTED and staying there is this system's normal successful outcome,
     * not an in-progress state waiting to reach COMPLETED. Both are accepted as "succeeded".
     */
    private static final Set<Integer> TRANSFER_SUCCESS_STATES = Set.of(600, 800);

    private static final Duration POLL_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(2);

    private final DsControlPlaneDbOps dbOps;
    private final String envName;
    private final String assetId;
    private final String consumerMemberCtxId;
    private final String providerMemberCtxId;

    /** One PROVIDER-side negotiation row: its state, the counterparty's id and the callback address it sent. */
    record ProviderNegotiation(int state, String counterpartyId, String counterpartyAddress) {

        boolean isFinalized() {
            return state == NEGOTIATION_STATE_FINALIZED;
        }
    }

    /** One CONSUMER-side negotiation row: its state and the counterparty's id. */
    record ConsumerNegotiation(int state, String counterpartyId) {

        boolean isFinalized() {
            return state == NEGOTIATION_STATE_FINALIZED;
        }
    }

    DspNegotiationDbAssertions(DsControlPlaneDbOps dbOps, String envName, String assetId,
                               String consumerMemberCtxId, String providerMemberCtxId) {
        this.dbOps = dbOps;
        this.envName = envName;
        this.assetId = assetId;
        this.consumerMemberCtxId = consumerMemberCtxId;
        this.providerMemberCtxId = providerMemberCtxId;
    }

    /**
     * Polls until the asset's latest two-row negotiation group has exactly two FINALIZED rows — a CONSUMER
     * row on {@code consumerMemberCtxId} and a PROVIDER row on {@code providerMemberCtxId}; returns the wire
     * agreement id the pair shares.
     */
    String awaitNegotiationPair() {
        var candidateSql = "SELECT a.agr_agreement_id FROM edc_contract_negotiation n "
                + "JOIN edc_contract_agreement a ON a.agr_id = n.agreement_id "
                + "WHERE n.agreement_id IS NOT NULL AND " + ORDINARY_NEGOTIATION_FILTER
                + " AND a.asset_id = '" + assetId + "'"
                + " GROUP BY a.agr_agreement_id HAVING COUNT(*) = " + EXPECTED_NEGOTIATION_COUNT
                + " ORDER BY MAX(n.created_at) DESC LIMIT 1";
        var lastSeen = new AtomicReference<>(List.<String[]>of());

        try {
            Awaitility.await()
                    .pollInterval(POLL_INTERVAL)
                    .timeout(POLL_TIMEOUT)
                    .ignoreExceptions()
                    .until(() -> {
                        var candidateId = dbOps.execDsControlPlaneSql(envName, candidateSql).trim();
                        if (candidateId.isBlank()) {
                            lastSeen.set(List.of());
                            return false;
                        }

                        var memberSql = ("SELECT n.state, n.type, n.participant_context_id, a.agr_agreement_id "
                                + "FROM edc_contract_negotiation n "
                                + "JOIN edc_contract_agreement a ON a.agr_id = n.agreement_id "
                                + "WHERE a.agr_agreement_id = '%s' ORDER BY n.id")
                                .formatted(candidateId);
                        var rows = parseRows(dbOps.execDsControlPlaneSql(envName, memberSql));
                        lastSeen.set(rows);
                        return isConsumerAndProviderPairFinalized(rows);
                    });
        } catch (ConditionTimeoutException e) {
            throw new ConditionTimeoutException(
                    ("Timed out waiting for a negotiation pair for asset '%s' (a FINALIZED CONSUMER row on context "
                            + "'%s' and a FINALIZED PROVIDER row on context '%s', sharing one wire agreement id); "
                            + "last observed candidate group's rows (state|type|participant_context_id|agr_agreement_id): %s")
                            .formatted(assetId, consumerMemberCtxId, providerMemberCtxId,
                                    lastSeen.get().stream().map(row -> String.join("|", row)).toList()), e);
        }

        return lastSeen.get().get(0)[WIRE_AGREEMENT_ID_COLUMN];
    }

    /**
     * Polls until {@code assertions} holds for every PROVIDER negotiation on {@code providerMemberCtxId} whose
     * counterparty id matches the SQL {@code LIKE} pattern {@code counterpartyIdLike} and that was created after
     * {@code createdAfter}, oldest first. {@code createdAfter} is a {@link #latestProviderNegotiationCreatedAt}
     * value read earlier, or {@link #NO_BASELINE} for every negotiation. The {@code assertions} run on each poll
     * and signal a mismatch with an {@link AssertionError}.
     */
    void awaitProviderNegotiations(String counterpartyIdLike, long createdAfter,
                                   Consumer<List<ProviderNegotiation>> assertions) {
        var sql = ("SELECT n.state, n.counterparty_id, n.counterparty_address FROM edc_contract_negotiation n "
                + "WHERE n.type = '" + TYPE_PROVIDER + "' AND n.participant_context_id = '%s' "
                + "AND n.counterparty_id LIKE '%s' AND n.created_at > %d ORDER BY n.id")
                .formatted(providerMemberCtxId, counterpartyIdLike, createdAfter);
        Awaitility.await()
                .pollInterval(POLL_INTERVAL)
                .timeout(POLL_TIMEOUT)
                .ignoreExceptions()
                .untilAsserted(() -> assertions.accept(parseRows(dbOps.execDsControlPlaneSql(envName, sql)).stream()
                        .map(row -> new ProviderNegotiation(
                                Integer.parseInt(row[0].trim()), row[1].trim(), row[2].trim()))
                        .toList()));
    }

    /**
     * Polls until {@code assertions} holds for every CONSUMER negotiation on {@code consumerMemberCtxId} whose
     * counterparty id matches the SQL {@code LIKE} pattern {@code counterpartyIdLike} and that was created after
     * {@code createdAfter}, oldest first. The {@code assertions} run on each poll and signal a mismatch with an
     * {@link AssertionError}.
     */
    void awaitConsumerNegotiations(String counterpartyIdLike, long createdAfter,
                                   Consumer<List<ConsumerNegotiation>> assertions) {
        var sql = ("SELECT n.state, n.counterparty_id FROM edc_contract_negotiation n "
                + "WHERE n.type = '" + TYPE_CONSUMER + "' AND n.participant_context_id = '%s' "
                + "AND n.counterparty_id LIKE '%s' AND n.created_at > %d ORDER BY n.id")
                .formatted(consumerMemberCtxId, counterpartyIdLike, createdAfter);
        Awaitility.await()
                .pollInterval(POLL_INTERVAL)
                .timeout(POLL_TIMEOUT)
                .ignoreExceptions()
                .untilAsserted(() -> assertions.accept(parseRows(dbOps.execDsControlPlaneSql(envName, sql)).stream()
                        .map(row -> new ConsumerNegotiation(Integer.parseInt(row[0].trim()), row[1].trim()))
                        .toList()));
    }

    /**
     * The creation time of the newest PROVIDER negotiation on {@code providerMemberCtxId} whose counterparty
     * id matches {@code counterpartyIdLike}, or 0 when there is none.
     */
    long latestProviderNegotiationCreatedAt(String counterpartyIdLike) {
        var sql = ("SELECT COALESCE(MAX(n.created_at), 0) FROM edc_contract_negotiation n "
                + "WHERE n.type = '" + TYPE_PROVIDER + "' AND n.participant_context_id = '%s' "
                + "AND n.counterparty_id LIKE '%s'").formatted(providerMemberCtxId, counterpartyIdLike);
        return Long.parseLong(dbOps.execDsControlPlaneSql(envName, sql).trim());
    }

    private boolean isConsumerAndProviderPairFinalized(List<String[]> rows) {
        if (rows.size() != EXPECTED_NEGOTIATION_COUNT
                || !rows.stream().allMatch(row -> Integer.parseInt(row[0]) == NEGOTIATION_STATE_FINALIZED)) {
            return false;
        }
        var consumerOnMemberCtx = rows.stream().anyMatch(row ->
                TYPE_CONSUMER.equals(row[1]) && consumerMemberCtxId.equals(row[2]));
        var providerOnMemberCtx = rows.stream().anyMatch(row ->
                TYPE_PROVIDER.equals(row[1]) && providerMemberCtxId.equals(row[2]));
        return consumerOnMemberCtx && providerOnMemberCtx;
    }

    /**
     * Each side persists its agreement copy scoped to its own participant context: two per-context copies
     * when consumer and provider contexts differ, one converged row (the store's composite-key upsert) when
     * a same-member self-call puts both sides on one context. Also verifies every negotiation row
     * referencing a copy carries that copy's own context — the invariant the upsert exists to protect.
     */
    void assertPerContextAgreementCopies(String wireAgreementId) {
        var expectedContexts = Stream.of(consumerMemberCtxId, providerMemberCtxId).distinct().sorted().toList();
        var contexts = parseRows(dbOps.execDsControlPlaneSql(envName,
                ("SELECT agr_participant_context_id FROM edc_contract_agreement "
                        + "WHERE agr_agreement_id = '%s' ORDER BY agr_participant_context_id")
                        .formatted(wireAgreementId))).stream().map(row -> row[0]).toList();
        assertThat(contexts)
                .as("per-context edc_contract_agreement copies of wire agreement %s", wireAgreementId)
                .isEqualTo(expectedContexts);

        var mismatchedNegotiations = Integer.parseInt(dbOps.execDsControlPlaneSql(envName,
                ("SELECT COUNT(*) FROM edc_contract_negotiation n "
                        + "JOIN edc_contract_agreement a ON a.agr_id = n.agreement_id "
                        + "WHERE a.agr_agreement_id = '%s' AND n.participant_context_id <> a.agr_participant_context_id")
                        .formatted(wireAgreementId)).trim());
        assertThat(mismatchedNegotiations)
                .as("negotiations referencing a copy of agreement %s carry that copy's own participant context",
                        wireAgreementId)
                .isZero();
    }

    /**
     * Polls until at least one {@code edc_transfer_process} row for the wire agreement reaches a success
     * state, and every such row is in a success state. A transfer's {@code contract_id} references the
     * initiating side's own per-context agreement copy, so rows are matched through the copies sharing the
     * wire agreement id (with the wire id itself accepted directly, for either side referencing it verbatim).
     * No xroad fork changes {@code edc_transfer_process}, so this only needs the stock schema.
     */
    void awaitTransferSucceeded(String wireAgreementId) {
        var sql = ("SELECT transferprocess_id, state FROM edc_transfer_process "
                + "WHERE contract_id IN (SELECT agr_id FROM edc_contract_agreement WHERE agr_agreement_id = '%s') "
                + "OR contract_id = '%s' ORDER BY created_at").formatted(wireAgreementId, wireAgreementId);
        var lastSeen = new AtomicReference<>(List.<String[]>of());

        try {
            Awaitility.await()
                    .pollInterval(POLL_INTERVAL)
                    .timeout(POLL_TIMEOUT)
                    .ignoreExceptions()
                    .until(() -> {
                        var rows = parseRows(dbOps.execDsControlPlaneSql(envName, sql));
                        lastSeen.set(rows);
                        return !rows.isEmpty()
                                && rows.stream().allMatch(row -> TRANSFER_SUCCESS_STATES.contains(Integer.parseInt(row[1])));
                    });
        } catch (ConditionTimeoutException e) {
            throw new ConditionTimeoutException(
                    ("Timed out waiting for the transfer over agreement %s to succeed; "
                            + "last observed rows (transferprocess_id|state): %s").formatted(wireAgreementId,
                            lastSeen.get().stream().map(row -> String.join("|", row)).toList()), e);
        }
    }

    private static List<String[]> parseRows(String tupleOutput) {
        if (tupleOutput.isBlank()) {
            return List.of();
        }
        return tupleOutput.lines().map(line -> line.split("\\|", -1)).toList();
    }
}
