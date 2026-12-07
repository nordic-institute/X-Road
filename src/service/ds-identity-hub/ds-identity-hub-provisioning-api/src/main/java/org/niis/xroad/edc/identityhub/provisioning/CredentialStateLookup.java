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
import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialFormat;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialSubject;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.VerifiableCredential;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.VerifiableCredentialContainer;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.CredentialProfile;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.CredentialUsage;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VcStatus;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VerifiableCredentialResource;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.persistence.EdcPersistenceException;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Reports the state of stored credentials: the credential a holder credential request produced, and the credential
 * a participant context holds for a member. Both lookups ignore credentials replaced by a newer one.
 *
 * <p>No id links a request to its credential. The credential of a request is matched on the keys the identity hub
 * itself uses to match a re-issued credential to the one it replaces: participant context, issuer, credential
 * object id (the requested credential definition id) and format. That query uses the same keys as EDC
 * {@code CredentialWriterImpl#expireSupersededCredentials}, so a developer who upgrades EDC finds this code by that
 * name.
 *
 * <p>The credential held for a member is matched on the same keys without the issuer, and on the member that its
 * subject claims name.
 */
@RequiredArgsConstructor
class CredentialStateLookup {

    private static final String PARTICIPANT_CONTEXT_ID_PROPERTY = "participantContextId";
    private static final List<String> MEMBER_ID_CLAIMS = List.of("xroadInstance", "memberClass", "memberCode");
    private final CredentialStore credentialStore;
    private final Monitor monitor;

    /**
     * Returns the state of the newest credential that is not superseded and matches the request, or empty when
     * there is none or the store cannot be read. An ISSUED or REQUESTED credential past its expiry date is
     * reported as EXPIRED, and one whose issuance date is still in the future as NOT_YET_VALID.
     *
     * <p>The holder requests this reads ask for exactly one credential, so the first entry of the ids-and-formats
     * list is used.
     */
    Optional<VcStatus> currentCredentialState(HolderCredentialRequest request) {
        var requestedCredentials = request.getIdsAndFormats();
        if (requestedCredentials == null || requestedCredentials.isEmpty()) {
            return Optional.empty();
        }
        var requested = requestedCredentials.getFirst();
        if (requested.format() == null) {
            return Optional.empty();
        }
        try {
            return findCurrent(request, requested.id(), requested.format()).map(CredentialStateLookup::effectiveState);
        } catch (EdcException e) {
            monitor.warning("Credential state lookup failed for participant context '%s': %s"
                    .formatted(request.getParticipantContextId(), e.getMessage()));
            return Optional.empty();
        }
    }

    private static VcStatus effectiveState(VerifiableCredentialResource credential) {
        var state = credential.getStateAsEnum();
        if (state != VcStatus.ISSUED && state != VcStatus.REQUESTED) {
            return state;
        }
        var verifiableCredential = Optional.ofNullable(credential.getVerifiableCredential())
                .map(VerifiableCredentialContainer::credential);
        var now = Instant.now();
        var expired = verifiableCredential.map(VerifiableCredential::getExpirationDate)
                .filter(expirationDate -> expirationDate.isBefore(now))
                .isPresent();
        if (expired) {
            return VcStatus.EXPIRED;
        }
        var notYetValid = verifiableCredential.map(VerifiableCredential::getIssuanceDate)
                .filter(issuanceDate -> issuanceDate.isAfter(now))
                .isPresent();
        return notYetValid ? VcStatus.NOT_YET_VALID : state;
    }

    private Optional<VerifiableCredentialResource> findCurrent(HolderCredentialRequest request, String credentialObjectId,
                                                               String requestedFormat) {
        var format = CredentialProfile.formatForProfile(requestedFormat);
        if (format.failed()) {
            monitor.warning("Unsupported credential format '%s' in holder request for participant context '%s'"
                    .formatted(requestedFormat, request.getParticipantContextId()));
            return Optional.empty();
        }
        var query = holderQuery(request.getParticipantContextId(), credentialObjectId, format.getContent())
                .filter(new Criterion("issuerId", "=", request.getIssuerDid()))
                .build();
        var current = storedCredentials(request.getParticipantContextId(), query)
                .filter(credential -> !credential.isSuperseded())
                .max(Comparator.comparingLong(VerifiableCredentialResource::getTimestamp));
        if (current.isEmpty()) {
            monitor.debug("No current credential found for the ISSUED holder request of participant context '%s'"
                    .formatted(request.getParticipantContextId()));
        }
        return current;
    }

    /**
     * Returns the state of the newest credential that is not superseded, is held by the participant context for the
     * credential definition and format, and names the member in its subject claims; empty when there is none. A
     * credential of any issuer counts.
     *
     * @param memberId the member id in the form {@code INSTANCE/CLASS/CODE}
     * @throws EdcException when the credential store cannot be read, the format is unsupported, or the state code of
     *                      the credential is not known
     */
    Optional<VcStatus> heldCredentialState(String participantContextId, String memberId, String credentialDefinitionId,
                                           String format) {
        var credentialFormat = CredentialProfile.formatForProfile(format);
        if (credentialFormat.failed()) {
            throw new EdcException("Unsupported credential format '%s'".formatted(format));
        }
        var query = holderQuery(participantContextId, credentialDefinitionId, credentialFormat.getContent()).build();
        return storedCredentials(participantContextId, query)
                .filter(credential -> !credential.isSuperseded())
                .filter(credential -> subjectNamesMember(credential, memberId))
                .max(Comparator.comparingLong(VerifiableCredentialResource::getTimestamp))
                .map(CredentialStateLookup::knownEffectiveState);
    }

    private static VcStatus knownEffectiveState(VerifiableCredentialResource credential) {
        if (credential.getStateAsEnum() == null) {
            throw new EdcException("Unknown credential state code %d".formatted(credential.getState()));
        }
        return effectiveState(credential);
    }

    private static boolean subjectNamesMember(VerifiableCredentialResource credential, String memberId) {
        return Optional.ofNullable(credential.getVerifiableCredential())
                .map(VerifiableCredentialContainer::credential)
                .map(VerifiableCredential::getCredentialSubject)
                .stream()
                .flatMap(List::stream)
                .anyMatch(subject -> memberIdOf(subject).filter(memberId::equals).isPresent());
    }

    private static Optional<String> memberIdOf(CredentialSubject subject) {
        var parts = MEMBER_ID_CLAIMS.stream()
                .map(subject.getClaims()::get)
                .filter(Objects::nonNull)
                .map(Object::toString)
                .filter(part -> !part.isBlank())
                .toList();
        return parts.size() == MEMBER_ID_CLAIMS.size() ? Optional.of(String.join("/", parts)) : Optional.empty();
    }

    private static QuerySpec.Builder holderQuery(String participantContextId, String credentialObjectId,
                                                 CredentialFormat format) {
        return QuerySpec.Builder.newInstance()
                .filter(new Criterion(PARTICIPANT_CONTEXT_ID_PROPERTY, "=", participantContextId))
                .filter(new Criterion("usage", "=", CredentialUsage.Holder.toString()))
                .filter(new Criterion("metadata." + VerifiableCredentialResource.METADATA_CREDENTIAL_OBJECT_ID, "=",
                        credentialObjectId))
                .filter(new Criterion("verifiableCredential.format", "=", format.ordinal()))
                .limit(Integer.MAX_VALUE);
    }

    private Stream<VerifiableCredentialResource> storedCredentials(String participantContextId, QuerySpec query) {
        return credentialStore.query(query)
                .orElseThrow(failure -> new EdcPersistenceException(
                        "Failed to query verifiable credentials for participant context '%s': %s"
                                .formatted(participantContextId, failure.getFailureDetail())))
                .stream();
    }
}
