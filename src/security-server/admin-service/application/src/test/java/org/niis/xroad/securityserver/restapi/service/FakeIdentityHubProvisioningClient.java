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

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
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

    private static final String ISSUED = "ISSUED";

    private record Context(Did did, String privateKeyAlias, int generation) {
    }

    private final Map<String, Context> contexts = new HashMap<>();
    private final Map<String, Map<String, String>> credentialRequests = new HashMap<>();
    private final Map<String, CredentialState> credentialStates = new HashMap<>();
    private final Map<String, MembershipCredentialStatus> heldCredentials = new HashMap<>();
    private final AtomicInteger generationSeq = new AtomicInteger();
    private final AtomicInteger submittedRequests = new AtomicInteger();

    private final Set<String> failCreateContextFor = new HashSet<>();
    private final Set<String> failDeleteContextFor = new HashSet<>();
    private final Set<String> failRequestCredentialFor = new HashSet<>();

    @Override
    public boolean createParticipantContext(CreateParticipantContextRequest request) {
        var participantContextId = request.participantContextId();
        if (failCreateContextFor.remove(participantContextId)) {
            throw new FakeProvisioningException("identity hub: createParticipantContext " + participantContextId);
        }
        contexts.put(participantContextId,
                new Context(request.did(), request.privateKeyAlias(), generationSeq.incrementAndGet()));
        return true;
    }

    @Override
    public void deleteParticipantContext(String participantContextId) {
        if (failDeleteContextFor.remove(participantContextId)) {
            throw new FakeProvisioningException("identity hub: deleteParticipantContext " + participantContextId);
        }
        contexts.remove(participantContextId);
        heldCredentials.remove(participantContextId);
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
        credentialRequests.computeIfAbsent(participantContextId, id -> new HashMap<>()).put(holderPid, "REQUESTED");
        submittedRequests.incrementAndGet();
        return holderPid;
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
        var held = heldCredentials.get(participantContextId);
        return held != null ? held : requestPhaseOf(participantContextId);
    }

    @Override
    public Optional<Did> contextDid(String participantContextId) {
        return Optional.ofNullable(contexts.get(participantContextId)).map(Context::did);
    }

    boolean hasContext(String participantContextId) {
        return contexts.containsKey(participantContextId);
    }

    boolean hasCredentialRequest(String participantContextId, String holderPid) {
        var requests = credentialRequests.get(participantContextId);
        return requests != null && requests.containsKey(holderPid);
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

    void markCredentialRequestsIssued(String participantContextId) {
        credentialRequests.computeIfPresent(participantContextId, (_, requests) -> {
            requests.replaceAll((_, _) -> ISSUED);
            return requests;
        });
        holderPidsOf(participantContextId).forEach(holderPid -> credentialStates.putIfAbsent(holderPid, CredentialState.ISSUED));
        if (credentialRequests.containsKey(participantContextId)) {
            heldCredentials.putIfAbsent(participantContextId, MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
        }
    }

    void setCredentialState(String participantContextId, CredentialState credentialState) {
        holderPidsOf(participantContextId).forEach(holderPid -> credentialStates.put(holderPid, credentialState));
        heldCredentials.put(participantContextId, heldStatusOf(credentialState));
    }

    private static MembershipCredentialStatus heldStatusOf(CredentialState credentialState) {
        return switch (credentialState) {
            case ISSUED, REQUESTED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED;
            case EXPIRED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED;
            case REVOKED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_REVOKED;
            default -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE;
        };
    }

    private MembershipCredentialStatus requestPhaseOf(String participantContextId) {
        var pending = credentialRequests.getOrDefault(participantContextId, Map.of()).values().stream()
                .anyMatch(state -> !ISSUED.equals(state));
        return pending
                ? MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING
                : MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT;
    }

    private Set<String> holderPidsOf(String participantContextId) {
        return credentialRequests.getOrDefault(participantContextId, Map.of()).keySet();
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
