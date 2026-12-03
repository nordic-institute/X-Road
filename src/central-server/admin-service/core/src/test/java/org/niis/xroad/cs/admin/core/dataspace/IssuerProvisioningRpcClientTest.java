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
package org.niis.xroad.cs.admin.core.dataspace;

import com.google.protobuf.Any;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.protobuf.StatusProto;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.core.exception.ErrorCode;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.rpc.client.RpcChannelFactory;
import org.niis.xroad.cs.admin.api.domain.CanSignCause;
import org.niis.xroad.cs.admin.api.domain.CanSignResult;
import org.niis.xroad.cs.admin.api.domain.IssuerKey;
import org.niis.xroad.cs.admin.api.domain.IssuerKeyState;
import org.niis.xroad.cs.admin.core.exception.IssuerServiceUnavailableException;
import org.niis.xroad.edc.issuer.provisioning.proto.AddIssuerKeyReq;
import org.niis.xroad.edc.issuer.provisioning.proto.AddIssuerKeyResp;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignResp;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateParticipantContextResp;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerProvisioningServiceGrpc;
import org.niis.xroad.edc.issuer.provisioning.proto.ListIssuerKeysReq;
import org.niis.xroad.edc.issuer.provisioning.proto.ListIssuerKeysResp;
import org.niis.xroad.edc.issuer.provisioning.proto.RevokeCredentialReq;
import org.niis.xroad.edc.issuer.provisioning.proto.RevokeCredentialResp;
import org.niis.xroad.rpc.error.XrdRuntimeExceptionProto;

import java.net.ServerSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.niis.xroad.edc.issuer.provisioning.proto.CanSignOutcome.ABSENT;
import static org.niis.xroad.edc.issuer.provisioning.proto.CanSignOutcome.CANNOT_SIGN;
import static org.niis.xroad.edc.issuer.provisioning.proto.CanSignOutcome.CAN_SIGN;
import static org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState.ISSUER_KEY_STATE_UNSPECIFIED;
import static org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState.PUBLISHED;
import static org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState.RETIRED;
import static org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState.SIGNING;

@SuppressWarnings("java:S2925")
@ExtendWith(MockitoExtension.class)
class IssuerProvisioningRpcClientTest {

    @Mock
    private RpcChannelFactory rpcChannelFactory;
    @Mock
    private IssuerProvisioningRpcChannelProperties channelProperties;

    private Server server;
    private ManagedChannel channel;
    private IssuerProvisioningRpcClient client;

    private RevokeCredentialResp configuredRevokeResp;
    private final AtomicReference<RevokeCredentialReq> capturedRevokeReq = new AtomicReference<>();

    private CanSignResp configuredCanSignResp;
    private final AtomicReference<CanSignReq> capturedCanSignReq = new AtomicReference<>();
    private long canSignDelayMillis;
    private boolean canSignUnavailable;

    private ListIssuerKeysResp configuredListIssuerKeysResp;
    private StatusRuntimeException configuredListIssuerKeysFailure;
    private final AtomicReference<ListIssuerKeysReq> capturedListIssuerKeysReq = new AtomicReference<>();

    private AddIssuerKeyResp configuredAddIssuerKeyResp;
    private StatusRuntimeException configuredAddIssuerKeyFailure;
    private final AtomicReference<AddIssuerKeyReq> capturedAddIssuerKeyReq = new AtomicReference<>();

    private ManagedChannel closedPortChannel;
    private IssuerProvisioningRpcClient closedPortClient;

    private final AtomicReference<CreateParticipantContextReq> capturedCreateParticipantContextReq = new AtomicReference<>();
    private ErrorCode configuredCreateParticipantContextError;
    private String configuredCreateParticipantContextRawErrorCode;

    @BeforeEach
    void setUp() throws Exception {
        var mockService = new IssuerProvisioningServiceGrpc.IssuerProvisioningServiceImplBase() {
            @Override
            public void revokeCredential(RevokeCredentialReq request, StreamObserver<RevokeCredentialResp> responseObserver) {
                capturedRevokeReq.set(request);
                responseObserver.onNext(configuredRevokeResp);
                responseObserver.onCompleted();
            }

            @Override
            public void canSign(CanSignReq request, StreamObserver<CanSignResp> responseObserver) {
                capturedCanSignReq.set(request);
                if (canSignUnavailable) {
                    responseObserver.onError(io.grpc.Status.UNAVAILABLE.asRuntimeException());
                    return;
                }
                if (canSignDelayMillis > 0) {
                    try {
                        Thread.sleep(canSignDelayMillis);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                responseObserver.onNext(configuredCanSignResp);
                responseObserver.onCompleted();
            }

            @Override
            public void listIssuerKeys(ListIssuerKeysReq request, StreamObserver<ListIssuerKeysResp> responseObserver) {
                capturedListIssuerKeysReq.set(request);
                if (configuredListIssuerKeysFailure != null) {
                    responseObserver.onError(configuredListIssuerKeysFailure);
                    return;
                }
                responseObserver.onNext(configuredListIssuerKeysResp);
                responseObserver.onCompleted();
            }

            @Override
            public void addIssuerKey(AddIssuerKeyReq request, StreamObserver<AddIssuerKeyResp> responseObserver) {
                capturedAddIssuerKeyReq.set(request);
                if (configuredAddIssuerKeyFailure != null) {
                    responseObserver.onError(configuredAddIssuerKeyFailure);
                    return;
                }
                responseObserver.onNext(configuredAddIssuerKeyResp);
                responseObserver.onCompleted();
            }

            @Override
            public void createParticipantContext(CreateParticipantContextReq request,
                                                 StreamObserver<CreateParticipantContextResp> responseObserver) {
                capturedCreateParticipantContextReq.set(request);
                if (configuredCreateParticipantContextRawErrorCode != null) {
                    responseObserver.onError(StatusProto.toStatusRuntimeException(
                            com.google.rpc.Status.newBuilder()
                                    .setCode(io.grpc.Status.Code.INTERNAL.value())
                                    .addDetails(Any.pack(XrdRuntimeExceptionProto.newBuilder()
                                            .setErrorCode(configuredCreateParticipantContextRawErrorCode)
                                            .build()))
                                    .build()));
                    return;
                }
                if (configuredCreateParticipantContextError != null) {
                    responseObserver.onError(StatusProto.toStatusRuntimeException(
                            com.google.rpc.Status.newBuilder()
                                    .setCode(io.grpc.Status.Code.INTERNAL.value())
                                    .addDetails(Any.pack(XrdRuntimeExceptionProto.newBuilder()
                                            .setErrorCode(configuredCreateParticipantContextError.code())
                                            .build()))
                                    .build()));
                    return;
                }
                responseObserver.onNext(CreateParticipantContextResp.getDefaultInstance());
                responseObserver.onCompleted();
            }
        };

        server = ServerBuilder.forPort(0).addService(mockService).build().start();
        channel = ManagedChannelBuilder.forAddress("localhost", server.getPort()).usePlaintext().build();
        when(rpcChannelFactory.createChannel(channelProperties)).thenReturn(channel);

        client = new IssuerProvisioningRpcClient(rpcChannelFactory, channelProperties);
        client.afterPropertiesSet();
    }

    @AfterEach
    void tearDown() {
        client.close();
        if (closedPortClient != null) {
            closedPortClient.close();
        }
        if (closedPortChannel != null) {
            closedPortChannel.shutdownNow();
        }
        if (channel != null) {
            channel.shutdownNow();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    void revokeCredentialForwardsAllFieldsAndReturnsRevokedCount() {
        configuredRevokeResp = RevokeCredentialResp.newBuilder().setRevokedCount(2).build();

        var revokedCount = client.revokeCredential("ctx-id", "did:web:ss1.example.com", 1_700_000_000_000L);

        assertThat(revokedCount).isEqualTo(2);
        var req = capturedRevokeReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo("ctx-id");
        assertThat(req.getHolderDid()).isEqualTo("did:web:ss1.example.com");
        assertThat(req.getIssuedBefore()).isEqualTo(1_700_000_000_000L);
    }

    @Test
    void revokeCredentialReturnsZeroWhenNoCredentialsRevoked() {
        configuredRevokeResp = RevokeCredentialResp.newBuilder().setRevokedCount(0).build();

        var revokedCount = client.revokeCredential("ctx-id", "did:web:ss1.example.com", 1_700_000_000_000L);

        assertThat(revokedCount).isZero();
    }

    @Test
    void listKeysMapsEveryStateKeyIdKeyStoreIdAndGenerationInstant() {
        configuredListIssuerKeysResp = ListIssuerKeysResp.newBuilder()
                .addKeys(protoKey("signing-key", SIGNING, 1_700_000_000_123L, "store-a"))
                .addKeys(protoKey("published-key", PUBLISHED, 1_700_000_001_456L, "store-b"))
                .addKeys(protoKey("retired-key", RETIRED, 1_700_000_002_789L, "store-c"))
                .build();

        var keys = client.listKeys("ctx-id");

        assertThat(capturedListIssuerKeysReq.get().getParticipantContextId()).isEqualTo("ctx-id");
        assertThat(keys).containsExactly(
                new IssuerKey("signing-key", IssuerKeyState.SIGNING, Instant.ofEpochMilli(1_700_000_000_123L), "store-a"),
                new IssuerKey("published-key", IssuerKeyState.PUBLISHED, Instant.ofEpochMilli(1_700_000_001_456L), "store-b"),
                new IssuerKey("retired-key", IssuerKeyState.RETIRED, Instant.ofEpochMilli(1_700_000_002_789L), "store-c"));
    }

    @Test
    void listKeysReturnsAnEmptyListWhenTheIssuerHasNoKeys() {
        configuredListIssuerKeysResp = ListIssuerKeysResp.getDefaultInstance();

        assertThat(client.listKeys("ctx-id")).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(KeyOperation.class)
    void keyOperationFailsWithAnInternalErrorOnAnUnspecifiedState(KeyOperation operation) {
        givenKeyOperationReplies(operation,
                protoKey("unknown-key", ISSUER_KEY_STATE_UNSPECIFIED, 1_700_000_000_000L, "store-a"));

        assertThatThrownBy(() -> operation.call.accept(client))
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.isCausedBy(ErrorCode.INTERNAL_ERROR)).isTrue();
                    assertThat(e.getDetails()).startsWith("Issuer Service returned an unknown issuer key state");
                });
    }

    /**
     * A closed port refuses the connection attempt outright; a wait-for-ready stub would instead queue the call
     * until {@link IssuerProvisioningRpcClient#FAIL_FAST_DEADLINE_MILLIS}.
     */
    @ParameterizedTest
    @EnumSource(KeyOperation.class)
    @Timeout(10)
    void keyOperationFailsFastWithIssuerServiceUnavailableOnAClosedPort(KeyOperation operation) throws Exception {
        var unreachableClient = givenAClientOnAClosedPort();

        var start = System.nanoTime();
        assertThatThrownBy(() -> operation.call.accept(unreachableClient))
                .isInstanceOf(IssuerServiceUnavailableException.class);
        var elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(elapsed).isLessThan(Duration.ofMillis(IssuerProvisioningRpcClient.FAIL_FAST_DEADLINE_MILLIS));
    }

    @ParameterizedTest
    @EnumSource(KeyOperation.class)
    void keyOperationFailsWithIssuerServiceUnavailableWhenTheIssuerServiceAnswersUnavailable(KeyOperation operation) {
        givenKeyOperationFails(operation, Status.UNAVAILABLE.asRuntimeException());

        assertThatThrownBy(() -> operation.call.accept(client)).isInstanceOf(IssuerServiceUnavailableException.class);
    }

    @ParameterizedTest
    @EnumSource(KeyOperation.class)
    void keyOperationFailsWithTheStatusItselfWhenTheIssuerServiceAnswersInternalWithoutErrorDetail(KeyOperation operation) {
        givenKeyOperationFails(operation, Status.INTERNAL.asRuntimeException());

        assertThatThrownBy(() -> operation.call.accept(client))
                .isInstanceOfSatisfying(StatusRuntimeException.class,
                        e -> assertThat(e.getStatus().getCode()).isEqualTo(Status.Code.INTERNAL));
    }

    @Test
    void listKeysFailsWithIssuerServiceUnavailableWhenTheIssuerServiceAnswersDeadlineExceeded() {
        configuredListIssuerKeysFailure = Status.DEADLINE_EXCEEDED.asRuntimeException();

        assertThatThrownBy(() -> client.listKeys("ctx-id")).isInstanceOf(IssuerServiceUnavailableException.class);
    }

    @ParameterizedTest
    @EnumSource(KeyOperation.class)
    void keyOperationFailsWithTheCodeOfTheErrorDetailTheIssuerServiceSends(KeyOperation operation) {
        givenKeyOperationFails(operation, failureWithErrorDetail(ErrorCode.DSP_PARTICIPANT_CONTEXT_FAILED));

        assertThatThrownBy(() -> operation.call.accept(client))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.isCausedBy(ErrorCode.DSP_PARTICIPANT_CONTEXT_FAILED)).isTrue());
    }

    @Test
    void addKeyForwardsTheParticipantAndKeyStoreAndMapsTheNewKey() {
        configuredAddIssuerKeyResp = AddIssuerKeyResp.newBuilder()
                .setKey(protoKey("new-key", PUBLISHED, 1_700_000_003_000L, "store-a"))
                .build();

        var key = client.addKey("ctx-id", "store-a");

        var req = capturedAddIssuerKeyReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo("ctx-id");
        assertThat(req.getKeyStoreId()).isEqualTo("store-a");
        assertThat(key).isEqualTo(
                new IssuerKey("new-key", IssuerKeyState.PUBLISHED, Instant.ofEpochMilli(1_700_000_003_000L), "store-a"));
    }

    @Test
    void addKeyFailsWithANetworkErrorWhenTheIssuerServiceAnswersDeadlineExceeded() {
        configuredAddIssuerKeyFailure = Status.DEADLINE_EXCEEDED.asRuntimeException();

        assertThatThrownBy(() -> client.addKey("ctx-id", "store-a"))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.isCausedBy(ErrorCode.NETWORK_ERROR)).isTrue());
    }

    @Test
    void canSignReturnsAbsentWhenParticipantContextIsMissing() {
        configuredCanSignResp = CanSignResp.newBuilder()
                .setOutcome(ABSENT)
                .build();

        var result = client.canSign("ctx-id");

        assertThat(result).isEqualTo(CanSignResult.absent());
        assertThat(capturedCanSignReq.get().getParticipantContextId()).isEqualTo("ctx-id");
    }

    @Test
    void canSignReturnsCanSignWithDidWhenIssuerCanSign() {
        configuredCanSignResp = CanSignResp.newBuilder()
                .setOutcome(CAN_SIGN)
                .setDid("did:web:issuer.example.com")
                .build();

        var result = client.canSign("ctx-id");

        assertThat(result).isEqualTo(CanSignResult.canSign("did:web:issuer.example.com"));
    }

    @Test
    void canSignReturnsCannotSignWithNoActiveKeyCause() {
        configuredCanSignResp = CanSignResp.newBuilder()
                .setOutcome(CANNOT_SIGN)
                .setCause(org.niis.xroad.edc.issuer.provisioning.proto.CanSignCause.NO_ACTIVE_KEY)
                .build();

        var result = client.canSign("ctx-id");

        assertThat(result).isEqualTo(CanSignResult.cannotSign(CanSignCause.NO_ACTIVE_KEY));
    }

    @Test
    void canSignReturnsCannotSignWithDidNotPublishedCause() {
        configuredCanSignResp = CanSignResp.newBuilder()
                .setOutcome(CANNOT_SIGN)
                .setCause(org.niis.xroad.edc.issuer.provisioning.proto.CanSignCause.DID_NOT_PUBLISHED)
                .build();

        var result = client.canSign("ctx-id");

        assertThat(result).isEqualTo(CanSignResult.cannotSign(CanSignCause.DID_NOT_PUBLISHED));
    }

    @Test
    void canSignReturnsCannotSignWithKeySecretNotReadableCause() {
        configuredCanSignResp = CanSignResp.newBuilder()
                .setOutcome(CANNOT_SIGN)
                .setCause(org.niis.xroad.edc.issuer.provisioning.proto.CanSignCause.KEY_SECRET_NOT_READABLE)
                .build();

        var result = client.canSign("ctx-id");

        assertThat(result).isEqualTo(CanSignResult.cannotSign(CanSignCause.KEY_SECRET_NOT_READABLE));
    }

    @Test
    void canSignReturnsCannotSignWithTimeoutCauseOnDeadlineOverrun() {
        configuredCanSignResp = CanSignResp.newBuilder()
                .setOutcome(CAN_SIGN)
                .setDid("did:web:issuer.example.com")
                .build();
        canSignDelayMillis = 4_000;

        var result = client.canSign("ctx-id");

        assertThat(result).isEqualTo(CanSignResult.cannotSign(CanSignCause.TIMEOUT));
    }

    @Test
    void canSignReturnsCannotSignWithIssuerServiceUnreachableCauseOnAnyOtherGrpcFailure() {
        canSignUnavailable = true;

        var result = client.canSign("ctx-id");

        assertThat(result).isEqualTo(CanSignResult.cannotSign(CanSignCause.ISSUER_SERVICE_UNREACHABLE));
    }

    /**
     * A closed port refuses the connection attempt outright; a wait-for-ready stub would instead queue the call
     * until {@link IssuerProvisioningRpcClient#FAIL_FAST_DEADLINE_MILLIS} and come back as {@link CanSignCause#TIMEOUT}.
     */
    @Test
    @Timeout(10)
    void canSignReturnsCannotSignWithIssuerServiceUnreachableCauseFastOnAClosedPort() throws Exception {
        var unreachableClient = givenAClientOnAClosedPort();

        var start = System.nanoTime();
        var result = unreachableClient.canSign("ctx-id");
        var elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(result).isEqualTo(CanSignResult.cannotSign(CanSignCause.ISSUER_SERVICE_UNREACHABLE));
        assertThat(elapsed).isLessThan(Duration.ofMillis(IssuerProvisioningRpcClient.FAIL_FAST_DEADLINE_MILLIS));
    }

    @Test
    void createParticipantContextSwallowsAConflictFromTheIssuer() {
        configuredCreateParticipantContextError = ErrorCode.PARTICIPANT_CONTEXT_CONFLICT;

        client.createParticipantContext("ctx-id", "did:web:issuer.example.com", "https://issuer.example.com",
                "key-id", "key-alias");

        var req = capturedCreateParticipantContextReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo("ctx-id");
        assertThat(req.getDid()).isEqualTo("did:web:issuer.example.com");
    }

    @Test
    void createParticipantContextSwallowsAConflictSentWithItsOriginPrefix() {
        configuredCreateParticipantContextRawErrorCode = "dataspace." + ErrorCode.PARTICIPANT_CONTEXT_CONFLICT.code();

        client.createParticipantContext("ctx-id", "did:web:issuer.example.com", "https://issuer.example.com",
                "key-id", "key-alias");

        var req = capturedCreateParticipantContextReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo("ctx-id");
        assertThat(req.getDid()).isEqualTo("did:web:issuer.example.com");
    }

    @Test
    void createParticipantContextRethrowsAnyOtherErrorFromTheIssuer() {
        configuredCreateParticipantContextError = ErrorCode.DSP_PARTICIPANT_CONTEXT_FAILED;

        assertThatThrownBy(() -> client.createParticipantContext("ctx-id", "did:web:issuer.example.com",
                "https://issuer.example.com", "key-id", "key-alias"))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.isCausedBy(ErrorCode.DSP_PARTICIPANT_CONTEXT_FAILED)).isTrue());
    }

    private IssuerProvisioningRpcClient givenAClientOnAClosedPort() throws Exception {
        int closedPort;
        try (var probe = new ServerSocket(0)) {
            closedPort = probe.getLocalPort();
        }

        var closedPortChannelFactory = mock(RpcChannelFactory.class);
        var closedPortChannelProperties = mock(IssuerProvisioningRpcChannelProperties.class);
        closedPortChannel = ManagedChannelBuilder.forAddress("localhost", closedPort).usePlaintext().build();
        when(closedPortChannelFactory.createChannel(closedPortChannelProperties)).thenReturn(closedPortChannel);

        closedPortClient = new IssuerProvisioningRpcClient(closedPortChannelFactory, closedPortChannelProperties);
        closedPortClient.afterPropertiesSet();
        return closedPortClient;
    }

    private void givenKeyOperationReplies(KeyOperation operation, org.niis.xroad.edc.issuer.provisioning.proto.IssuerKey key) {
        Runnable stub = switch (operation) {
            case LIST_KEYS -> () -> configuredListIssuerKeysResp = ListIssuerKeysResp.newBuilder().addKeys(key).build();
            case ADD_KEY -> () -> configuredAddIssuerKeyResp = AddIssuerKeyResp.newBuilder().setKey(key).build();
        };
        stub.run();
    }

    private void givenKeyOperationFails(KeyOperation operation, StatusRuntimeException failure) {
        Runnable stub = switch (operation) {
            case LIST_KEYS -> () -> configuredListIssuerKeysFailure = failure;
            case ADD_KEY -> () -> configuredAddIssuerKeyFailure = failure;
        };
        stub.run();
    }

    private static StatusRuntimeException failureWithErrorDetail(ErrorCode errorCode) {
        return StatusProto.toStatusRuntimeException(com.google.rpc.Status.newBuilder()
                .setCode(Status.Code.INTERNAL.value())
                .addDetails(Any.pack(XrdRuntimeExceptionProto.newBuilder()
                        .setErrorCode(errorCode.code())
                        .build()))
                .build());
    }

    private static org.niis.xroad.edc.issuer.provisioning.proto.IssuerKey protoKey(
            String keyId, org.niis.xroad.edc.issuer.provisioning.proto.IssuerKeyState state, long generatedAtMillis,
            String keyStoreId) {
        return org.niis.xroad.edc.issuer.provisioning.proto.IssuerKey.newBuilder()
                .setKeyId(keyId)
                .setState(state)
                .setGeneratedAtMillis(generatedAtMillis)
                .setKeyStoreId(keyStoreId)
                .build();
    }

    @RequiredArgsConstructor
    private enum KeyOperation {
        LIST_KEYS(target -> target.listKeys("ctx-id")),
        ADD_KEY(target -> target.addKey("ctx-id", "store-a"));

        private final Consumer<IssuerProvisioningRpcClient> call;
    }
}
