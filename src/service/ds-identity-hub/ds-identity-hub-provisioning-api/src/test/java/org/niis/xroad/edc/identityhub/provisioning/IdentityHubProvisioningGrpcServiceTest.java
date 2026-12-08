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

import io.grpc.StatusRuntimeException;
import io.grpc.protobuf.StatusProto;
import io.grpc.stub.StreamObserver;
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.iam.did.spi.document.Service;
import org.eclipse.edc.iam.did.spi.resolution.DidResolverRegistry;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialFormat;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.VerifiableCredentialContainer;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderRequestState;
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.IdentityHubParticipantContext;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.CredentialRequestManager;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.CredentialOffer;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.CredentialUsage;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VcStatus;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VerifiableCredentialResource;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialOfferStore;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.persistence.EdcPersistenceException;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.result.StoreResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.rpc.server.RpcResponseHandler;
import org.niis.xroad.ds.identityhub.memberid.ParticipantMemberIdConfig;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.DeleteParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.DeleteParticipantContextResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetMembershipCredentialStatusReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetMembershipCredentialStatusResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetParticipantContextDidReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetParticipantContextDidResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.AdditionalMatchers.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.DSP_PARTICIPANT_CONTEXT_FAILED;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.CREDENTIAL_TYPE;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.DEFINITION_ID;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.JWT_FORMAT;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.MEMBER_CLASS;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.MEMBER_CODE;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.MEMBER_ID;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.MEMBER_INSTANCE;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.PARTICIPANT_CONTEXT_ID;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.credential;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.ensureRequest;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.holderRequestFor;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.memberCredential;

@ExtendWith(MockitoExtension.class)
class IdentityHubProvisioningGrpcServiceTest {

    private static final String REACHABLE_ISSUER_DID = "did:web:issuer.example.com";
    private static final String STORE_UNAVAILABLE = "store unavailable";
    private static final String UNREACHABLE_ISSUER_DID = "did:web:unreachable.example.com";
    private static final String OTHER_UNREACHABLE_ISSUER_DID = "did:web:also-unreachable.example.com";
    private static final String JWT_FORMAT_NAME = "VC1_0_JWT";

    @Mock
    private IdentityHubParticipantContextService participantContextService;
    @Mock
    private ParticipantMemberIdConfig memberIdConfig;
    @Mock
    private CredentialRequestManager credentialRequestManager;
    @Mock
    private CredentialStore credentialStore;
    @Mock
    private HolderCredentialRequestStore holderCredentialRequestStore;
    @Mock
    private CredentialOfferStore credentialOfferStore;
    @Mock
    private DidResolverRegistry didResolverRegistry;
    @Mock
    private Monitor monitor;
    @Mock
    private StreamObserver<CreateParticipantContextResp> createObserver;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-07T08:00:00Z"), ZoneOffset.UTC);
    private final FakeHolderCredentialRequestStore requestStore = new FakeHolderCredentialRequestStore();

    private IdentityHubProvisioningGrpcService service;

    @BeforeEach
    void setUp() {
        lenient().when(memberIdConfig.save(anyString(), anyString())).thenReturn(ServiceResult.success());
        lenient().when(memberIdConfig.remove(anyString())).thenReturn(ServiceResult.success());
        var backoff = new MembershipCredentialBackoff(requestStore, clock);
        service = new IdentityHubProvisioningGrpcService(participantContextService, memberIdConfig,
                credentialRequestManager,
                new MembershipCredentialStatusLookup(requestStore, new CredentialStateLookup(credentialStore),
                        backoff, monitor),
                backoff,
                new HolderDataLeftovers(holderCredentialRequestStore, credentialOfferStore),
                didResolverRegistry, new RpcResponseHandler(), monitor);
    }

    @AfterEach
    void tearDown() {
        service.close();
    }

    private void givenReachableIssuer(String did) {
        var document = DidDocument.Builder.newInstance()
                .id(did)
                .service(List.of(new Service("issuer-service", CredentialRequestManager.ISSUER_SERVICE_ENDPOINT_TYPE,
                        "https://issuer.example.com")))
                .build();
        when(didResolverRegistry.resolve(did)).thenReturn(Result.success(document));
    }

    private void givenUnreachableIssuer(String did) {
        when(didResolverRegistry.resolve(did)).thenReturn(Result.failure("DID document not reachable"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void createParticipantContextRejectsBlankParticipantContextId(String blank) {
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId(blank)
                .setDid("did:web:example.com")
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onError(any(StatusRuntimeException.class));
        verify(participantContextService, never()).createParticipantContext(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void createParticipantContextRejectsBlankDid(String blank) {
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid(blank)
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onError(any(StatusRuntimeException.class));
        verify(participantContextService, never()).createParticipantContext(any());
    }

    @Test
    void createParticipantContextKeepsStoredMemberIdOnConflictWhenReanchorFlagNotSet() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenReturn(Optional.of("TEST/GOV/1234"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/5678")
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onNext(CreateParticipantContextResp.getDefaultInstance());
        verify(createObserver).onCompleted();
        verify(memberIdConfig, never()).save(anyString(), anyString());
    }

    @Test
    void createParticipantContextStoresMissingMemberIdOnConflictWhenReanchorFlagNotSet() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenReturn(Optional.empty());
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/1234")
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onNext(CreateParticipantContextResp.getDefaultInstance());
        verify(createObserver).onCompleted();
        verify(memberIdConfig).save("ctx-1", "TEST/GOV/1234");
    }

    @Test
    void createParticipantContextFailsWhenMissingMemberIdCannotBeStoredOnConflict() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenReturn(Optional.empty());
        when(memberIdConfig.save(anyString(), anyString())).thenReturn(ServiceResult.unexpected("db down"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/1234")
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onError(any(StatusRuntimeException.class));
        verify(createObserver, never()).onCompleted();
    }

    @Test
    void createParticipantContextFailsWithoutWritingWhenMemberIdReadFailsOnConflictAndReanchorFlagNotSet() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenThrow(XrdRuntimeException.systemException(DSP_PARTICIPANT_CONTEXT_FAILED)
                .details(STORE_UNAVAILABLE)
                .build());
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/1234")
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onError(any(StatusRuntimeException.class));
        verify(createObserver, never()).onCompleted();
        verify(memberIdConfig, never()).save(anyString(), anyString());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void createParticipantContextFailsOnConflictWhenContextIsAbsent(boolean reanchor) {
        when(participantContextService.createParticipantContext(any()))
                .thenReturn(ServiceResult.conflict("key alias taken"));
        when(participantContextService.getParticipantContext("ctx-1")).thenReturn(ServiceResult.notFound("absent"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/1234")
                .setReanchorMemberIdOnConflict(reanchor)
                .build();

        service.createParticipantContext(request, createObserver);

        var error = ArgumentCaptor.forClass(Throwable.class);
        verify(createObserver).onError(error.capture());
        assertThat(StatusProto.fromThrowable(error.getValue()).getMessage()).contains("key alias taken");
        verify(createObserver, never()).onCompleted();
        verify(memberIdConfig, never()).save(anyString(), anyString());
    }

    @Test
    void createParticipantContextStoresMemberId() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.success(null));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/1234")
                .build();

        service.createParticipantContext(request, createObserver);

        verify(memberIdConfig).save("ctx-1", "TEST/GOV/1234");
        verify(createObserver).onCompleted();
    }

    @Test
    void createParticipantContextFailsWhenMemberIdCannotBeStored() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.success(null));
        when(memberIdConfig.save(anyString(), anyString())).thenReturn(ServiceResult.unexpected("db down"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/1234")
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onError(any(StatusRuntimeException.class));
        verify(createObserver, never()).onCompleted();
    }

    @Test
    void createParticipantContextReanchorsMemberIdOnConflictWhenFlagSetAndMemberIdChanged() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenReturn(Optional.of("TEST/GOV/1234"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/5678")
                .setReanchorMemberIdOnConflict(true)
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onNext(CreateParticipantContextResp.getDefaultInstance());
        verify(createObserver).onCompleted();
        verify(memberIdConfig).save("ctx-1", "TEST/GOV/5678");
    }

    @Test
    void createParticipantContextSkipsUpdateWhenMemberIdAlreadyMatches() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenReturn(Optional.of("TEST/GOV/1234"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/1234")
                .setReanchorMemberIdOnConflict(true)
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onNext(CreateParticipantContextResp.getDefaultInstance());
        verify(createObserver).onCompleted();
        verify(participantContextService, never()).updateParticipant(anyString(), any());
        verify(memberIdConfig, never()).save(anyString(), anyString());
    }

    @Test
    void createParticipantContextFailsOnConflictWhenContextLookupFails() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.unexpected("db unreachable"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/5678")
                .setReanchorMemberIdOnConflict(true)
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onError(any(StatusRuntimeException.class));
        verify(createObserver, never()).onCompleted();
        verify(memberIdConfig, never()).save(anyString(), anyString());
    }

    @Test
    void createParticipantContextSwallowsReanchorUpdateFailure() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenReturn(Optional.of("TEST/GOV/1234"));
        when(memberIdConfig.save(anyString(), anyString())).thenReturn(ServiceResult.unexpected("db down"));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/5678")
                .setReanchorMemberIdOnConflict(true)
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onNext(CreateParticipantContextResp.getDefaultInstance());
        verify(createObserver).onCompleted();
        verify(createObserver, never()).onError(any());
    }

    @Test
    void createParticipantContextSwallowsThrownReanchorFailure() {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.conflict("exists"));
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(existingContext()));
        when(memberIdConfig.find("ctx-1")).thenThrow(new IllegalStateException(STORE_UNAVAILABLE));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .setDid("did:web:example.com")
                .setMemberId("TEST/GOV/5678")
                .setReanchorMemberIdOnConflict(true)
                .build();

        service.createParticipantContext(request, createObserver);

        verify(createObserver).onNext(CreateParticipantContextResp.getDefaultInstance());
        verify(createObserver).onCompleted();
        verify(createObserver, never()).onError(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void deleteParticipantContextCompletesOnSuccess() {
        when(participantContextService.deleteParticipantContext("ctx-1")).thenReturn(ServiceResult.success());

        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        var request = DeleteParticipantContextReq.newBuilder().setParticipantContextId("ctx-1").build();

        service.deleteParticipantContext(request, observer);

        verify(observer).onNext(DeleteParticipantContextResp.getDefaultInstance());
        verify(observer).onCompleted();
        verify(observer, never()).onError(any());
        verify(memberIdConfig).remove("ctx-1");
        verify(participantContextService).deleteParticipantContext("ctx-1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void deleteParticipantContextIsIdempotentForAlreadyAbsentContext() {
        when(participantContextService.deleteParticipantContext("ctx-1")).thenReturn(ServiceResult.notFound("gone already"));

        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        var request = DeleteParticipantContextReq.newBuilder().setParticipantContextId("ctx-1").build();

        service.deleteParticipantContext(request, observer);

        verify(observer).onNext(DeleteParticipantContextResp.getDefaultInstance());
        verify(observer).onCompleted();
        verify(observer, never()).onError(any());
        verify(memberIdConfig).remove("ctx-1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void deleteParticipantContextFailsWhenCredentialRequestRowSurvivesTheStockCleanup() {
        var leased = holderRequestRow("request-1");
        when(participantContextService.deleteParticipantContext("ctx-1")).thenReturn(ServiceResult.success());
        when(holderCredentialRequestStore.query(any(QuerySpec.class))).thenReturn(List.of(leased));
        when(holderCredentialRequestStore.deleteById("request-1")).thenReturn(StoreResult.alreadyLeased("leased"));
        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        service.deleteParticipantContext(deleteRequest("ctx-1"), observer);
        verify(observer).onError(any(StatusRuntimeException.class));
        verify(observer, never()).onCompleted();
    }
    @Test
    @SuppressWarnings("unchecked")
    void deleteParticipantContextFailsWhenCredentialOfferRowSurvivesTheStockCleanup() {
        var leased = mock(CredentialOffer.class);
        when(leased.getId()).thenReturn("offer-1");
        when(participantContextService.deleteParticipantContext("ctx-1")).thenReturn(ServiceResult.success());
        when(credentialOfferStore.query(any(QuerySpec.class))).thenReturn(List.of(leased));
        when(credentialOfferStore.deleteById("offer-1")).thenReturn(StoreResult.alreadyLeased("leased"));
        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        service.deleteParticipantContext(deleteRequest("ctx-1"), observer);
        verify(observer).onError(any(StatusRuntimeException.class));
        verify(observer, never()).onCompleted();
    }
    @Test
    @SuppressWarnings("unchecked")
    void deleteRetryForAlreadyAbsentContextRemovesLeftoverRowsAndSucceeds() {
        var leftover = holderRequestRow("request-1");
        when(participantContextService.deleteParticipantContext("ctx-1")).thenReturn(ServiceResult.notFound("gone already"));
        when(holderCredentialRequestStore.query(any(QuerySpec.class))).thenReturn(List.of(leftover), List.of());
        when(holderCredentialRequestStore.deleteById("request-1")).thenReturn(StoreResult.success());
        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        service.deleteParticipantContext(deleteRequest("ctx-1"), observer);
        verify(holderCredentialRequestStore).deleteById("request-1");
        verify(observer).onNext(DeleteParticipantContextResp.getDefaultInstance());
        verify(observer).onCompleted();
        verify(observer, never()).onError(any());
    }
    @Test
    @SuppressWarnings("unchecked")
    void deleteRetryForAlreadyAbsentContextFailsWhileLeftoverRowIsStillLeased() {
        var leased = holderRequestRow("request-1");
        when(participantContextService.deleteParticipantContext("ctx-1")).thenReturn(ServiceResult.notFound("gone already"));
        when(holderCredentialRequestStore.query(any(QuerySpec.class))).thenReturn(List.of(leased));
        when(holderCredentialRequestStore.deleteById("request-1")).thenReturn(StoreResult.alreadyLeased("leased"));
        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        service.deleteParticipantContext(deleteRequest("ctx-1"), observer);
        verify(observer).onError(any(StatusRuntimeException.class));
        verify(observer, never()).onCompleted();
    }
    private static HolderCredentialRequest holderRequestRow(String id) {
        var row = mock(HolderCredentialRequest.class);
        when(row.getId()).thenReturn(id);
        return row;
    }
    private static DeleteParticipantContextReq deleteRequest(String participantContextId) {
        return DeleteParticipantContextReq.newBuilder().setParticipantContextId(participantContextId).build();
    }
    @Test
    @SuppressWarnings("unchecked")
    void deleteParticipantContextSurfacesErrorForNonNotFoundFailure() {
        when(participantContextService.deleteParticipantContext("ctx-1")).thenReturn(ServiceResult.unexpected("db unreachable"));

        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        var request = DeleteParticipantContextReq.newBuilder().setParticipantContextId("ctx-1").build();

        service.deleteParticipantContext(request, observer);

        verify(observer).onError(any(StatusRuntimeException.class));
        verify(observer, never()).onCompleted();
        verify(memberIdConfig).remove("ctx-1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void deleteParticipantContextSurfacesErrorWhenMemberIdCannotBeRemoved() {
        when(memberIdConfig.remove("ctx-1")).thenReturn(ServiceResult.unexpected("db down"));

        StreamObserver<DeleteParticipantContextResp> observer = mock(StreamObserver.class);
        var request = DeleteParticipantContextReq.newBuilder().setParticipantContextId("ctx-1").build();

        service.deleteParticipantContext(request, observer);

        verify(observer).onError(any(StatusRuntimeException.class));
        verify(observer, never()).onCompleted();
        verify(participantContextService, never()).deleteParticipantContext(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureMembershipCredentialSubmitsOnceWithGeneratedHolderPidThenReportsPending() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenAnswer(invocation -> {
                    String holderPid = invocation.getArgument(2);
                    requestStore.save(HolderCredentialRequest.Builder.newInstance()
                            .id(holderPid)
                            .issuerDid(invocation.getArgument(1))
                            .participantContextId(invocation.getArgument(0))
                            .requestedCredentials(invocation.getArgument(3))
                            .build());
                    return ServiceResult.success(holderPid);
                });
        var ensureRequest = EnsureMembershipCredentialReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(MEMBER_ID)
                .addIssuerDids(REACHABLE_ISSUER_DID)
                .setCredentialDefinitionId(DEFINITION_ID)
                .setCredentialType(CREDENTIAL_TYPE)
                .setFormat(JWT_FORMAT)
                .build();
        StreamObserver<EnsureMembershipCredentialResp> firstObserver = mock(StreamObserver.class);
        StreamObserver<EnsureMembershipCredentialResp> secondObserver = mock(StreamObserver.class);
        StreamObserver<GetMembershipCredentialStatusResp> statusObserver = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest, firstObserver);

        var holderPid = ArgumentCaptor.forClass(String.class);
        verify(credentialRequestManager).initiateRequest(
                eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), holderPid.capture(), any());
        assertThat(UUID.fromString(holderPid.getValue()).toString()).isEqualTo(holderPid.getValue());
        assertThat(holderPid.getValue()).isNotIn(PARTICIPANT_CONTEXT_ID, MEMBER_ID, REACHABLE_ISSUER_DID,
                DEFINITION_ID, CREDENTIAL_TYPE, JWT_FORMAT);
        assertThat(statusReported(firstObserver)).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);

        clearInvocations(credentialRequestManager);
        service.ensureMembershipCredential(ensureRequest, secondObserver);

        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
        assertThat(statusReported(secondObserver)).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);

        service.getMembershipCredentialStatus(GetMembershipCredentialStatusReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(MEMBER_ID)
                .setCredentialDefinitionId(DEFINITION_ID)
                .setFormat(JWT_FORMAT)
                .build(), statusObserver);

        var statusResponse = ArgumentCaptor.forClass(GetMembershipCredentialStatusResp.class);
        verify(statusObserver).onNext(statusResponse.capture());
        assertThat(statusResponse.getValue().getStatus())
                .isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void requestInFlightBehindNewerFailedRequestKeepsStatusPendingAndSubmitsNothing() {
        givenNoCredentialHeld();
        requestStore.save(holderRequest("in-flight-request", HolderRequestState.REQUESTED, 1_000L));
        requestStore.save(holderRequest("newer-failed-request", HolderRequestState.ERROR, 2_000L));
        var ensureRequest = EnsureMembershipCredentialReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(MEMBER_ID)
                .addIssuerDids(REACHABLE_ISSUER_DID)
                .setCredentialDefinitionId(DEFINITION_ID)
                .setCredentialType(CREDENTIAL_TYPE)
                .setFormat(JWT_FORMAT)
                .build();
        StreamObserver<EnsureMembershipCredentialResp> ensureObserver = mock(StreamObserver.class);
        StreamObserver<GetMembershipCredentialStatusResp> statusObserver = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest, ensureObserver);

        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
        assertThat(statusReported(ensureObserver)).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);

        service.getMembershipCredentialStatus(GetMembershipCredentialStatusReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(MEMBER_ID)
                .setCredentialDefinitionId(DEFINITION_ID)
                .setFormat(JWT_FORMAT)
                .build(), statusObserver);

        var statusResponse = ArgumentCaptor.forClass(GetMembershipCredentialStatusResp.class);
        verify(statusObserver).onNext(statusResponse.capture());
        assertThat(statusResponse.getValue().getStatus())
                .isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);
    }

    @ParameterizedTest
    @CsvSource({
            "ISSUED, MEMBERSHIP_CREDENTIAL_STATUS_ISSUED",
            "REQUESTED, MEMBERSHIP_CREDENTIAL_STATUS_ISSUED",
            "EXPIRED, MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED",
            "REVOKED, MEMBERSHIP_CREDENTIAL_STATUS_REVOKED",
            "ERROR, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "SUSPENDED, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "NOT_YET_VALID, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "INITIAL, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "REQUESTING, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "ISSUING, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE"})
    void heldCredentialDecidesTheStatusAndNothingIsSubmittedOrProbed(VcStatus held, MembershipCredentialStatus expected) {
        givenHeldCredential(memberCredential(1L, held, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));
        givenMatchingStoredMemberIdThatMustNotBeNeeded();
        givenFailedRequest();

        var ensured = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID, UNREACHABLE_ISSUER_DID));
        var reported = reportedStatus();

        assertThat(ensured).isEqualTo(expected);
        assertThat(reported).isEqualTo(expected);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
        verifyNoInteractions(didResolverRegistry);
    }

    @Test
    void secondEnsureOnAContextThatHoldsACredentialChangesNothing() {
        givenHeldCredential(memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));
        givenMatchingStoredMemberIdThatMustNotBeNeeded();
        requestStore.save(holderRequest("issued-request", HolderRequestState.ISSUED, 1_000L));

        var first = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));
        var second = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));

        assertThat(first).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
        assertThat(second).isEqualTo(first);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
        assertThat(requestStore.query(QuerySpec.Builder.newInstance().limit(100).build()))
                .extracting(HolderCredentialRequest::getId).containsExactly("issued-request");
    }

    @ParameterizedTest
    @CsvSource({"OTHER, COM, 222", "DEV, GOV, 222", "DEV, COM, 333"})
    void credentialWhoseSubjectClaimDiffersFromTheMemberIdIsNotHeld(String instance, String memberClass, String memberCode) {
        givenHeldCredential(memberCredential(1L, VcStatus.ISSUED, false, instance, memberClass, memberCode));

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    @Test
    void credentialWhoseMemberCodeClaimIsANumberIsHeld() {
        givenHeldCredential(
                memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, Integer.valueOf(MEMBER_CODE)));

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
    }

    @Test
    void credentialWithABlankSubjectClaimIsNotHeld() {
        givenHeldCredential(memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, " ", MEMBER_CODE));

        assertThat(reportedStatus(MEMBER_INSTANCE + "/ /" + MEMBER_CODE))
                .isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    @Test
    void newestMatchingCredentialDecidesAndOtherMembersOrSupersededCredentialsAreIgnored() {
        givenHeldCredential(
                memberCredential(1L, VcStatus.EXPIRED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE),
                memberCredential(2L, VcStatus.REVOKED, false, MEMBER_INSTANCE, MEMBER_CLASS, "111"),
                memberCredential(3L, VcStatus.ISSUED, true, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED);
    }

    @Test
    void ownerChangeAfterAFinishedRequestReportsAbsentWhilePreviousOwnersCredentialIsStored() {
        givenHeldCredential(memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, "111"));
        requestStore.save(holderRequest("previous-owner-request", HolderRequestState.ISSUED, 1_000L));

        assertThat(reportedStatus(MEMBER_ID)).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
        assertThat(reportedStatus("DEV/COM/111")).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
    }

    @ParameterizedTest
    @ValueSource(strings = {JWT_FORMAT, JWT_FORMAT_NAME})
    void credentialOfAnyIssuerCountsBecauseTheLookupHasNoIssuerCondition(String format) {
        givenHeldCredential(memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));

        var status = reportedStatus(MEMBER_ID, format);

        assertThat(status).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
        var query = ArgumentCaptor.forClass(QuerySpec.class);
        verify(credentialStore).query(query.capture());
        assertThat(query.getValue().getFilterExpression()).containsExactlyInAnyOrder(
                new Criterion("participantContextId", "=", PARTICIPANT_CONTEXT_ID),
                new Criterion("usage", "=", CredentialUsage.Holder.toString()),
                new Criterion("metadata.credentialObjectId", "=", DEFINITION_ID),
                new Criterion("verifiableCredential.format", "=", CredentialFormat.VC1_0_JWT.ordinal()));
        assertThat(query.getValue().getLimit()).isEqualTo(Integer.MAX_VALUE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "DEV/COM/111")
    void ensureSubmitsNothingAndReportsItsStatusWhenTheStoredMemberIdDiffersOrIsMissing(String storedMemberId) {
        givenNoCredentialHeld();
        givenStoredMemberId(storedMemberId);
        givenFailedRequest();

        var ensured = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));

        assertThat(ensured).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
    }

    static Stream<Named<Consumer<IdentityHubProvisioningGrpcServiceTest>>> unreadableStores() {
        return Stream.of(
                Named.of("the credential store reports a failure",
                        test -> when(test.credentialStore.query(any())).thenReturn(StoreResult.generalError(STORE_UNAVAILABLE))),
                Named.of("the credential store throws",
                        test -> when(test.credentialStore.query(any())).thenThrow(new EdcPersistenceException(STORE_UNAVAILABLE))),
                Named.of("no credential is held and the request store throws", test -> {
                    test.givenNoCredentialHeld();
                    test.requestStore.failQueriesWith(new EdcPersistenceException(STORE_UNAVAILABLE));
                }));
    }

    @ParameterizedTest
    @MethodSource("unreadableStores")
    void unreadableStoreGivesUnknownAndNothingIsSubmitted(Consumer<IdentityHubProvisioningGrpcServiceTest> breakStore) {
        breakStore.accept(this);
        givenMatchingStoredMemberIdThatMustNotBeNeeded();

        var ensured = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));
        var reported = reportedStatus();

        assertThat(ensured).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        assertThat(reported).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
    }

    @Test
    void heldCredentialDecidesTheStatusWhenTheRequestStoreIsUnreadable() {
        givenHeldCredential(memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));
        requestStore.failQueriesWith(new EdcPersistenceException(STORE_UNAVAILABLE));

        var ensured = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));
        var reported = reportedStatus();

        assertThat(ensured).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
        assertThat(reported).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
    }

    @Test
    void failedRequestThatJustFinishedSubmitsNothingProbesNoIssuerAndKeepsTheStatusError() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        requestStore.save(holderRequest("just-failed-request", HolderRequestState.ERROR, clock.millis()));

        var ensured = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID, UNREACHABLE_ISSUER_DID));
        var reported = reportedStatus();

        assertThat(ensured).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
        assertThat(reported).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
        verifyNoInteractions(didResolverRegistry);
    }

    @Test
    void newestRequestWithAnUnknownStateCodeGivesUnknownAndNothingIsSubmitted() {
        givenNoCredentialHeld();
        givenMatchingStoredMemberIdThatMustNotBeNeeded();
        requestStore.save(HolderCredentialRequest.Builder.newInstance()
                .id("unknown-state-request")
                .issuerDid(REACHABLE_ISSUER_DID)
                .participantContextId(PARTICIPANT_CONTEXT_ID)
                .requestedCredential(DEFINITION_ID, CREDENTIAL_TYPE, JWT_FORMAT)
                .state(999)
                .stateTimestamp(1_000L)
                .build());

        var ensured = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));
        var reported = reportedStatus();

        assertThat(ensured).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        assertThat(reported).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
    }

    @Test
    void heldCredentialWithAnUnknownStateCodeGivesUnknownAndNothingIsSubmitted() {
        givenHeldCredential(memberCredential(1L, null, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));
        givenMatchingStoredMemberIdThatMustNotBeNeeded();
        givenFailedRequest();

        var ensured = ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));
        var reported = reportedStatus();

        assertThat(ensured).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        assertThat(reported).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
    }

    @Test
    void credentialDeliveredAfterTheFirstCredentialReadIsReportedAsHeld() {
        var credential = memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE);
        var delivered = new AtomicBoolean();
        requestStore.save(holderRequest("delivered-request", HolderRequestState.REQUESTED, 1_000L));
        when(credentialStore.query(any())).thenAnswer(_ -> {
            if (delivered.get()) {
                return StoreResult.success(List.of(credential));
            }
            requestStore.save(holderRequest("delivered-request", HolderRequestState.ISSUED, 2_000L));
            delivered.set(true);
            return StoreResult.success(List.of());
        });

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureFailsWhenTheRequestSubmissionIsAConflict() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.conflict("already requested"));
        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest(REACHABLE_ISSUER_DID), observer);

        verify(observer).onError(any());
        verify(observer, never()).onNext(any());
        verify(observer, never()).onCompleted();
    }

    private void givenNoCredentialHeld() {
        givenHeldCredential();
    }

    private void givenHeldCredential(VerifiableCredentialResource... stored) {
        lenient().when(credentialStore.query(any())).thenReturn(StoreResult.success(List.of(stored)));
    }

    private void givenStoredMemberId(String memberId) {
        when(memberIdConfig.find(PARTICIPANT_CONTEXT_ID)).thenReturn(Optional.ofNullable(memberId));
    }

    private void givenMatchingStoredMemberIdThatMustNotBeNeeded() {
        lenient().when(memberIdConfig.find(PARTICIPANT_CONTEXT_ID)).thenReturn(Optional.of(MEMBER_ID));
    }

    private void givenFailedRequest() {
        requestStore.save(holderRequest("failed-request", HolderRequestState.ERROR, 1_000L));
    }

    @SuppressWarnings("unchecked")
    private MembershipCredentialStatus ensureStatus(EnsureMembershipCredentialReq request) {
        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);
        service.ensureMembershipCredential(request, observer);
        return statusReported(observer);
    }

    private MembershipCredentialStatus reportedStatus() {
        return reportedStatus(MEMBER_ID);
    }

    private MembershipCredentialStatus reportedStatus(String memberId) {
        return reportedStatus(memberId, JWT_FORMAT);
    }

    @SuppressWarnings("unchecked")
    private MembershipCredentialStatus reportedStatus(String memberId, String format) {
        StreamObserver<GetMembershipCredentialStatusResp> observer = mock(StreamObserver.class);
        service.getMembershipCredentialStatus(GetMembershipCredentialStatusReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(memberId)
                .setCredentialDefinitionId(DEFINITION_ID)
                .setFormat(format)
                .build(), observer);
        var response = ArgumentCaptor.forClass(GetMembershipCredentialStatusResp.class);
        verify(observer).onNext(response.capture());
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
        return response.getValue().getStatus();
    }

    private static HolderCredentialRequest holderRequest(String id, HolderRequestState state, long stateTimestamp) {
        return holderRequestFor(REACHABLE_ISSUER_DID, id, state, stateTimestamp);
    }

    private static MembershipCredentialStatus statusReported(StreamObserver<EnsureMembershipCredentialResp> observer) {
        var response = ArgumentCaptor.forClass(EnsureMembershipCredentialResp.class);
        verify(observer).onNext(response.capture());
        return response.getValue().getStatus();
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureUsesSoleCandidateWithoutProbing() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest(REACHABLE_ISSUER_DID), observer);

        verify(didResolverRegistry, never()).resolve(any());
        verify(credentialRequestManager).initiateRequest(eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), anyString(), any());
        verify(observer).onNext(any());
        verify(observer, never()).onError(any());
    }

    @Test
    void ensureLogsOneInfoLineWithContextRequestIdAndIssuerForASubmittedRequest() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));

        var holderPid = ArgumentCaptor.forClass(String.class);
        verify(credentialRequestManager).initiateRequest(
                eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), holderPid.capture(), any());
        verify(monitor).info(and(and(contains(PARTICIPANT_CONTEXT_ID), contains(holderPid.getValue())),
                contains(REACHABLE_ISSUER_DID)));
    }

    @Test
    void ensureLogsWarningOnceAndSubmitsOnceWhenTheNewestRequestWasIssuedButNoCredentialIsHeld() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        requestStore.save(holderRequest("issued-request", HolderRequestState.ISSUED, 1_000L));
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));

        verify(monitor).warning(contains(PARTICIPANT_CONTEXT_ID));
        verify(credentialRequestManager).initiateRequest(
                eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), anyString(), any());
    }

    @Test
    void ensureOfAFirstRequestLogsNoWarning() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));

        verify(credentialRequestManager).initiateRequest(
                eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), anyString(), any());
        verify(monitor, never()).warning(anyString());
    }

    @Test
    void ensureAfterAFailedRequestLogsNoWarning() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        givenFailedRequest();
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));

        verify(credentialRequestManager).initiateRequest(
                eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), anyString(), any());
        verify(monitor, never()).warning(anyString());
    }

    @Test
    void ensureAndStatusReadLogNothingWhenThePauseAfterAnIssuedRequestIsRunning() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        requestStore.save(holderRequest("issued-request", HolderRequestState.ISSUED, clock.millis()));

        ensureStatus(ensureRequest(REACHABLE_ISSUER_DID));
        reportedStatus();

        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
        verify(monitor, never()).info(anyString());
        verify(monitor, never()).warning(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureFailsWhenTheRequestSubmissionFails() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.unexpected("storage error"));

        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest(REACHABLE_ISSUER_DID), observer);

        verify(observer).onError(any(StatusRuntimeException.class));
        verify(observer, never()).onCompleted();
        verify(monitor, never()).info(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureFailsOverToTheNextIssuerDidWhenTheFirstIsUnreachable() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        givenUnreachableIssuer(UNREACHABLE_ISSUER_DID);
        givenReachableIssuer(REACHABLE_ISSUER_DID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest(UNREACHABLE_ISSUER_DID, REACHABLE_ISSUER_DID), observer);

        verify(credentialRequestManager).initiateRequest(eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), anyString(), any());
        verify(observer).onNext(any());
        verify(observer, never()).onError(any());
        await().untilAsserted(() -> verify(didResolverRegistry).resolve(UNREACHABLE_ISSUER_DID));
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureSelectsThePromptlyRespondingCandidateWhileTheOtherIsStillProbing() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        var releaseLoser = new CountDownLatch(1);
        when(didResolverRegistry.resolve(UNREACHABLE_ISSUER_DID)).thenAnswer(invocation -> {
            releaseLoser.await();
            return Result.failure("resolved only after the winner already returned");
        });
        givenReachableIssuer(REACHABLE_ISSUER_DID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        var start = System.nanoTime();
        service.ensureMembershipCredential(ensureRequest(UNREACHABLE_ISSUER_DID, REACHABLE_ISSUER_DID), observer);
        var elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(elapsed).isLessThan(Duration.ofSeconds(3));
        verify(credentialRequestManager).initiateRequest(eq(PARTICIPANT_CONTEXT_ID), eq(REACHABLE_ISSUER_DID), anyString(), any());
        verify(observer).onNext(any());
        verify(observer, never()).onError(any());

        await().untilAsserted(() -> verify(didResolverRegistry).resolve(UNREACHABLE_ISSUER_DID));
        releaseLoser.countDown();
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureTimesOutAfterTheOverallBoundWhenAllCandidatesHang() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        var releaseFirst = new CountDownLatch(1);
        var releaseSecond = new CountDownLatch(1);
        when(didResolverRegistry.resolve(UNREACHABLE_ISSUER_DID)).thenAnswer(invocation -> {
            releaseFirst.await();
            return Result.failure("resolved only after the deadline");
        });
        when(didResolverRegistry.resolve(OTHER_UNREACHABLE_ISSUER_DID)).thenAnswer(invocation -> {
            releaseSecond.await();
            return Result.failure("resolved only after the deadline");
        });

        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        var start = System.nanoTime();
        service.ensureMembershipCredential(ensureRequest(UNREACHABLE_ISSUER_DID, OTHER_UNREACHABLE_ISSUER_DID), observer);
        var elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(elapsed).isBetween(Duration.ofSeconds(4), Duration.ofSeconds(9));
        verify(observer).onError(any(StatusRuntimeException.class));
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());

        // the hung probes are still running in the background (never cancelled); release them now so they
        // conclude and record their outcome, same as a slow real resolver eventually timing out on its own.
        releaseFirst.countDown();
        releaseSecond.countDown();

        givenReachableIssuer(REACHABLE_ISSUER_DID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-2"));

        var followUpRequest = ensureRequest(UNREACHABLE_ISSUER_DID, OTHER_UNREACHABLE_ISSUER_DID, REACHABLE_ISSUER_DID);
        StreamObserver<EnsureMembershipCredentialResp> followUpObserver = mock(StreamObserver.class);

        // the release above only unblocks the hung probes; recording their outcome still races the assertions
        // below, so retry the follow-up call (with a clean invocation ledger each time) until both candidates
        // have settled into backoff and stopped being re-probed.
        await().untilAsserted(() -> {
            clearInvocations(didResolverRegistry, followUpObserver);
            service.ensureMembershipCredential(followUpRequest, followUpObserver);
            verify(didResolverRegistry, never()).resolve(UNREACHABLE_ISSUER_DID);
            verify(didResolverRegistry, never()).resolve(OTHER_UNREACHABLE_ISSUER_DID);
            verify(didResolverRegistry).resolve(REACHABLE_ISSUER_DID);
            verify(followUpObserver).onNext(any());
            verify(followUpObserver, never()).onError(any());
        });
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureMarksALoserUnreachableEvenWhenItsFailureLandsAfterTheWinnerAlreadyReturned() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        var releaseLoser = new CountDownLatch(1);
        when(didResolverRegistry.resolve(UNREACHABLE_ISSUER_DID)).thenAnswer(invocation -> {
            releaseLoser.await();
            return Result.failure("resolved only after the winner already returned");
        });
        givenReachableIssuer(REACHABLE_ISSUER_DID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        var request = ensureRequest(UNREACHABLE_ISSUER_DID, REACHABLE_ISSUER_DID);

        StreamObserver<EnsureMembershipCredentialResp> firstObserver = mock(StreamObserver.class);
        service.ensureMembershipCredential(request, firstObserver);
        verify(firstObserver).onNext(any());
        verify(firstObserver, never()).onError(any());

        // the loser only reports its failure now, well after the winner already made call 1 return.
        releaseLoser.countDown();

        StreamObserver<EnsureMembershipCredentialResp> secondObserver = mock(StreamObserver.class);

        // recording the late failure races this call, so retry (with a clean invocation ledger each time)
        // until the loser has settled into backoff and a follow-up call stops re-probing it.
        await().untilAsserted(() -> {
            clearInvocations(didResolverRegistry, secondObserver);
            service.ensureMembershipCredential(request, secondObserver);
            verify(didResolverRegistry, never()).resolve(UNREACHABLE_ISSUER_DID);
            verify(didResolverRegistry).resolve(REACHABLE_ISSUER_DID);
            verify(secondObserver).onNext(any());
            verify(secondObserver, never()).onError(any());
        });
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureSkipsUnreachableCandidateDuringItsBackoffWindow() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        givenUnreachableIssuer(UNREACHABLE_ISSUER_DID);
        givenReachableIssuer(REACHABLE_ISSUER_DID);
        when(credentialRequestManager.initiateRequest(anyString(), eq(REACHABLE_ISSUER_DID), anyString(), any()))
                .thenReturn(ServiceResult.success("issuer-pid-1"));

        var request = ensureRequest(UNREACHABLE_ISSUER_DID, REACHABLE_ISSUER_DID);

        StreamObserver<EnsureMembershipCredentialResp> firstObserver = mock(StreamObserver.class);
        service.ensureMembershipCredential(request, firstObserver);
        verify(firstObserver).onNext(any());

        // call 1 only waits for the winner; the loser's own outcome can still be landing after it returns.
        await().untilAsserted(() -> verify(didResolverRegistry, times(1)).resolve(UNREACHABLE_ISSUER_DID));

        StreamObserver<EnsureMembershipCredentialResp> secondObserver = mock(StreamObserver.class);
        await().untilAsserted(() -> {
            clearInvocations(didResolverRegistry, secondObserver);
            service.ensureMembershipCredential(request, secondObserver);
            verify(didResolverRegistry, never()).resolve(UNREACHABLE_ISSUER_DID);
            verify(didResolverRegistry).resolve(REACHABLE_ISSUER_DID);
            verify(secondObserver).onNext(any());
        });
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureFailsWithoutCreatingAnyRequestWhenNoCandidateIsReachable() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        givenUnreachableIssuer(UNREACHABLE_ISSUER_DID);
        givenUnreachableIssuer(OTHER_UNREACHABLE_ISSUER_DID);

        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest(UNREACHABLE_ISSUER_DID, OTHER_UNREACHABLE_ISSUER_DID), observer);

        verify(observer).onError(any(StatusRuntimeException.class));
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureRetriesAllCandidatesWhenEveryOneIsWithinItsBackoffWindow() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        givenUnreachableIssuer(UNREACHABLE_ISSUER_DID);
        givenUnreachableIssuer(OTHER_UNREACHABLE_ISSUER_DID);

        var request = ensureRequest(UNREACHABLE_ISSUER_DID, OTHER_UNREACHABLE_ISSUER_DID);

        StreamObserver<EnsureMembershipCredentialResp> firstObserver = mock(StreamObserver.class);
        service.ensureMembershipCredential(request, firstObserver);
        StreamObserver<EnsureMembershipCredentialResp> secondObserver = mock(StreamObserver.class);
        service.ensureMembershipCredential(request, secondObserver);

        verify(didResolverRegistry, times(2)).resolve(UNREACHABLE_ISSUER_DID);
        verify(didResolverRegistry, times(2)).resolve(OTHER_UNREACHABLE_ISSUER_DID);
        verify(firstObserver).onError(any(StatusRuntimeException.class));
        verify(secondObserver).onError(any(StatusRuntimeException.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void ensureFailsWithoutCreatingAnyRequestWhenTheCandidateSetIsEmpty() {
        givenNoCredentialHeld();
        givenStoredMemberId(MEMBER_ID);
        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);

        service.ensureMembershipCredential(ensureRequest(), observer);

        verify(observer).onError(any(StatusRuntimeException.class));
        verify(credentialRequestManager, never()).initiateRequest(any(), any(), any(), any());
    }

    @Test
    void newestNonSupersededCredentialInErrorStateGivesUnusable() {
        givenHeldCredential(
                memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE),
                memberCredential(2L, VcStatus.ERROR, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE),
                memberCredential(3L, VcStatus.EXPIRED, true, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE);
    }

    @Test
    void newerCredentialWinsOverRevokedNonSupersededPredecessor() {
        givenHeldCredential(
                memberCredential(1L, VcStatus.REVOKED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE),
                memberCredential(2L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE));

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
    }

    @ParameterizedTest
    @CsvSource({
            "ISSUED, -48, -1, MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED",
            "REQUESTED, -48, -1, MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED",
            "ISSUED, -48, 1, MEMBERSHIP_CREDENTIAL_STATUS_ISSUED",
            "REQUESTED, -48, 1, MEMBERSHIP_CREDENTIAL_STATUS_ISSUED",
            "REVOKED, -48, -1, MEMBERSHIP_CREDENTIAL_STATUS_REVOKED",
            "ERROR, -48, -1, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "ISSUED, 1, 48, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "REQUESTED, 1, 48, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE",
            "REVOKED, 1, 48, MEMBERSHIP_CREDENTIAL_STATUS_REVOKED",
            "ERROR, 1, 48, MEMBERSHIP_CREDENTIAL_STATUS_UNUSABLE"})
    void expiredAndNotYetValidAreDerivedOnlyForIssuedOrRequestedCredentials(
            VcStatus stored, long issuanceOffsetHours, long expiryOffsetHours, MembershipCredentialStatus expected) {
        var issuanceDate = Instant.now().plus(issuanceOffsetHours, ChronoUnit.HOURS);
        var expirationDate = Instant.now().plus(expiryOffsetHours, ChronoUnit.HOURS);
        givenHeldCredential(memberCredential(1L, stored, issuanceDate, expirationDate));

        assertThat(reportedStatus()).isEqualTo(expected);
    }

    static Stream<List<VerifiableCredentialResource>> storedCredentialsWithoutACurrentOne() {
        return Stream.of(List.of(),
                List.of(memberCredential(5L, VcStatus.EXPIRED, true, MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE)));
    }

    @ParameterizedTest
    @MethodSource("storedCredentialsWithoutACurrentOne")
    void noCurrentCredentialAndNoRequestGivesAbsent(List<VerifiableCredentialResource> stored) {
        givenHeldCredential(stored.toArray(VerifiableCredentialResource[]::new));

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    @Test
    void unsupportedFormatGivesUnknownAndTheCredentialStoreIsNotRead() {
        var status = reportedStatus(MEMBER_ID, "not-a-format");

        assertThat(status).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        verify(monitor).warning(contains("not-a-format"));
        verifyNoInteractions(credentialStore);
    }

    static Stream<EdcException> credentialLookupFailures() {
        return Stream.of(
                new EdcPersistenceException(STORE_UNAVAILABLE),
                new EdcException("connection unavailable"));
    }

    @ParameterizedTest
    @MethodSource("credentialLookupFailures")
    void credentialStoreThatThrowsGivesUnknownAndLogsWithoutStackTrace(EdcException failure) {
        when(credentialStore.query(any())).thenThrow(failure);

        var status = reportedStatus();

        assertThat(status).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
        verify(monitor).warning(and(contains(PARTICIPANT_CONTEXT_ID), contains(failure.getMessage())));
    }

    static Stream<Named<VerifiableCredentialResource>> credentialsWithoutCredentialContent() {
        var withoutContent = credential(1L, VcStatus.ISSUED, false);
        lenient().when(withoutContent.getVerifiableCredential()).thenReturn(null);
        var withoutCredential = credential(1L, VcStatus.REQUESTED, false);
        var container = new VerifiableCredentialContainer("raw", CredentialFormat.VC1_0_JWT, null);
        lenient().when(withoutCredential.getVerifiableCredential()).thenReturn(container);
        return Stream.of(
                Named.of("the record has no credential content", withoutContent),
                Named.of("the container has no credential", withoutCredential));
    }

    @ParameterizedTest
    @MethodSource("credentialsWithoutCredentialContent")
    void credentialWithoutCredentialContentIsNotHeldAndNoRequestGivesAbsent(VerifiableCredentialResource stored) {
        givenHeldCredential(stored);

        assertThat(reportedStatus()).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getParticipantContextDidReturnsDidWhenFound() {
        var context = mock(org.eclipse.edc.identityhub.spi.participantcontext.model.IdentityHubParticipantContext.class);
        when(context.getDid()).thenReturn("did:web:ih.example.test%3A7183");
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.success(context));

        StreamObserver<GetParticipantContextDidResp> observer = mock(StreamObserver.class);
        var request = GetParticipantContextDidReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .build();

        service.getParticipantContextDid(request, observer);

        verify(observer).onNext(GetParticipantContextDidResp.newBuilder()
                .setDid("did:web:ih.example.test%3A7183")
                .build());
        verify(observer).onCompleted();
    }

    @Test
    @SuppressWarnings("unchecked")
    void getParticipantContextDidReturnsNoDidOnlyForNotFound() {
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.notFound("ctx-1 not found"));

        StreamObserver<GetParticipantContextDidResp> observer = mock(StreamObserver.class);
        var request = GetParticipantContextDidReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .build();

        service.getParticipantContextDid(request, observer);

        verify(observer).onNext(GetParticipantContextDidResp.getDefaultInstance());
        verify(observer).onCompleted();
        verify(observer, never()).onError(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void getParticipantContextDidSurfacesErrorForNonNotFoundFailure() {
        when(participantContextService.getParticipantContext("ctx-1"))
                .thenReturn(ServiceResult.unexpected("db unreachable"));

        StreamObserver<GetParticipantContextDidResp> observer = mock(StreamObserver.class);
        var request = GetParticipantContextDidReq.newBuilder()
                .setParticipantContextId("ctx-1")
                .build();

        service.getParticipantContextDid(request, observer);

        verify(observer).onError(any(StatusRuntimeException.class));
        verify(observer, never()).onCompleted();
    }

    private static IdentityHubParticipantContext existingContext() {
        return IdentityHubParticipantContext.Builder.newInstance()
                .participantContextId("ctx-1")
                .did("did:web:example.com")
                .apiTokenAlias("ctx-1-apikey")
                .build();
    }
}
