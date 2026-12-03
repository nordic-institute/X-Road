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

import org.eclipse.edc.boot.vault.InMemoryVault;
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.iam.did.spi.document.VerificationMethod;
import org.eclipse.edc.identityhub.defaults.store.InMemoryKeyPairResourceStore;
import org.eclipse.edc.identityhub.did.DidDocumentServiceImpl;
import org.eclipse.edc.identityhub.keypairs.KeyPairObservableImpl;
import org.eclipse.edc.identityhub.keypairs.KeyPairServiceImpl;
import org.eclipse.edc.identityhub.spi.did.DidDocumentPublisher;
import org.eclipse.edc.identityhub.spi.did.model.DidResource;
import org.eclipse.edc.identityhub.spi.did.model.DidState;
import org.eclipse.edc.identityhub.spi.did.store.DidResourceStore;
import org.eclipse.edc.identityhub.spi.keypair.events.KeyPairActivated;
import org.eclipse.edc.identityhub.spi.keypair.events.KeyPairEventListener;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairResource;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairState;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyDescriptor;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyPairUsage;
import org.eclipse.edc.keys.KeyParserRegistryImpl;
import org.eclipse.edc.participantcontext.spi.types.ParticipantResource;
import org.eclipse.edc.spi.event.EventEnvelope;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.result.StoreResult;
import org.eclipse.edc.spi.telemetry.Telemetry;
import org.eclipse.edc.transaction.spi.NoopTransactionContext;
import org.eclipse.edc.transaction.spi.TransactionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKey;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState;

import java.security.PrivateKey;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.niis.xroad.ds.identity.IssuerKeyStores.CENTRAL_SERVER_SECRET_STORE_ID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.DID_DOCUMENT_LACKS_KEY;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.ISSUER_DID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.PARTICIPANT_CONTEXT_ID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.SUBSCRIBER_FAILED;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.activatedParticipantContextStore;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.alias;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.didWebPublisherRegistry;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.keyId;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.keyPair;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.participantContext;

/**
 * Runs {@link IssuerKeyManager#addKey} against the real EDC key pair service, so a successful add, the numbering of the
 * new key and the rollback of a failed add are checked against what EDC actually leaves behind in the key pair store,
 * the DID document and the vault.
 */
class IssuerKeyAddRealEdcTest {

    private final Monitor monitor = mock();
    private final InMemoryVault vault = new InMemoryVault(monitor, null);
    private final SnapshotKeyPairStore keyPairStore = new SnapshotKeyPairStore();
    private final KeyPairObservableImpl observable = new KeyPairObservableImpl();
    private final PersistedDidStore didStore = new PersistedDidStore();
    private final IdentityHubParticipantContextService participantContextService = mock();

    private KeyPairServiceImpl keyPairService;
    private IssuerKeyManager manager;

    @BeforeEach
    void setUp() {
        var participantContextStore = activatedParticipantContextStore();
        when(participantContextService.getParticipantContext(PARTICIPANT_CONTEXT_ID))
                .thenReturn(ServiceResult.success(participantContext()));

        var publisher = mock(DidDocumentPublisher.class);
        when(publisher.publish(ISSUER_DID)).thenAnswer(_ -> {
            didStore.markPublished();
            return Result.success();
        });
        var publisherRegistry = didWebPublisherRegistry(publisher);

        keyPairService = new KeyPairServiceImpl(keyPairStore, vault, monitor, observable,
                new RollbackTransactionContext(keyPairStore), participantContextStore, Clock.systemUTC());
        var didService = new DidDocumentServiceImpl(new NoopTransactionContext(), didStore.store(), publisherRegistry,
                participantContextStore, monitor, new KeyParserRegistryImpl(), new Telemetry());
        observable.registerListener(new KeyPairEventListener() {
            @Override
            public void activated(KeyPairResource activatedKeyPair, String type) {
                didService.on(EventEnvelope.Builder.newInstance()
                        .at(System.currentTimeMillis())
                        .id(UUID.randomUUID().toString())
                        .payload(KeyPairActivated.Builder.newInstance()
                                .keyId(activatedKeyPair.getKeyId())
                                .keyPairResource(activatedKeyPair)
                                .participantContextId(activatedKeyPair.getParticipantContextId())
                                .publicKey(activatedKeyPair.getSerializedPublicKey(), type)
                                .build())
                        .build());
            }
        });
        var privateKey = mock(PrivateKey.class);
        manager = new IssuerKeyManager(keyPairService, participantContextService, didService,
                (participantContextId, alias) -> vault.resolveSecret(participantContextId, alias) == null
                        ? Result.failure("no secret " + alias)
                        : Result.success(privateKey),
                monitor);

        seedSigningKey();
    }

    @Test
    void failedDidDocumentUpdateRevokesTheNewKeyAndRemovesItsPrivateKey() {
        didStore.rejectUpdates();

        assertThatThrownBy(this::addWithCentralServerStore)
                .hasMessageContaining(DID_DOCUMENT_LACKS_KEY);

        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID)).extracting(IssuerKey::getKeyId).containsExactly(keyId(1));
        assertThat(recordsWithKeyId(keyId(2))).singleElement()
                .satisfies(keyPair -> assertThat(keyPair.getState()).isEqualTo(KeyPairState.REVOKED.code()));
        assertThat(vault.resolveSecret(PARTICIPANT_CONTEXT_ID, alias(2))).isNull();
    }

    @Test
    void throwingSubscriberLeavesNoRecordAndRemovesThePrivateKey() {
        observable.registerListener(new KeyPairEventListener() {
            @Override
            public void added(KeyPairResource keypair, String type) {
                throw new IllegalStateException(SUBSCRIBER_FAILED);
            }
        });

        assertThatThrownBy(this::addWithCentralServerStore)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(SUBSCRIBER_FAILED);

        assertThat(recordsWithKeyId(keyId(2))).isEmpty();
        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID)).extracting(IssuerKey::getKeyId).containsExactly(keyId(1));
        assertThat(vault.resolveSecret(PARTICIPANT_CONTEXT_ID, alias(2))).isNull();
    }

    @Test
    void successfulAddPublishesTheNewKeyAndLeavesTheFirstKeySigning() {
        assertThat(addWithCentralServerStore().getKeyId()).isEqualTo(keyId(2));

        assertThat(didStore.verificationMethodIds()).containsExactly(keyId(1), keyId(2));
        assertThat(keyPairService.getActiveKeyPairForUsage(PARTICIPANT_CONTEXT_ID, KeyPairUsage.CREDENTIAL_SIGNING)
                .getContent().getKeyId()).isEqualTo(keyId(1));
        assertThat(vault.resolveSecret(PARTICIPANT_CONTEXT_ID, alias(2))).isNotNull();
        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID)).extracting(IssuerKey::getKeyId, IssuerKey::getState)
                .containsExactly(tuple(keyId(1), IssuerKeyState.SIGNING), tuple(keyId(2), IssuerKeyState.PUBLISHED));
    }

    @Test
    void addNumbersTheNewKeyAfterMoreRecordsThanTheDefaultQueryLimit() {
        var existingRecords = 51;
        for (var number = 2; number <= existingRecords; number++) {
            keyPairStore.create(keyPair(keyId(number), KeyPairState.REVOKED, false, number));
        }

        assertThat(addWithCentralServerStore().getKeyId()).isEqualTo(keyId(existingRecords + 1));
    }

    private IssuerKey addWithCentralServerStore() {
        return manager.addKey(PARTICIPANT_CONTEXT_ID, CENTRAL_SERVER_SECRET_STORE_ID);
    }

    private void seedSigningKey() {
        var added = keyPairService.addKeyPair(PARTICIPANT_CONTEXT_ID, KeyDescriptor.Builder.newInstance()
                .keyId(keyId(1))
                .privateKeyAlias(alias(1))
                .keyGeneratorParams(IssuerKeyManager.KEY_GENERATOR_PARAMS)
                .build(), true);
        assertThat(added.succeeded()).as("seeding failure: %s", added.getFailureDetail()).isTrue();
        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID)).singleElement()
                .satisfies(key -> assertThat(key.getState()).isEqualTo(IssuerKeyState.SIGNING));
    }

    private List<KeyPairResource> recordsWithKeyId(String keyId) {
        return keyPairService.query(ParticipantResource.queryByParticipantContextId(PARTICIPANT_CONTEXT_ID)
                        .limit(Integer.MAX_VALUE)
                        .build())
                .getContent().stream()
                .filter(keyPair -> keyId.equals(keyPair.getKeyId()))
                .toList();
    }

    /**
     * In-memory key pair store whose content can be restored to an earlier state.
     */
    private static final class SnapshotKeyPairStore extends InMemoryKeyPairResourceStore {

        Map<String, KeyPairResource> snapshot() {
            return new HashMap<>(store);
        }

        void restore(Map<String, KeyPairResource> snapshot) {
            store.clear();
            store.putAll(snapshot);
        }
    }

    /**
     * Rolls the key pair store back when a block throws, as a database transaction does. The vault is not part of it.
     */
    private record RollbackTransactionContext(SnapshotKeyPairStore keyPairStore) implements TransactionContext {

        @Override
        public void execute(TransactionBlock block) {
            execute(() -> {
                block.execute();
                return null;
            });
        }

        @Override
        public <T> T execute(ResultTransactionBlock<T> block) {
            var snapshot = keyPairStore.snapshot();
            try {
                return block.execute();
            } catch (RuntimeException e) {
                keyPairStore.restore(snapshot);
                throw e;
            }
        }

        @Override
        public void registerSynchronization(TransactionSynchronization sync) {
            throw new UnsupportedOperationException("the key pair service registers no synchronization");
        }
    }

    /**
     * Keeps the verification methods of the DID document as persisted. Every read returns a fresh document, so a change
     * that is not written back through {@code update} is not visible to the next reader, as with a database.
     */
    private static final class PersistedDidStore {
        private final List<VerificationMethod> persisted = new ArrayList<>();
        private final DidResourceStore store = mock();
        private boolean rejectUpdates;
        private DidState state = DidState.GENERATED;

        PersistedDidStore() {
            when(store.query(any(QuerySpec.class))).thenAnswer(_ -> List.of(freshResource()));
            when(store.queryForUpdate(any(QuerySpec.class))).thenAnswer(_ -> List.of(freshResource()));
            when(store.findById(ISSUER_DID)).thenAnswer(_ -> freshResource());
            when(store.update(any())).thenAnswer(invocation -> {
                if (rejectUpdates) {
                    return StoreResult.generalError("did store unavailable");
                }
                DidResource resource = invocation.getArgument(0);
                persisted.clear();
                persisted.addAll(resource.getDocument().getVerificationMethod());
                return StoreResult.success();
            });
        }

        DidResourceStore store() {
            return store;
        }

        List<String> verificationMethodIds() {
            return persisted.stream().map(VerificationMethod::getId).toList();
        }

        void rejectUpdates() {
            rejectUpdates = true;
        }

        void markPublished() {
            state = DidState.PUBLISHED;
        }

        private DidResource freshResource() {
            return DidResource.Builder.newInstance()
                    .did(ISSUER_DID)
                    .state(state)
                    .document(DidDocument.Builder.newInstance()
                            .id(ISSUER_DID)
                            .verificationMethod(new ArrayList<>(persisted))
                            .build())
                    .build();
        }
    }
}
