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
package org.niis.xroad.securityserver.restapi.config;

import com.apicatalog.did.Did;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.rpc.client.RpcChannelFactory;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.CredentialState;
import org.niis.xroad.edc.identityhub.provisioning.proto.DeleteParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.DeleteParticipantContextResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetCredentialRequestStateReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetCredentialRequestStateResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetCredentialStateReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetCredentialStateResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetMembershipCredentialStatusReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetMembershipCredentialStatusResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetParticipantContextDidReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetParticipantContextDidResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.IdentityHubProvisioningServiceGrpc;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import org.niis.xroad.edc.identityhub.provisioning.proto.RequestCredentialReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.RequestCredentialResp;
import org.niis.xroad.securityserver.restapi.service.IdentityHubProvisioningClient.CreateParticipantContextRequest;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityHubProvisioningRpcClientTest {

    private static final String CONTEXT_ID = "ctx-id";
    private static final String MEMBER_ID = "DEV/COM/222";
    private static final String CREDENTIAL_DEFINITION_ID = "cred-def-id";
    private static final String CREDENTIAL_TYPE = "XRoadMembershipCredential";
    private static final String CREDENTIAL_FORMAT = "VC1_0_JWT";

    @Mock
    private RpcChannelFactory rpcChannelFactory;
    @Mock
    private IdentityHubProvisioningRpcChannelProperties channelProperties;

    private Server server;
    private ManagedChannel channel;
    private IdentityHubProvisioningRpcClient client;

    private GetCredentialRequestStateResp configuredStateResp;
    private GetCredentialStateResp configuredCredentialStateResp;
    private GetMembershipCredentialStatusResp configuredMembershipStatusResp;
    private EnsureMembershipCredentialResp configuredEnsureResp;
    private GetParticipantContextDidResp configuredDidResp;
    private CreateParticipantContextResp configuredCreateResp =
            CreateParticipantContextResp.newBuilder().setMemberIdReanchored(true).build();
    private final AtomicReference<CreateParticipantContextReq> capturedCreateReq = new AtomicReference<>();
    private final AtomicReference<DeleteParticipantContextReq> capturedDeleteReq = new AtomicReference<>();
    private final AtomicReference<RequestCredentialReq> capturedRequestCredReq = new AtomicReference<>();
    private final AtomicReference<GetCredentialRequestStateReq> capturedRequestStateReq = new AtomicReference<>();
    private final AtomicReference<GetCredentialStateReq> capturedCredentialStateReq = new AtomicReference<>();
    private final AtomicReference<GetMembershipCredentialStatusReq> capturedMembershipStatusReq = new AtomicReference<>();
    private final AtomicReference<EnsureMembershipCredentialReq> capturedEnsureReq = new AtomicReference<>();

    @BeforeEach
    void setUp() throws Exception {
        var mockService = new IdentityHubProvisioningServiceGrpc.IdentityHubProvisioningServiceImplBase() {
            @Override
            public void createParticipantContext(CreateParticipantContextReq request,
                                                 StreamObserver<CreateParticipantContextResp> responseObserver) {
                capturedCreateReq.set(request);
                responseObserver.onNext(configuredCreateResp);
                responseObserver.onCompleted();
            }

            @Override
            public void requestCredential(RequestCredentialReq request,
                                          StreamObserver<RequestCredentialResp> responseObserver) {
                capturedRequestCredReq.set(request);
                responseObserver.onNext(RequestCredentialResp.newBuilder().setRequestId("req-42").build());
                responseObserver.onCompleted();
            }

            @Override
            public void deleteParticipantContext(DeleteParticipantContextReq request,
                                                 StreamObserver<DeleteParticipantContextResp> responseObserver) {
                capturedDeleteReq.set(request);
                responseObserver.onNext(DeleteParticipantContextResp.newBuilder().build());
                responseObserver.onCompleted();
            }

            @Override
            public void getCredentialRequestState(GetCredentialRequestStateReq request,
                                                  StreamObserver<GetCredentialRequestStateResp> responseObserver) {
                capturedRequestStateReq.set(request);
                responseObserver.onNext(configuredStateResp);
                responseObserver.onCompleted();
            }

            @Override
            public void getCredentialState(GetCredentialStateReq request,
                                           StreamObserver<GetCredentialStateResp> responseObserver) {
                capturedCredentialStateReq.set(request);
                responseObserver.onNext(configuredCredentialStateResp);
                responseObserver.onCompleted();
            }

            @Override
            public void getMembershipCredentialStatus(GetMembershipCredentialStatusReq request,
                                                      StreamObserver<GetMembershipCredentialStatusResp> responseObserver) {
                capturedMembershipStatusReq.set(request);
                responseObserver.onNext(configuredMembershipStatusResp);
                responseObserver.onCompleted();
            }

            @Override
            public void ensureMembershipCredential(EnsureMembershipCredentialReq request,
                                                   StreamObserver<EnsureMembershipCredentialResp> responseObserver) {
                capturedEnsureReq.set(request);
                responseObserver.onNext(configuredEnsureResp);
                responseObserver.onCompleted();
            }

            @Override
            public void getParticipantContextDid(GetParticipantContextDidReq request,
                                                 StreamObserver<GetParticipantContextDidResp> responseObserver) {
                responseObserver.onNext(configuredDidResp);
                responseObserver.onCompleted();
            }
        };

        server = ServerBuilder.forPort(0).addService(mockService).build().start();
        channel = ManagedChannelBuilder.forAddress("localhost", server.getPort()).usePlaintext().build();
        when(rpcChannelFactory.createChannel(channelProperties)).thenReturn(channel);

        client = new IdentityHubProvisioningRpcClient(rpcChannelFactory, channelProperties);
        client.afterPropertiesSet();
    }

    @AfterEach
    void tearDown() {
        client.close();
        if (channel != null) {
            channel.shutdownNow();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    void getCredentialRequestStateReturnsStatusWhenFound() {
        configuredStateResp = GetCredentialRequestStateResp.newBuilder()
                .setFound(true)
                .setStatus("ISSUED")
                .build();

        var result = client.getCredentialRequestState("holder-pid");

        assertThat(result).isEqualTo("ISSUED");
        assertThat(capturedRequestStateReq.get().getHolderPid()).isEqualTo("holder-pid");
    }

    @Test
    void getCredentialRequestStateReturnsNullWhenNotFound() {
        configuredStateResp = GetCredentialRequestStateResp.newBuilder()
                .setFound(false)
                .build();

        var result = client.getCredentialRequestState("holder-pid");

        assertThat(result).isNull();
    }

    @Test
    void getCredentialStateReturnsTheStateTheHubSent() {
        configuredCredentialStateResp = GetCredentialStateResp.newBuilder().setState(CredentialState.EXPIRED).build();

        var result = client.getCredentialState("holder-pid");

        assertThat(result).isEqualTo(CredentialState.EXPIRED);
        assertThat(capturedCredentialStateReq.get().getHolderPid()).isEqualTo("holder-pid");
    }

    @Test
    void getMembershipCredentialStatusForwardsAllFieldsAndReturnsTheStatusTheHubSent() {
        configuredMembershipStatusResp = GetMembershipCredentialStatusResp.newBuilder()
                .setStatus(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED)
                .build();

        var result = client.getMembershipCredentialStatus(CONTEXT_ID, MEMBER_ID, CREDENTIAL_DEFINITION_ID, CREDENTIAL_FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED);
        var req = capturedMembershipStatusReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo(CONTEXT_ID);
        assertThat(req.getMemberId()).isEqualTo(MEMBER_ID);
        assertThat(req.getCredentialDefinitionId()).isEqualTo(CREDENTIAL_DEFINITION_ID);
        assertThat(req.getFormat()).isEqualTo(CREDENTIAL_FORMAT);
    }

    @Test
    void getMembershipCredentialStatusMapsAnUnspecifiedStatusToUnknown() {
        configuredMembershipStatusResp = GetMembershipCredentialStatusResp.getDefaultInstance();

        var result = client.getMembershipCredentialStatus(CONTEXT_ID, MEMBER_ID, CREDENTIAL_DEFINITION_ID, CREDENTIAL_FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
    }

    @Test
    void getMembershipCredentialStatusMapsAnUnrecognizedStatusToUnknown() {
        configuredMembershipStatusResp = GetMembershipCredentialStatusResp.newBuilder().setStatusValue(99).build();

        var result = client.getMembershipCredentialStatus(CONTEXT_ID, MEMBER_ID, CREDENTIAL_DEFINITION_ID, CREDENTIAL_FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
    }

    @Test
    void getParticipantContextDidReturnsDidWhenPresent() {
        configuredDidResp = GetParticipantContextDidResp.newBuilder()
                .setDid("did:web:example")
                .build();

        assertThat(client.getParticipantContextDid("ctx-id")).contains("did:web:example");
    }

    @Test
    void getParticipantContextDidReturnsEmptyWhenAbsent() {
        configuredDidResp = GetParticipantContextDidResp.getDefaultInstance();

        assertThat(client.getParticipantContextDid("ctx-id")).isEmpty();
    }

    @Test
    void createIdentityHubParticipantContextForwardsAllFields() {
        var anchor = client.createIdentityHubParticipantContext(createRequest("member-id", true));

        var req = capturedCreateReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo("ctx-id");
        assertThat(req.getDid()).isEqualTo("did:web:example");
        assertThat(req.getMemberId()).isEqualTo("member-id");
        assertThat(req.getCredentialServiceUrl()).isEqualTo("https://cred.example/v1");
        assertThat(req.getKeyId()).isEqualTo("did:web:example#key-1");
        assertThat(req.getPrivateKeyAlias()).isEqualTo("ctx-id-key");
        assertThat(req.getReanchorMemberIdOnConflict()).isTrue();
        assertThat(anchor).isTrue();
    }

    @Test
    void createIdentityHubParticipantContextReportsConfirmedUnderKeepEvenWhenHubSendsNoAck() {
        configuredCreateResp = CreateParticipantContextResp.getDefaultInstance();

        var anchor = client.createIdentityHubParticipantContext(createRequest("member-id", false));

        assertThat(anchor).isTrue();
    }

    @Test
    void createIdentityHubParticipantContextSendsEmptyMemberIdWhenOwnerUnknown() {
        client.createIdentityHubParticipantContext(createRequest(null, false));

        var req = capturedCreateReq.get();
        assertThat(req.getMemberId()).isEmpty();
        assertThat(req.getReanchorMemberIdOnConflict()).isFalse();
    }

    @Test
    void createIdentityHubParticipantContextReportsUnconfirmedWhenHubDoesNotConfirmReanchor() {
        configuredCreateResp = CreateParticipantContextResp.getDefaultInstance();

        var anchor = client.createIdentityHubParticipantContext(createRequest("member-id", true));

        assertThat(anchor).isFalse();
    }

    private static CreateParticipantContextRequest createRequest(String memberId, boolean reanchorMemberIdOnConflict) {
        return CreateParticipantContextRequest.builder()
                .participantContextId("ctx-id")
                .did(Did.parse("did:web:example"))
                .memberId(memberId)
                .credentialServiceUrl("https://cred.example/v1")
                .keyId("did:web:example#key-1")
                .privateKeyAlias("ctx-id-key")
                .reanchorMemberIdOnConflict(reanchorMemberIdOnConflict)
                .build();
    }

    @Test
    void deleteIdentityHubParticipantContextForwardsParticipantContextId() {
        client.deleteIdentityHubParticipantContext("ctx-id");

        assertThat(capturedDeleteReq.get().getParticipantContextId()).isEqualTo("ctx-id");
    }

    @Test
    void requestMembershipCredentialReturnsRequestId() {
        var requestId = client.requestMembershipCredential("ctx-id", List.of("did:web:issuer1", "did:web:issuer2"), "holder-pid",
                "cred-def-id", CREDENTIAL_TYPE, "VC1_0_JWT");

        assertThat(requestId).isEqualTo("req-42");
        var req = capturedRequestCredReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo("ctx-id");
        assertThat(req.getIssuerDidsList()).containsExactly("did:web:issuer1", "did:web:issuer2");
        assertThat(req.getHolderPid()).isEqualTo("holder-pid");
        assertThat(req.getCredentialDefinitionId()).isEqualTo("cred-def-id");
        assertThat(req.getCredentialType()).isEqualTo(CREDENTIAL_TYPE);
        assertThat(req.getFormat()).isEqualTo("VC1_0_JWT");
    }

    @Test
    void ensureMembershipCredentialForwardsAllFieldsAndReturnsTheStatusTheHubSent() {
        configuredEnsureResp = EnsureMembershipCredentialResp.newBuilder()
                .setStatus(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING)
                .build();

        var result = client.ensureMembershipCredential(CONTEXT_ID, MEMBER_ID,
                List.of("did:web:issuer1", "did:web:issuer2"), CREDENTIAL_DEFINITION_ID,
                CREDENTIAL_TYPE, CREDENTIAL_FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING);
        var req = capturedEnsureReq.get();
        assertThat(req.getParticipantContextId()).isEqualTo(CONTEXT_ID);
        assertThat(req.getMemberId()).isEqualTo(MEMBER_ID);
        assertThat(req.getIssuerDidsList()).containsExactly("did:web:issuer1", "did:web:issuer2");
        assertThat(req.getCredentialDefinitionId()).isEqualTo(CREDENTIAL_DEFINITION_ID);
        assertThat(req.getCredentialType()).isEqualTo(CREDENTIAL_TYPE);
        assertThat(req.getFormat()).isEqualTo(CREDENTIAL_FORMAT);
    }

    @Test
    void ensureMembershipCredentialMapsAnUnspecifiedStatusToUnknown() {
        configuredEnsureResp = EnsureMembershipCredentialResp.getDefaultInstance();

        var result = client.ensureMembershipCredential(CONTEXT_ID, MEMBER_ID, List.of("did:web:issuer1"),
                CREDENTIAL_DEFINITION_ID, CREDENTIAL_TYPE, CREDENTIAL_FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
    }

    @Test
    void ensureMembershipCredentialMapsAnUnrecognizedStatusToUnknown() {
        configuredEnsureResp = EnsureMembershipCredentialResp.newBuilder().setStatusValue(99).build();

        var result = client.ensureMembershipCredential(CONTEXT_ID, MEMBER_ID, List.of("did:web:issuer1"),
                CREDENTIAL_DEFINITION_ID, CREDENTIAL_TYPE, CREDENTIAL_FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN);
    }
}
