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

import lombok.RequiredArgsConstructor;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderRequestState;
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VcStatus;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.query.SortOrder;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;

import java.util.List;
import java.util.Optional;

/**
 * Reports the status of the membership credential of a participant context for a member.
 */
@RequiredArgsConstructor
class MembershipCredentialStatusLookup {

    private static final String PARTICIPANT_CONTEXT_ID_PROPERTY = "participantContextId";
    private static final String STATE_PROPERTY = "state";
    private static final String STATE_TIMESTAMP_PROPERTY = "stateTimestamp";
    private static final List<Integer> IN_FLIGHT_STATE_CODES = List.of(
            HolderRequestState.CREATED.code(), HolderRequestState.REQUESTING.code(), HolderRequestState.REQUESTED.code());

    private final HolderCredentialRequestStore requestStore;
    private final CredentialStateLookup credentialStateLookup;
    private final Monitor monitor;

    MembershipCredentialStatus statusOf(String participantContextId, String memberId, String credentialDefinitionId,
                                        String format) {
        try {
            var held = heldStatus(participantContextId, memberId, credentialDefinitionId, format);
            if (held.isPresent()) {
                return held.get();
            }
            // The request phase is read between two credential reads. A credential delivered after the first read
            // then shows as held; with a single credential read it would show as ABSENT.
            var requestPhase = requestPhase(participantContextId);
            return heldStatus(participantContextId, memberId, credentialDefinitionId, format).orElse(requestPhase);
        } catch (EdcException e) {
            monitor.warning("Membership credential status lookup failed for participant context '%s': %s"
                    .formatted(participantContextId, e.getMessage()));
            return MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN;
        }
    }

    private Optional<MembershipCredentialStatus> heldStatus(String participantContextId, String memberId,
                                                            String credentialDefinitionId, String format) {
        return credentialStateLookup.heldCredentialState(participantContextId, memberId, credentialDefinitionId, format)
                .map(MembershipCredentialStatusLookup::heldCredentialStatus);
    }

    private MembershipCredentialStatus requestPhase(String participantContextId) {
        if (hasRequestInFlight(participantContextId)) {
            return MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING;
        }
        return newestRequest(participantContextId)
                .map(MembershipCredentialStatusLookup::requestPhase)
                .orElse(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    private static MembershipCredentialStatus heldCredentialStatus(VcStatus state) {
        return switch (state) {
            case ISSUED, REQUESTED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED;
            case EXPIRED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED;
            case REVOKED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_REVOKED;
            case INITIAL, REQUESTING, ISSUING, SUSPENDED, NOT_YET_VALID, ERROR ->
                    MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE;
        };
    }

    private boolean hasRequestInFlight(String participantContextId) {
        var query = QuerySpec.Builder.newInstance()
                .filter(new Criterion(PARTICIPANT_CONTEXT_ID_PROPERTY, "=", participantContextId))
                .filter(new Criterion(STATE_PROPERTY, "in", IN_FLIGHT_STATE_CODES))
                .limit(1)
                .build();
        return !requestStore.query(query).isEmpty();
    }

    private Optional<HolderCredentialRequest> newestRequest(String participantContextId) {
        var query = QuerySpec.Builder.newInstance()
                .filter(new Criterion(PARTICIPANT_CONTEXT_ID_PROPERTY, "=", participantContextId))
                .sortField(STATE_TIMESTAMP_PROPERTY)
                .sortOrder(SortOrder.DESC)
                .limit(1)
                .build();
        return requestStore.query(query).stream().findFirst();
    }

    private static MembershipCredentialStatus requestPhase(HolderCredentialRequest request) {
        var state = request.stateAsEnum();
        if (state == null) {
            return MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN;
        }
        return switch (state) {
            case CREATED, REQUESTING, REQUESTED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING;
            case ERROR -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR;
            case ISSUED -> MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT;
        };
    }
}
