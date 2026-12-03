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
package org.niis.xroad.edc.issuer.provisioning;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.iam.did.spi.document.VerificationMethod;
import org.eclipse.edc.identityhub.spi.did.DidDocumentPublisher;
import org.eclipse.edc.identityhub.spi.did.DidDocumentPublisherRegistry;
import org.eclipse.edc.identityhub.spi.did.model.DidResource;
import org.eclipse.edc.identityhub.spi.did.model.DidState;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairResource;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairState;
import org.eclipse.edc.identityhub.spi.participantcontext.model.IdentityHubParticipantContext;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyDescriptor;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyPairUsage;
import org.eclipse.edc.participantcontext.spi.store.ParticipantContextStore;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContext;
import org.eclipse.edc.participantcontext.spi.types.ParticipantContextState;
import org.eclipse.edc.spi.result.StoreResult;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKey;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.niis.xroad.ds.identity.IssuerKeyStores.CENTRAL_SERVER_SECRET_STORE_ID;

/**
 * Constants, data builders and EDC stubs that the issuer key tests of this package share.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class IssuerKeyFixtures {

    static final String PARTICIPANT_CONTEXT_ID = "issuer";
    static final String ISSUER_DID = "did:web:issuer.example.com";
    static final String DID_DOCUMENT_LACKS_KEY = "the DID document has no verification method for the new key";
    static final String SUBSCRIBER_FAILED = "subscriber failed";
    static final long NEW_KEY_TIMESTAMP = 2_000;

    static String keyId(int number) {
        return ISSUER_DID + "#key-" + number;
    }

    static String alias(int number) {
        return PARTICIPANT_CONTEXT_ID + "-key-" + number;
    }

    static IdentityHubParticipantContext participantContext() {
        return IdentityHubParticipantContext.Builder.newInstance()
                .id(PARTICIPANT_CONTEXT_ID)
                .did(ISSUER_DID)
                .apiTokenAlias(PARTICIPANT_CONTEXT_ID + "-api-token-alias")
                .build();
    }

    static ParticipantContextStore activatedParticipantContextStore() {
        var store = mock(ParticipantContextStore.class);
        when(store.findById(any())).thenReturn(StoreResult.success(ParticipantContext.Builder.newInstance()
                .participantContextId(PARTICIPANT_CONTEXT_ID)
                .identity(ISSUER_DID)
                .state(ParticipantContextState.ACTIVATED)
                .build()));
        return store;
    }

    static DidDocumentPublisherRegistry didWebPublisherRegistry(DidDocumentPublisher publisher) {
        var registry = mock(DidDocumentPublisherRegistry.class);
        when(registry.getPublisher(startsWith("did:web:"))).thenReturn(publisher);
        return registry;
    }

    static KeyPairResource keyPair(String keyId, KeyPairState state, boolean defaultPair, long timestamp) {
        return KeyPairResource.Builder.newInstance()
                .id(keyId)
                .keyId(keyId)
                .participantContextId(PARTICIPANT_CONTEXT_ID)
                .privateKeyAlias(keyId + "-alias")
                .usage(KeyPairUsage.CREDENTIAL_SIGNING)
                .state(state.code())
                .isDefaultPair(defaultPair)
                .timestamp(timestamp)
                .build();
    }

    static KeyPairResource newKeyPair(KeyDescriptor descriptor) {
        return KeyPairResource.Builder.newInstance()
                .id(descriptor.getResourceId())
                .keyId(descriptor.getKeyId())
                .participantContextId(PARTICIPANT_CONTEXT_ID)
                .privateKeyAlias(descriptor.getPrivateKeyAlias())
                .usage(KeyPairUsage.CREDENTIAL_SIGNING)
                .state(KeyPairState.ACTIVATED.code())
                .isDefaultPair(false)
                .timestamp(NEW_KEY_TIMESTAMP)
                .build();
    }

    static IssuerKey issuerKey(String keyId, IssuerKeyState state, long generatedAtMillis) {
        return IssuerKey.newBuilder()
                .setKeyId(keyId)
                .setState(state)
                .setGeneratedAtMillis(generatedAtMillis)
                .setKeyStoreId(CENTRAL_SERVER_SECRET_STORE_ID)
                .build();
    }

    static DidResource didResourceWithMethod(String keyId) {
        var method = VerificationMethod.Builder.newInstance().id(keyId).type("JsonWebKey2020")
                .publicKeyJwk(Map.of("kty", "EC")).build();
        var document = DidDocument.Builder.newInstance().id(ISSUER_DID).verificationMethod(List.of(method)).build();
        return DidResource.Builder.newInstance().did(ISSUER_DID).document(document).state(DidState.PUBLISHED).build();
    }
}
