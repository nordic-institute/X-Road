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
package org.niis.xroad.edc.issuer.provisioning;

import lombok.RequiredArgsConstructor;
import org.eclipse.edc.identityhub.spi.did.DidDocumentService;
import org.eclipse.edc.identityhub.spi.did.model.DidState;
import org.eclipse.edc.identityhub.spi.keypair.KeyPairService;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairResource;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairState;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.IdentityHubParticipantContext;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyDescriptor;
import org.eclipse.edc.keys.spi.PrivateKeyResolver;
import org.eclipse.edc.participantcontext.spi.types.ParticipantResource;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKey;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.niis.xroad.common.core.exception.ErrorCode.DSP_PROVISIONING_FAILED;
import static org.niis.xroad.ds.identity.IssuerKeyStores.CENTRAL_SERVER_SECRET_STORE_ID;
import static org.niis.xroad.edc.extension.rpc.EdcProvisioningHelper.failure;

/**
 * Manages the keys of an issuer participant on top of the EDC key pair records. The key states the Central Server
 * shows are derived from the EDC record state and its default flag:
 * <ul>
 *     <li>activated with the default flag: signing;</li>
 *     <li>activated without the default flag: published;</li>
 *     <li>rotated: retired.</li>
 * </ul>
 * Records that are only created or are revoked are not issuer keys in the sense of this module.
 */
@RequiredArgsConstructor
class IssuerKeyManager {

    static final Map<String, Object> KEY_GENERATOR_PARAMS = Map.of("algorithm", "EC", "curve", "secp256r1");

    private final KeyPairService keyPairService;
    private final IdentityHubParticipantContextService participantContextService;
    private final DidDocumentService didDocumentService;
    private final PrivateKeyResolver privateKeyResolver;
    private final Monitor monitor;

    /**
     * Lists the keys of the participant. Never fails on the number of signing keys: zero, one or several are all
     * listed as they are, ordered by generation time and then by key id. Fails when the participant id is blank or
     * the participant has no context.
     */
    List<IssuerKey> listKeys(String participantContextId) {
        requireContextOf(participantContextId);
        return recordsOf(participantContextId).stream()
                .sorted(Comparator.comparingLong(KeyPairResource::getTimestamp).thenComparing(KeyPairResource::getKeyId))
                .flatMap(keyPair -> stateOf(keyPair).map(state -> issuerKey(keyPair, state)).stream())
                .toList();
    }

    /**
     * Adds a key that is published in the DID document but does not sign. Fails before any key is created when the
     * key store is not the Central Server secret store. The key id and the alias are numbered after all key pair
     * records of the participant, whatever their state, so a number is never reused. When the add does not return
     * the new key, no new key is left behind: a key pair that was added is revoked, and key material that an add
     * that threw left in the vault is discarded. A failed rollback is logged and never replaces the error.
     */
    IssuerKey addKey(String participantContextId, String keyStoreId) {
        requireCentralServerSecretStore(keyStoreId);
        var did = requireContextOf(participantContextId).getDid();
        var number = recordsOf(participantContextId).size() + 1;
        var keyId = "%s#key-%d".formatted(did, number);
        var descriptor = KeyDescriptor.Builder.newInstance()
                .keyId(keyId)
                .privateKeyAlias("%s-key-%d".formatted(participantContextId, number))
                .keyGeneratorParams(KEY_GENERATOR_PARAMS)
                .build();

        var addResult = addKeyPair(participantContextId, descriptor);
        if (addResult.failed()) {
            throw failure(DSP_PROVISIONING_FAILED, keyId, addResult.getFailureDetail());
        }
        try {
            return publishedKey(participantContextId, did, descriptor);
        } catch (RuntimeException e) {
            revokeAfterFailedAdd(descriptor);
            throw e;
        }
    }

    private static void requireCentralServerSecretStore(String keyStoreId) {
        if (!CENTRAL_SERVER_SECRET_STORE_ID.equals(keyStoreId)) {
            throw failure(DSP_PROVISIONING_FAILED, keyStoreId,
                    "the key store must be " + CENTRAL_SERVER_SECRET_STORE_ID);
        }
    }

    private ServiceResult<Void> addKeyPair(String participantContextId, KeyDescriptor descriptor) {
        try {
            return keyPairService.addKeyPair(participantContextId, descriptor, false);
        } catch (RuntimeException e) {
            discardKeyMaterialUnlessRecorded(participantContextId, descriptor);
            throw e;
        }
    }

    private IssuerKey publishedKey(String participantContextId, String did, KeyDescriptor descriptor) {
        var added = recordsOf(participantContextId).stream()
                .filter(keyPair -> descriptor.getResourceId().equals(keyPair.getId()))
                .findFirst()
                .orElseThrow(() -> failure(DSP_PROVISIONING_FAILED, descriptor.getKeyId(),
                        "the new key pair record is missing"));
        requirePublished(participantContextId, did, added);
        return issuerKey(added, IssuerKeyState.PUBLISHED);
    }

    private IdentityHubParticipantContext requireContextOf(String participantContextId) {
        if (participantContextId.isBlank()) {
            throw failure(DSP_PROVISIONING_FAILED, participantContextId, "participantContextId must not be blank");
        }
        var context = participantContextService.getParticipantContext(participantContextId);
        if (context.failed()) {
            throw failure(DSP_PROVISIONING_FAILED, participantContextId, context.getFailureDetail());
        }
        return context.getContent();
    }

    private void requirePublished(String participantContextId, String did, KeyPairResource added) {
        var didResource = didDocumentService.findById(did);
        var inDocument = didResource != null && didResource.getDocument() != null
                && didResource.getDocument().getVerificationMethod().stream()
                .anyMatch(method -> added.getKeyId().equals(method.getId()));
        if (!inDocument) {
            throw failure(DSP_PROVISIONING_FAILED, added.getKeyId(),
                    "the DID document has no verification method for the new key");
        }
        if (didResource.getStateAsEnum() != DidState.PUBLISHED) {
            throw failure(DSP_PROVISIONING_FAILED, added.getKeyId(), "the DID document is not published");
        }
        var privateKey = privateKeyResolver.resolvePrivateKey(participantContextId, added.getPrivateKeyAlias());
        if (privateKey.failed()) {
            throw failure(DSP_PROVISIONING_FAILED, added.getKeyId(),
                    "the private key of the new key cannot be resolved: " + privateKey.getFailureDetail());
        }
    }

    private void revokeAfterFailedAdd(KeyDescriptor descriptor) {
        try {
            var revoked = keyPairService.revokeKey(descriptor.getResourceId(), null);
            if (revoked.failed()) {
                warnRevokeFailed(descriptor.getKeyId(), revoked.getFailureDetail());
            }
        } catch (RuntimeException e) {
            warnRevokeFailed(descriptor.getKeyId(), e.getMessage());
        }
    }

    /**
     * Discards the key material that an add which threw may have left in the vault. EDC documents
     * {@code discardKeyMaterial} for added key pairs only. It is safe here because it runs only when no record with
     * the new key id exists, so no key pair can lose its private key.
     */
    private void discardKeyMaterialUnlessRecorded(String participantContextId, KeyDescriptor descriptor) {
        try {
            var recorded = recordsOf(participantContextId).stream()
                    .anyMatch(keyPair -> descriptor.getKeyId().equals(keyPair.getKeyId()));
            if (!recorded) {
                keyPairService.discardKeyMaterial(participantContextId, descriptor);
            }
        } catch (RuntimeException e) {
            monitor.warning(("Issuer: could not discard the key material of key %s after a failed add, it may still be "
                    + "in the vault and block the next add: %s").formatted(descriptor.getKeyId(), e.getMessage()));
        }
    }

    private void warnRevokeFailed(String keyId, String detail) {
        monitor.warning("Issuer: could not revoke key %s after a failed add, the key may still be listed: %s"
                .formatted(keyId, detail));
    }

    private Collection<KeyPairResource> recordsOf(String participantContextId) {
        var result = keyPairService.query(ParticipantResource.queryByParticipantContextId(participantContextId)
                .limit(Integer.MAX_VALUE)
                .build());
        if (result.failed()) {
            throw failure(DSP_PROVISIONING_FAILED, participantContextId, result.getFailureDetail());
        }
        return result.getContent();
    }

    private static IssuerKey issuerKey(KeyPairResource keyPair, IssuerKeyState state) {
        return IssuerKey.newBuilder()
                .setKeyId(keyPair.getKeyId())
                .setState(state)
                .setGeneratedAtMillis(keyPair.getTimestamp())
                .setKeyStoreId(CENTRAL_SERVER_SECRET_STORE_ID)
                .build();
    }

    private Optional<IssuerKeyState> stateOf(KeyPairResource keyPair) {
        var state = KeyPairState.from(keyPair.getState());
        if (state == null) {
            monitor.warning("Issuer: leaving key %s out of the list, it has the unknown state code %d"
                    .formatted(keyPair.getKeyId(), keyPair.getState()));
            return Optional.empty();
        }
        return switch (state) {
            // TODO A sole activated key without the default flag still signs in EDC. Once keys can switch signing,
            //  map that key to SIGNING here.
            case ACTIVATED -> Optional.of(keyPair.isDefaultPair() ? IssuerKeyState.SIGNING : IssuerKeyState.PUBLISHED);
            case ROTATED -> Optional.of(IssuerKeyState.RETIRED);
            case CREATED, REVOKED -> Optional.empty();
        };
    }
}
