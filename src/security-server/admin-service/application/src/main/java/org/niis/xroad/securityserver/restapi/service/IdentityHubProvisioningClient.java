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
import lombok.Builder;
import org.niis.xroad.edc.identityhub.provisioning.proto.CredentialState;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;

import java.util.Collection;
import java.util.Optional;

/**
 * Transport-agnostic client for IdentityHub provisioning operations.
 */
public interface IdentityHubProvisioningClient {

    /**
     * Everything the hub needs to create a participant context. {@code reanchorMemberIdOnConflict}
     * says what to do when the context already exists: re-point its stored member id at this call's
     * {@code memberId}, or ({@code false}) keep the stored member id and store this call's only when
     * none is stored.
     */
    @Builder
    record CreateParticipantContextRequest(String participantContextId, Did did, @Nullable String memberId,
                                           String credentialServiceUrl, String keyId, String privateKeyAlias,
                                           boolean reanchorMemberIdOnConflict) {
    }

    /**
     * Creates (idempotently) the IdentityHub participant context for the given participant.
     *
     * @return whether the stored member id is known to match the requested member id. Without
     *         {@code reanchorMemberIdOnConflict} that is always the case — nothing was asked of the
     *         hub, so nothing can be left unconfirmed, and the caller must not defer on this result.
     *         With it, {@code true} once the re-anchor is applied or the stored value is found already
     *         matching; {@code false} when it could not be confirmed (older hub, or the re-anchor
     *         update failed). Fails when the hub reports a conflict but the context does not exist.
     */
    boolean createParticipantContext(CreateParticipantContextRequest request);

    /**
     * Deletes (idempotently) the IdentityHub participant context for the given participant, along with
     * its DID document, key material, STS account and stored credential and credential-request records.
     * Deleting an already-absent context is a success.
     */
    void deleteParticipantContext(String participantContextId);

    /**
     * Submits a membership credential request for the given participant and holder request id, targeting
     * whichever DID in {@code issuerDids} the identity hub resolves to a reachable issuer at request time.
     *
     * @return the created request id
     */
    String requestMembershipCredential(String participantContextId, Collection<String> issuerDids, String holderPid,
                                       String credentialDefinitionId, String credentialType, String format);

    /**
     * Fetches the state of a holder credential request.
     *
     * @return the request status string, or {@code null} if no such request exists
     */
    @Nullable
    String getCredentialRequestState(String holderPid);

    /**
     * Fetches the state of the current credential the holder request produced. The hub answers only for an
     * ISSUED holder request, and may report EXPIRED or NOT_YET_VALID from the credential's dates.
     *
     * @return the credential state as the hub reports it; {@code CREDENTIAL_STATE_UNSPECIFIED} when the hub
     *         holds no credential for the request or the request is not ISSUED
     */
    CredentialState getCredentialState(String holderPid);

    /**
     * Reads, without submitting anything, the status of the membership credential of one participant context for
     * a member. The hub answers with the state of the credential the context holds for the member, or else with
     * the phase of the context's newest request.
     *
     * @param memberId the member the status is asked for, in the form {@code DEV/COM/222}
     * @return the status the hub reports; {@code MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN} when the hub cannot read its
     *         stores and for an unspecified or unrecognized value
     */
    MembershipCredentialStatus getMembershipCredentialStatus(String participantContextId, String memberId,
                                                             String credentialDefinitionId, String format);

    /**
     * Asks the hub to ensure the membership credential of one participant context for a member. The hub submits
     * at most one request, and only when one is due.
     *
     * @param memberId the member the credential is for, in the form {@code DEV/COM/222}
     * @return the status the hub reports; {@code MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN} when the hub cannot read its
     *         stores and for an unspecified or unrecognized value
     */
    MembershipCredentialStatus ensureMembershipCredential(String participantContextId, String memberId,
                                                          Collection<String> issuerDids, String credentialDefinitionId,
                                                          String credentialType, String format);

    /**
     * Returns the DID of the participant context with the given id, or empty if no such context
     * exists in IdentityHub.
     */
    Optional<Did> contextDid(String participantContextId);
}
