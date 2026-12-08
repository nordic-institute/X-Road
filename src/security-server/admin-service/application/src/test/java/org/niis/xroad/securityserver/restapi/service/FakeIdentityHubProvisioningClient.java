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
package org.niis.xroad.securityserver.restapi.service;

import com.apicatalog.did.Did;
import jakarta.annotation.Nullable;
import org.niis.xroad.edc.identityhub.provisioning.proto.CredentialState;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Stateful in-memory fake of {@link IdentityHubProvisioningClient}: tracks created contexts (with
 * their DID and key material) and submitted credential requests, so lifecycle tests can assert on
 * outcome state rather than on call sequences. Failure injection targets one participant context id
 * at a time: it fires on the next matching call for that id, before any state mutation, then clears
 * itself — a tick that also processes other, unrelated contexts (host, management) does not consume it.
 */
final class FakeIdentityHubProvisioningClient implements IdentityHubProvisioningClient {

    record EnsureCall(String participantContextId, String memberId, List<String> issuerDids,
                      String credentialDefinitionId, String credentialType, String format) {
    }

    private record Context(Did did, String privateKeyAlias, int generation, @Nullable String memberId) {
    }

    private record HeldCredential(String memberId, MembershipCredentialStatus status) {
    }

    private final Map<String, Context> contexts = new HashMap<>();
    private final Map<String, Map<String, String>> credentialRequests = new HashMap<>();
    private final Map<String, CredentialState> credentialStates = new HashMap<>();
    private final Map<String, HeldCredential> heldCredentials = new HashMap<>();
    private final Map<String, MembershipCredentialStatus> requestPhases = new HashMap<>();
    private final List<EnsureCall> ensureCalls = new ArrayList<>();
    private final AtomicInteger generationSeq = new AtomicInteger();
    private final AtomicInteger submittedRequests = new AtomicInteger();

    private final Set<String> failCreateContextFor = new HashSet<>();
    private final Set<String> failDeleteContextFor = new HashSet<>();
    private final Set<String> failRequestCredentialFor = new HashSet<>();

    @Override
    public void createParticipantContext(CreateParticipantContextRequest request) {
        var participantContextId = request.participantContextId();
        if (failCreateContextFor.remove(participantContextId)) {
            throw new FakeProvisioningException("identity hub: createParticipantContext " + participantContextId);
        }
        var existing = contexts.get(participantContextId);
        var keepStoredMemberId = existing != null && !request.reanchorMemberIdOnConflict();
        var storedMemberId = keepStoredMemberId ? existing.memberId() : request.memberId();
        contexts.put(participantContextId,
                new Context(request.did(), request.privateKeyAlias(), generationSeq.incrementAndGet(), storedMemberId));
    }

    @Override
    public void deleteParticipantContext(String participantContextId) {
        if (failDeleteContextFor.remove(participantContextId)) {
            throw new FakeProvisioningException("identity hub: deleteParticipantContext " + participantContextId);
        }
        contexts.remove(participantContextId);
        heldCredentials.remove(participantContextId);
        requestPhases.remove(participantContextId);
        var removed = credentialRequests.remove(participantContextId);
        if (removed != null) {
            credentialStates.keySet().removeAll(removed.keySet());
        }
    }

    @Override
    public String requestMembershipCredential(String participantContextId, Collection<String> issuerDids, String holderPid,
                                              String credentialDefinitionId, String credentialType, String format) {
        if (failRequestCredentialFor.remove(participantContextId)) {
            throw new FakeProvisioningException("identity hub: requestMembershipCredential " + participantContextId);
        }
        submit(participantContextId, holderPid);
        return holderPid;
    }

    private void submit(String participantContextId, String requestId) {
        credentialRequests.computeIfAbsent(participantContextId, _ -> new HashMap<>()).put(requestId, "REQUESTED");
        requestPhases.put(participantContextId, MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);
        submittedRequests.incrementAndGet();
    }

    @Override
    @Nullable
    public String getCredentialRequestState(String holderPid) {
        return credentialRequests.values().stream()
                .map(requests -> requests.get(holderPid))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    @Override
    public CredentialState getCredentialState(String holderPid) {
        return credentialStates.getOrDefault(holderPid, CredentialState.CREDENTIAL_STATE_UNSPECIFIED);
    }

    @Override
    public MembershipCredentialStatus getMembershipCredentialStatus(String participantContextId, String memberId,
                                                                    String credentialDefinitionId, String format) {
        return statusOf(participantContextId, memberId);
    }

    @Override
    public MembershipCredentialStatus ensureMembershipCredential(String participantContextId, String memberId,
                                                                 Collection<String> issuerDids,
                                                                 String credentialDefinitionId, String credentialType,
                                                                 String format) {
        ensureCalls.add(new EnsureCall(participantContextId, memberId, List.copyOf(issuerDids),
                credentialDefinitionId, credentialType, format));
        if (failRequestCredentialFor.remove(participantContextId)) {
            throw new FakeProvisioningException("identity hub: ensureMembershipCredential " + participantContextId);
        }
        var status = statusOf(participantContextId, memberId);
        var context = contexts.get(participantContextId);
        if (context == null || !memberId.equals(context.memberId())) {
            return status;
        }
        var due = status == MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT
                || status == MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR;
        if (due) {
            submit(participantContextId, participantContextId + "-request-" + submittedRequests.get());
            return MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING;
        }
        return status;
    }

    @Override
    public Optional<Did> contextDid(String participantContextId) {
        return Optional.ofNullable(contexts.get(participantContextId)).map(Context::did);
    }

    boolean hasContext(String participantContextId) {
        return contexts.containsKey(participantContextId);
    }

    boolean hasCredentialRequest(String participantContextId) {
        return !credentialRequests.getOrDefault(participantContextId, Map.of()).isEmpty();
    }

    /**
     * The monotonically increasing generation stamped on the participant's context at its last
     * creation, or empty when no context currently exists. Increments on every (re-)creation, so a
     * teardown followed by a fresh provisioning is visible as a new generation even though the
     * derived DID and key alias are identical.
     */
    Optional<Integer> contextGeneration(String participantContextId) {
        return Optional.ofNullable(contexts.get(participantContextId)).map(Context::generation);
    }

    int credentialRequestsSubmitted() {
        return submittedRequests.get();
    }

    /**
     * Makes the context hold a credential in the given state for the member of its latest ensure call. The
     * request that produced it is finished, so the request phase becomes ABSENT.
     */
    void setCredentialState(String participantContextId, CredentialState credentialState) {
        var memberId = ensureCalls.reversed().stream()
                .filter(call -> call.participantContextId().equals(participantContextId))
                .map(EnsureCall::memberId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no ensure call for " + participantContextId));
        setCredentialState(participantContextId, memberId, credentialState);
    }

    void setCredentialState(String participantContextId, String memberId, CredentialState credentialState) {
        credentialRequests.getOrDefault(participantContextId, Map.of()).keySet()
                .forEach(requestId -> credentialStates.put(requestId, credentialState));
        heldCredentials.put(participantContextId, new HeldCredential(memberId, heldStatusOf(credentialState)));
        requestPhases.put(participantContextId, MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    private MembershipCredentialStatus statusOf(String participantContextId, String memberId) {
        var held = heldCredentials.get(participantContextId);
        if (held != null && held.memberId().equals(memberId)) {
            return held.status();
        }
        return requestPhases.getOrDefault(participantContextId,
                MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    private static MembershipCredentialStatus heldStatusOf(CredentialState credentialState) {
        return switch (credentialState) {
            case ISSUED, REQUESTED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED;
            case EXPIRED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED;
            case REVOKED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_REVOKED;
            default -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE;
        };
    }

    void failNextCreateContext(String participantContextId) {
        failCreateContextFor.add(participantContextId);
    }

    void failNextDeleteContext(String participantContextId) {
        failDeleteContextFor.add(participantContextId);
    }

    void failNextRequestCredential(String participantContextId) {
        failRequestCredentialFor.add(participantContextId);
    }
}
