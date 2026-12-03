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

import org.assertj.core.api.AbstractThrowableAssert;
import org.eclipse.edc.identityhub.spi.did.DidDocumentService;
import org.eclipse.edc.identityhub.spi.did.model.DidResource;
import org.eclipse.edc.identityhub.spi.did.model.DidState;
import org.eclipse.edc.identityhub.spi.keypair.KeyPairService;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairResource;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairState;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyDescriptor;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyPairUsage;
import org.eclipse.edc.keys.spi.PrivateKeyResolver;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKey;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState;

import java.security.PrivateKey;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.entry;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.DSP_PROVISIONING_FAILED;
import static org.niis.xroad.ds.identity.IssuerKeyStores.CENTRAL_SERVER_SECRET_STORE_ID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.DID_DOCUMENT_LACKS_KEY;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.ISSUER_DID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.NEW_KEY_TIMESTAMP;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.PARTICIPANT_CONTEXT_ID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.SUBSCRIBER_FAILED;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.alias;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.didResourceWithMethod;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.issuerKey;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.keyId;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.keyPair;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.newKeyPair;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.participantContext;

@ExtendWith(MockitoExtension.class)
class IssuerKeyManagerTest {

    private static final int UNKNOWN_STATE_CODE = 999;
    private static final String PUBLISHED_KEY_ID = "published";
    private static final String UNKNOWN_KEY_ID = "mystery-key";
    private static final String VAULT_DOWN = "vault down";

    @Mock
    private IdentityHubParticipantContextService participantContextService;
    @Mock
    private KeyPairService keyPairService;
    @Mock
    private DidDocumentService didDocumentService;
    @Mock
    private PrivateKeyResolver privateKeyResolver;
    @Mock
    private Monitor monitor;
    @Mock
    private PrivateKey privateKey;
    @Captor
    private ArgumentCaptor<QuerySpec> querySpecCaptor;
    @Captor
    private ArgumentCaptor<KeyDescriptor> descriptorCaptor;

    private IssuerKeyManager manager;

    @BeforeEach
    void setUp() {
        manager = new IssuerKeyManager(keyPairService, participantContextService, didDocumentService,
                privateKeyResolver, monitor);
        lenient().when(privateKeyResolver.resolvePrivateKey(any(), any())).thenReturn(Result.success(privateKey));
    }

    @Test
    void listKeysMapsTheEdcStateAndHidesCreatedAndRevokedRecords() {
        stubRecords(List.of(
                keyPair("signing", KeyPairState.ACTIVATED, true, 1_000),
                keyPair(PUBLISHED_KEY_ID, KeyPairState.ACTIVATED, false, 2_000),
                keyPair("retired", KeyPairState.ROTATED, false, 3_000),
                keyPair("created", KeyPairState.CREATED, false, 4_000),
                keyPair("revoked", KeyPairState.REVOKED, false, 5_000)));

        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID)).containsExactly(
                issuerKey("signing", IssuerKeyState.SIGNING, 1_000),
                issuerKey(PUBLISHED_KEY_ID, IssuerKeyState.PUBLISHED, 2_000),
                issuerKey("retired", IssuerKeyState.RETIRED, 3_000));
    }

    @Test
    void listKeysReturnsEveryKeyWhenTwoAreSigning() {
        stubRecords(List.of(
                keyPair("first", KeyPairState.ACTIVATED, true, 1_000),
                keyPair("second", KeyPairState.ACTIVATED, true, 2_000)));

        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID)).containsExactly(
                issuerKey("first", IssuerKeyState.SIGNING, 1_000),
                issuerKey("second", IssuerKeyState.SIGNING, 2_000));
    }

    @Test
    void listKeysListsPublishedKeysWhenNoneIsSigning() {
        stubRecords(List.of(keyPair(PUBLISHED_KEY_ID, KeyPairState.ACTIVATED, false, 1_000)));

        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID))
                .containsExactly(issuerKey(PUBLISHED_KEY_ID, IssuerKeyState.PUBLISHED, 1_000));
    }

    @Test
    void listKeysQueriesOnlyTheGivenParticipantWithoutResultLimit() {
        stubParticipantContext();
        when(keyPairService.query(querySpecCaptor.capture())).thenReturn(ServiceResult.success(List.of()));

        manager.listKeys(PARTICIPANT_CONTEXT_ID);

        var spec = querySpecCaptor.getValue();
        assertQueriesEveryRecordOfTheParticipant(spec);
        assertThat(spec.getOffset()).isZero();
    }

    @Test
    void listKeysSortsByGenerationTimeThenByKeyId() {
        stubRecords(List.of(
                keyPair("late", KeyPairState.ACTIVATED, false, 3_000),
                keyPair("b-same-time", KeyPairState.ACTIVATED, false, 2_000),
                keyPair("early", KeyPairState.ACTIVATED, true, 1_000),
                keyPair("a-same-time", KeyPairState.ROTATED, false, 2_000)));

        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID)).containsExactly(
                issuerKey("early", IssuerKeyState.SIGNING, 1_000),
                issuerKey("a-same-time", IssuerKeyState.RETIRED, 2_000),
                issuerKey("b-same-time", IssuerKeyState.PUBLISHED, 2_000),
                issuerKey("late", IssuerKeyState.PUBLISHED, 3_000));
    }

    @Test
    void listKeysLeavesOutAnUnknownStateAndLogsAWarningNamingTheKey() {
        var unknown = KeyPairResource.Builder.newInstance()
                .id(UNKNOWN_KEY_ID)
                .keyId(UNKNOWN_KEY_ID)
                .participantContextId(PARTICIPANT_CONTEXT_ID)
                .privateKeyAlias("mystery-key-alias")
                .usage(KeyPairUsage.CREDENTIAL_SIGNING)
                .state(UNKNOWN_STATE_CODE)
                .timestamp(1_000)
                .build();
        stubRecords(List.of(unknown, keyPair(PUBLISHED_KEY_ID, KeyPairState.ACTIVATED, false, 2_000)));

        assertThat(manager.listKeys(PARTICIPANT_CONTEXT_ID))
                .containsExactly(issuerKey(PUBLISHED_KEY_ID, IssuerKeyState.PUBLISHED, 2_000));
        verify(monitor).warning(argThat((String message) -> message.contains(UNKNOWN_KEY_ID)
                && message.contains(String.valueOf(UNKNOWN_STATE_CODE))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void listKeysFailsForABlankParticipant(String blank) {
        assertThatThrownBy(() -> manager.listKeys(blank)).satisfies(IssuerKeyManagerTest::assertProvisioningFailure);
        verify(keyPairService, never()).query(any(QuerySpec.class));
    }

    @Test
    void listKeysFailsForAParticipantWithoutContext() {
        stubMissingParticipantContext();

        assertThatThrownBy(() -> manager.listKeys(PARTICIPANT_CONTEXT_ID))
                .satisfies(IssuerKeyManagerTest::assertProvisioningFailure);
        verify(keyPairService, never()).query(any(QuerySpec.class));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "other-store", "CENTRAL-SERVER-SECRET-STORE"})
    void addKeyRefusesAnyKeyStoreOtherThanTheCentralServerSecretStoreBeforeCreatingAKey(String keyStoreId) {
        var thrown = catchThrowable(() -> manager.addKey(PARTICIPANT_CONTEXT_ID, keyStoreId));

        verifyNoInteractions(keyPairService, participantContextService, didDocumentService, privateKeyResolver);
        assertThat(thrown).satisfies(IssuerKeyManagerTest::assertProvisioningFailure)
                .hasMessageContaining(CENTRAL_SERVER_SECRET_STORE_ID)
                .satisfies(error -> assertThat(((XrdRuntimeException) error).getErrorCodeMetadata())
                        .isEqualTo(Stream.ofNullable(keyStoreId).toList()));
    }

    @Test
    void addKeyNumbersKeyAndAliasAfterEveryRecordWhateverItsState() {
        var states = KeyPairState.values();
        var existing = IntStream.rangeClosed(1, states.length)
                .mapToObj(number -> keyPair(keyId(number), states[number - 1], false, number))
                .toList();
        stubAddedKey(existing, states.length + 1);

        addWithCentralServerStore();

        var added = addedDescriptor();
        assertThat(added.getKeyId()).isEqualTo(keyId(states.length + 1));
        assertThat(added.getPrivateKeyAlias()).isEqualTo(alias(states.length + 1));
    }

    @Test
    void addKeyCountsRecordsOfTheGivenParticipantWithoutResultLimit() {
        stubAddedKey(List.of(), 1);

        addWithCentralServerStore();

        verify(keyPairService, atLeastOnce()).query(querySpecCaptor.capture());
        assertQueriesEveryRecordOfTheParticipant(querySpecCaptor.getAllValues().getFirst());
    }

    @Test
    void addKeyAsksForAnEs256KeyWithTheDefaultsOfTheFirstKey() {
        stubAddedKey(List.of(), 1);

        addWithCentralServerStore();

        var added = addedDescriptor();
        var defaults = KeyDescriptor.Builder.newInstance().keyId(keyId(1)).privateKeyAlias("alias").build();
        assertThat(added.getKeyGeneratorParams()).containsOnly(entry("algorithm", "EC"), entry("curve", "secp256r1"));
        assertThat(added.getUsage()).isNotEmpty().isEqualTo(defaults.getUsage());
        assertThat(added.isActive()).isEqualTo(defaults.isActive());
    }

    @Test
    void addKeyReturnsThePublishedKey() {
        stubAddedKey(List.of(keyPair(keyId(1), KeyPairState.ACTIVATED, true, 1_000)), 2);

        assertThat(addWithCentralServerStore()).isEqualTo(issuerKey(keyId(2), IssuerKeyState.PUBLISHED, NEW_KEY_TIMESTAMP));
        verify(keyPairService, never()).revokeKey(any(), any());
    }

    @ParameterizedTest
    @MethodSource("didResourcesWithoutTheNewKey")
    void addKeyFailsAndRevokesTheNewKeyWhenTheDidDocumentLacksIt(DidResource didResource) {
        assertAddRolledBack(DID_DOCUMENT_LACKS_KEY, () -> {
            stubAddedKey(List.of(), 1);
            when(didDocumentService.findById(ISSUER_DID)).thenReturn(didResource);
        });
    }

    @Test
    void addKeyFailsAndRevokesTheNewKeyWhenTheDidDocumentIsNotPublished() {
        assertAddRolledBack("the DID document is not published", () -> {
            stubAddedKey(List.of(), 1);
            var notPublished = DidResource.Builder.newInstance().did(ISSUER_DID).state(DidState.GENERATED)
                    .document(didResourceWithMethod(keyId(1)).getDocument()).build();
            when(didDocumentService.findById(ISSUER_DID)).thenReturn(notPublished);
        });
    }

    @Test
    void addKeyFailsAndRevokesTheNewKeyWhenThePrivateKeyDoesNotResolve() {
        assertAddRolledBack("the private key of the new key cannot be resolved: not in the vault", () -> {
            stubAddedKey(List.of(), 1);
            when(privateKeyResolver.resolvePrivateKey(PARTICIPANT_CONTEXT_ID, alias(1)))
                    .thenReturn(Result.failure("not in the vault"));
        });
    }

    @Test
    void addKeyFailsAndRevokesTheNewKeyWhenTheRequeryThrows() {
        assertAddRolledBack("database down", () -> {
            stubParticipantContext();
            var added = new AtomicBoolean();
            when(keyPairService.query(any(QuerySpec.class))).thenAnswer(_ -> {
                if (added.get()) {
                    throw new IllegalStateException("database down");
                }
                return ServiceResult.success(List.of());
            });
            when(keyPairService.addKeyPair(any(), any(), eq(false))).thenAnswer(_ -> {
                added.set(true);
                return ServiceResult.success();
            });
        });
    }

    @Test
    void addKeyFailsAndRevokesTheNewKeyWhenTheNewRecordIsMissing() {
        assertAddRolledBack("the new key pair record is missing", () -> {
            stubRecords(List.of());
            when(keyPairService.addKeyPair(any(), any(), eq(false))).thenReturn(ServiceResult.success());
        });
    }

    @Test
    void addKeyFailsAndRevokesTheNewKeyWhenTheDidDocumentLookupThrows() {
        assertAddRolledBack("did store down", () -> {
            stubAddedKey(List.of(), 1);
            when(didDocumentService.findById(ISSUER_DID)).thenThrow(new IllegalStateException("did store down"));
        });
    }

    @Test
    void addKeyFailsAndRevokesTheNewKeyWhenThePrivateKeyResolveThrows() {
        assertAddRolledBack(VAULT_DOWN, () -> {
            stubAddedKey(List.of(), 1);
            when(privateKeyResolver.resolvePrivateKey(PARTICIPANT_CONTEXT_ID, alias(1)))
                    .thenThrow(new IllegalStateException(VAULT_DOWN));
        });
    }

    @ParameterizedTest
    @MethodSource("existingRecordsNextToTheNewKey")
    void addKeyRevokesOnlyTheNewKeyAndNeverTheExistingRecord(int existingNumber, KeyPairState state, boolean defaultPair) {
        stubAddedKey(List.of(keyPair(keyId(existingNumber), state, defaultPair, 1_000)), 2);
        when(didDocumentService.findById(ISSUER_DID)).thenReturn(null);
        when(keyPairService.revokeKey(any(), any())).thenReturn(ServiceResult.success());

        assertAddFails().satisfies(IssuerKeyManagerTest::assertProvisioningFailure);

        verifyNewKeyRevoked();
        verify(keyPairService, never()).revokeKey(keyId(existingNumber), null);
    }

    @ParameterizedTest
    @MethodSource("failingRevokes")
    void addKeyReturnsTheOriginalErrorAndLogsWhenTheRevokeFails(boolean revokeThrows, String revokeDetail) {
        stubAddedKey(List.of(), 1);
        when(didDocumentService.findById(ISSUER_DID)).thenReturn(null);
        var revoke = when(keyPairService.revokeKey(any(), any()));
        if (revokeThrows) {
            revoke.thenThrow(new IllegalStateException(revokeDetail));
        } else {
            revoke.thenReturn(ServiceResult.unexpected(revokeDetail));
        }

        assertAddFails().hasMessageEndingWith(DID_DOCUMENT_LACKS_KEY);

        verifyRevokeWarning(keyId(1), revokeDetail);
    }

    @Test
    void addKeyDiscardsTheKeyMaterialWhenTheAddThrowsAndLeavesNoRecord() {
        stubRecords(List.of());
        when(keyPairService.addKeyPair(any(), any(), eq(false))).thenThrow(new IllegalStateException(SUBSCRIBER_FAILED));

        assertAddFails().hasMessage(SUBSCRIBER_FAILED);

        var added = addedDescriptor();
        verify(keyPairService).discardKeyMaterial(PARTICIPANT_CONTEXT_ID, added);
        verify(keyPairService, never()).revokeKey(any(), any());
    }

    @Test
    void addKeyKeepsTheKeyMaterialWhenTheAddThrowsAndARecordExists() {
        var records = stubRecords(List.of());
        when(keyPairService.addKeyPair(any(), any(), eq(false))).thenAnswer(invocation -> {
            records.add(newKeyPair(invocation.getArgument(1)));
            throw new IllegalStateException(SUBSCRIBER_FAILED);
        });

        assertAddFails().hasMessage(SUBSCRIBER_FAILED);

        verify(keyPairService, never()).discardKeyMaterial(any(), any());
    }

    @Test
    void addKeyReturnsTheOriginalErrorAndLogsWhenTheDiscardThrows() {
        stubRecords(List.of());
        when(keyPairService.addKeyPair(any(), any(), eq(false))).thenThrow(new IllegalStateException(SUBSCRIBER_FAILED));
        doThrow(new IllegalStateException(VAULT_DOWN)).when(keyPairService).discardKeyMaterial(any(), any());

        assertAddFails().hasMessage(SUBSCRIBER_FAILED);

        verifyDiscardWarning(keyId(1), VAULT_DOWN);
    }

    @Test
    void addKeyReturnsTheOriginalErrorAndLogsWhenTheRecordCheckBeforeTheDiscardFails() {
        stubParticipantContext();
        var addThrew = new AtomicBoolean();
        when(keyPairService.query(any(QuerySpec.class))).thenAnswer(_ -> addThrew.get()
                ? ServiceResult.unexpected("query refused")
                : ServiceResult.success(List.of()));
        when(keyPairService.addKeyPair(any(), any(), eq(false))).thenAnswer(_ -> {
            addThrew.set(true);
            throw new IllegalStateException(SUBSCRIBER_FAILED);
        });

        assertAddFails().hasMessage(SUBSCRIBER_FAILED);

        verify(keyPairService, never()).discardKeyMaterial(any(), any());
        verifyDiscardWarning(keyId(1), "query refused");
    }

    @Test
    void addKeyFailsWithoutRevokeWhenTheKeyPairIsNotAdded() {
        stubRecords(List.of());
        when(keyPairService.addKeyPair(any(), any(), eq(false))).thenReturn(ServiceResult.conflict("key id taken"));

        assertAddFails().satisfies(IssuerKeyManagerTest::assertProvisioningFailure);

        verify(keyPairService, never()).revokeKey(any(), any());
        verify(keyPairService, never()).discardKeyMaterial(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void addKeyFailsForABlankParticipant(String blank) {
        assertThatThrownBy(() -> manager.addKey(blank, CENTRAL_SERVER_SECRET_STORE_ID))
                .satisfies(IssuerKeyManagerTest::assertProvisioningFailure);

        verify(keyPairService, never()).addKeyPair(any(), any(), eq(false));
    }

    @Test
    void addKeyFailsForAParticipantWithoutContext() {
        stubMissingParticipantContext();

        assertAddFails().satisfies(IssuerKeyManagerTest::assertProvisioningFailure);

        verify(keyPairService, never()).addKeyPair(any(), any(), eq(false));
    }

    private static void assertProvisioningFailure(Throwable thrown) {
        assertThat(thrown).isInstanceOfSatisfying(XrdRuntimeException.class,
                e -> assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue());
    }

    private AbstractThrowableAssert<?, ? extends Throwable> assertAddFails() {
        return assertThatThrownBy(this::addWithCentralServerStore);
    }

    private IssuerKey addWithCentralServerStore() {
        return manager.addKey(PARTICIPANT_CONTEXT_ID, CENTRAL_SERVER_SECRET_STORE_ID);
    }

    private void assertAddRolledBack(String details, Runnable arrangeFailure) {
        arrangeFailure.run();
        when(keyPairService.revokeKey(any(), any())).thenReturn(ServiceResult.success());

        assertAddFails().hasMessageEndingWith(details);

        verifyNewKeyRevoked();
    }

    private List<KeyPairResource> stubAddedKey(List<KeyPairResource> existing, int number) {
        var records = stubRecords(existing);
        when(keyPairService.addKeyPair(any(), any(), eq(false))).thenAnswer(invocation -> {
            records.add(newKeyPair(invocation.getArgument(1)));
            return ServiceResult.success();
        });
        lenient().when(didDocumentService.findById(ISSUER_DID)).thenReturn(didResourceWithMethod(keyId(number)));
        return records;
    }

    private List<KeyPairResource> stubRecords(List<KeyPairResource> existing) {
        stubParticipantContext();
        var records = new ArrayList<>(existing);
        when(keyPairService.query(any(QuerySpec.class))).thenAnswer(_ -> ServiceResult.success(List.copyOf(records)));
        return records;
    }

    private void stubParticipantContext() {
        when(participantContextService.getParticipantContext(PARTICIPANT_CONTEXT_ID))
                .thenReturn(ServiceResult.success(participantContext()));
    }

    private void stubMissingParticipantContext() {
        when(participantContextService.getParticipantContext(PARTICIPANT_CONTEXT_ID))
                .thenReturn(ServiceResult.notFound("no context"));
    }

    private static Stream<Arguments> didResourcesWithoutTheNewKey() {
        var withoutDocument = DidResource.Builder.newInstance().did(ISSUER_DID).state(DidState.PUBLISHED).build();
        return Stream.of(
                argumentSet("other key only", didResourceWithMethod(keyId(9))),
                argumentSet("no DID resource", (Object) null),
                argumentSet("no document", withoutDocument));
    }

    private static Stream<Arguments> existingRecordsNextToTheNewKey() {
        return Stream.of(
                argumentSet("a revoked record with the same key id", 2, KeyPairState.REVOKED, false),
                argumentSet("a signing key exists", 1, KeyPairState.ACTIVATED, true));
    }

    private static Stream<Arguments> failingRevokes() {
        return Stream.of(
                argumentSet("revoke refuses", false, "revoke refused"),
                argumentSet("revoke throws", true, "persistence failed"));
    }

    private KeyDescriptor addedDescriptor() {
        verify(keyPairService).addKeyPair(eq(PARTICIPANT_CONTEXT_ID), descriptorCaptor.capture(), eq(false));
        return descriptorCaptor.getValue();
    }

    private static void assertQueriesEveryRecordOfTheParticipant(QuerySpec spec) {
        assertThat(spec.getFilterExpression())
                .containsExactly(Criterion.criterion("participantContextId", "=", PARTICIPANT_CONTEXT_ID));
        assertThat(spec.getLimit()).isEqualTo(Integer.MAX_VALUE);
    }

    private void verifyNewKeyRevoked() {
        var added = addedDescriptor();
        verify(keyPairService).revokeKey(added.getResourceId(), null);
    }

    private void verifyRevokeWarning(String keyId, String detail) {
        verify(monitor).warning(argThat((String message) -> message.contains(keyId) && message.contains(detail)
                && message.contains("could not revoke") && message.contains("may still be listed")));
    }

    private void verifyDiscardWarning(String keyId, String detail) {
        verify(monitor).warning(argThat((String message) -> message.contains(keyId) && message.contains(detail)
                && message.contains("could not discard the key material")
                && message.contains("may still be in the vault and block the next add")));
    }
}
