/*
 * The MIT License
 *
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
package org.niis.xroad.edc.identityhub.provisioning;

import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderRequestState;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.identityhub.store.sql.credentialrequest.schema.SqlHolderCredentialRequestStore;
import org.eclipse.edc.identityhub.store.sql.credentialrequest.schema.schema.postgres.PostgresDialectStatements;
import org.eclipse.edc.junit.testfixtures.TestUtils;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.edc.sql.QueryExecutor;
import org.eclipse.edc.sql.testfixtures.PostgresqlStoreSetupExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Runs the newest-requests query of the membership credential backoff and the in-flight query of the membership
 * credential status lookup against the real SQL holder credential request store and a Postgres schema.
 */
@ExtendWith(PostgresqlStoreSetupExtension.class)
class HolderRequestQueryPostgresTest {

    private static final String TABLE = "edc_holder_credentialrequest";
    private static final String PARTICIPANT_CONTEXT_ID = "ctx-1";
    private static final String OTHER_PARTICIPANT_CONTEXT_ID = "ctx-2";
    private static final String MEMBER_ID = "DEV/COM/222";
    private static final String DEFINITION_ID = "definition-1";
    private static final String FORMAT = "vc11-sl2021/jwt";

    private SqlHolderCredentialRequestStore store;
    private MembershipCredentialBackoff backoff;
    private MembershipCredentialStatusLookup statusLookup;

    @BeforeEach
    void setUp(PostgresqlStoreSetupExtension extension, QueryExecutor queryExecutor) {
        var clock = Clock.systemUTC();
        store = new SqlHolderCredentialRequestStore(extension.getDataSourceRegistry(), extension.getDatasourceName(),
                extension.getTransactionContext(), () -> JsonMapper.builder().build(), queryExecutor,
                new PostgresDialectStatements(clock), "test-runtime", clock);
        backoff = new MembershipCredentialBackoff(store, clock);
        var credentialStore = mock(CredentialStore.class);
        when(credentialStore.query(any())).thenReturn(StoreResult.success(List.of()));
        var monitor = mock(Monitor.class);
        statusLookup = new MembershipCredentialStatusLookup(store, new CredentialStateLookup(credentialStore), backoff,
                monitor);

        extension.runQuery(TestUtils.getResourceFileContentAsString("holder-credential-request-schema.sql"));
    }

    @AfterEach
    void tearDown(PostgresqlStoreSetupExtension extension) {
        extension.runQuery("DROP TABLE " + TABLE + " CASCADE");
    }

    @Test
    void newestRequestsAreReturnedNewestFirst() {
        saveRequest("oldest", PARTICIPANT_CONTEXT_ID, 1_000L);
        saveRequest("newest", PARTICIPANT_CONTEXT_ID, 3_000L);
        saveRequest("middle", PARTICIPANT_CONTEXT_ID, 2_000L);

        var requests = backoff.newestRequests(PARTICIPANT_CONTEXT_ID, 10);

        assertThat(requests).extracting(HolderCredentialRequest::getId).containsExactly("newest", "middle", "oldest");
    }

    @Test
    void newestRequestsRespectTheLimit() {
        for (var i = 1; i <= 5; i++) {
            saveRequest("request-" + i, PARTICIPANT_CONTEXT_ID, i * 1_000L);
        }

        var requests = backoff.newestRequests(PARTICIPANT_CONTEXT_ID, 3);

        assertThat(requests).extracting(HolderCredentialRequest::getId)
                .containsExactly("request-5", "request-4", "request-3");
    }

    @Test
    void newestRequestsOfOtherParticipantContextsAreNotReturned() {
        saveRequest("own", PARTICIPANT_CONTEXT_ID, 1_000L);
        saveRequest("other-newer", OTHER_PARTICIPANT_CONTEXT_ID, 2_000L);

        var requests = backoff.newestRequests(PARTICIPANT_CONTEXT_ID, 10);

        assertThat(requests).extracting(HolderCredentialRequest::getId).containsExactly("own");
    }

    @Test
    void requestWithoutStateTimestampIsLeftOutAndDoesNotTakeTheFirstPlace(PostgresqlStoreSetupExtension extension) {
        saveRequest("older", PARTICIPANT_CONTEXT_ID, 1_000L);
        saveRequest("newer", PARTICIPANT_CONTEXT_ID, 2_000L);
        saveRequest("without-timestamp", PARTICIPANT_CONTEXT_ID, 3_000L);
        extension.runQuery("UPDATE " + TABLE + " SET state_time_stamp = NULL WHERE id = 'without-timestamp'");

        var requests = backoff.newestRequests(PARTICIPANT_CONTEXT_ID, 1);
        var allRequests = backoff.newestRequests(PARTICIPANT_CONTEXT_ID, 10);

        assertThat(requests).extracting(HolderCredentialRequest::getId).containsExactly("newer");
        assertThat(allRequests).extracting(HolderCredentialRequest::getId).containsExactly("newer", "older");
    }

    @ParameterizedTest
    @EnumSource(value = HolderRequestState.class, names = {"CREATED", "REQUESTING", "REQUESTED"})
    void requestInFlightOlderThanAFinishedRequestReportsPending(HolderRequestState inFlightState) {
        saveRequest("in-flight", PARTICIPANT_CONTEXT_ID, inFlightState, 1_000L);
        saveRequest("finished", PARTICIPANT_CONTEXT_ID, HolderRequestState.ERROR, 2_000L);

        var status = statusLookup.statusOf(PARTICIPANT_CONTEXT_ID, MEMBER_ID, DEFINITION_ID, FORMAT);

        assertThat(status).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);
    }

    @Test
    void finishedRequestsOnlyDoNotReportPending() {
        saveRequest("failed", PARTICIPANT_CONTEXT_ID, HolderRequestState.ERROR, 1_000L);
        saveRequest("issued", PARTICIPANT_CONTEXT_ID, HolderRequestState.ISSUED, 2_000L);

        var status = statusLookup.statusOf(PARTICIPANT_CONTEXT_ID, MEMBER_ID, DEFINITION_ID, FORMAT);

        assertThat(status).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    private void saveRequest(String id, String participantContextId, long stateTimestamp) {
        saveRequest(id, participantContextId, HolderRequestState.ERROR, stateTimestamp);
    }

    private void saveRequest(String id, String participantContextId, HolderRequestState state, long stateTimestamp) {
        var saved = store.save(HolderCredentialRequest.Builder.newInstance()
                .id(id)
                .issuerDid("did:web:issuer.example.com")
                .participantContextId(participantContextId)
                .requestedCredential(DEFINITION_ID, "MembershipCredential", FORMAT)
                .state(state.code())
                .stateTimestamp(stateTimestamp)
                .build());
        assertThat(saved.succeeded()).isTrue();
    }
}
