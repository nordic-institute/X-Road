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

import io.grpc.ManagedChannel;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.core.exception.ErrorOrigin;
import org.niis.xroad.common.rpc.client.AbstractRpcClient;
import org.niis.xroad.common.rpc.client.RpcChannelFactory;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.CredentialState;
import org.niis.xroad.edc.identityhub.provisioning.proto.DeleteParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetCredentialRequestStateReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetCredentialStateReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetMembershipCredentialStatusReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetParticipantContextDidReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.IdentityHubProvisioningServiceGrpc;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import org.niis.xroad.edc.identityhub.provisioning.proto.RequestCredentialReq;
import org.niis.xroad.securityserver.restapi.service.IdentityHubProvisioningClient;
import org.niis.xroad.securityserver.restapi.service.IdentityHubProvisioningClient.CreateParticipantContextRequest;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;

import java.util.Collection;
import java.util.Optional;

/**
 * gRPC transport client for the IdentityHub provisioning service.
 */
@Slf4j
@RequiredArgsConstructor
public class IdentityHubProvisioningRpcClient extends AbstractRpcClient implements InitializingBean, DisposableBean {

    private final RpcChannelFactory rpcChannelFactory;
    private final IdentityHubProvisioningRpcChannelProperties channelProperties;

    private ManagedChannel channel;
    private IdentityHubProvisioningServiceGrpc.IdentityHubProvisioningServiceBlockingStub stub;

    @Override
    public ErrorOrigin getRpcOrigin() {
        return ErrorOrigin.DS_IDENTITY_HUB;
    }

    @Override
    public ManagedChannel getChannel() {
        return channel;
    }

    @Override
    public void afterPropertiesSet() {
        log.info("Initializing {} rpc client to {}:{}", getClass().getSimpleName(),
                channelProperties.host(), channelProperties.port());
        channel = rpcChannelFactory.createChannel(channelProperties);
        stub = IdentityHubProvisioningServiceGrpc.newBlockingStub(channel).withWaitForReady();
    }

    @Override
    public void close() {
        if (channel != null) {
            channel.shutdown();
        }
    }

    @Override
    public void destroy() {
        close();
    }

    /**
     * When no re-anchor is requested the hub is asked to confirm nothing, so its ack carries no
     * information and the anchor counts as confirmed regardless — including against a hub that
     * predates the ack field and leaves it at the proto3 default on every response.
     *
     * @see IdentityHubProvisioningClient#createParticipantContext
     */
    public boolean createIdentityHubParticipantContext(CreateParticipantContextRequest request) {
        var response = exec(() -> stub.createParticipantContext(CreateParticipantContextReq.newBuilder()
                .setParticipantContextId(request.participantContextId())
                .setDid(request.did().toString())
                .setMemberId(request.memberId() == null ? "" : request.memberId())
                .setCredentialServiceUrl(request.credentialServiceUrl())
                .setKeyId(request.keyId())
                .setPrivateKeyAlias(request.privateKeyAlias())
                .setReanchorMemberIdOnConflict(request.reanchorMemberIdOnConflict())
                .build()));
        return !request.reanchorMemberIdOnConflict() || response.getMemberIdReanchored();
    }

    public void deleteIdentityHubParticipantContext(String participantContextId) {
        exec(() -> stub.deleteParticipantContext(DeleteParticipantContextReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .build()));
    }

    public String requestMembershipCredential(String participantContextId, Collection<String> issuerDids, String holderPid,
                                              String credentialDefinitionId, String credentialType, String format) {
        var response = exec(() -> stub.requestCredential(RequestCredentialReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .addAllIssuerDids(issuerDids)
                .setHolderPid(holderPid)
                .setCredentialDefinitionId(credentialDefinitionId)
                .setCredentialType(credentialType)
                .setFormat(format)
                .build()));
        return response.getRequestId();
    }

    @Nullable
    public String getCredentialRequestState(String holderPid) {
        var response = exec(() -> stub.getCredentialRequestState(GetCredentialRequestStateReq.newBuilder()
                .setHolderPid(holderPid)
                .build()));
        return response.getFound() ? response.getStatus() : null;
    }

    public CredentialState getCredentialState(String holderPid) {
        return exec(() -> stub.getCredentialState(GetCredentialStateReq.newBuilder()
                .setHolderPid(holderPid)
                .build())).getState();
    }

    public MembershipCredentialStatus getMembershipCredentialStatus(String participantContextId, String memberId,
                                                                    String credentialDefinitionId, String format) {
        var status = exec(() -> stub.getMembershipCredentialStatus(GetMembershipCredentialStatusReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .setMemberId(memberId)
                .setCredentialDefinitionId(credentialDefinitionId)
                .setFormat(format)
                .build())).getStatus();
        return knownOrUnknown(status);
    }

    public MembershipCredentialStatus ensureMembershipCredential(String participantContextId, String memberId,
                                                                 Collection<String> issuerDids,
                                                                 String credentialDefinitionId, String credentialType,
                                                                 String format) {
        var status = exec(() -> stub.ensureMembershipCredential(EnsureMembershipCredentialReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .setMemberId(memberId)
                .addAllIssuerDids(issuerDids)
                .setCredentialDefinitionId(credentialDefinitionId)
                .setCredentialType(credentialType)
                .setFormat(format)
                .build())).getStatus();
        return knownOrUnknown(status);
    }

    private static MembershipCredentialStatus knownOrUnknown(MembershipCredentialStatus status) {
        return switch (status) {
            case MEMBERSHIP_CREDENTIAL_STATUS_UNSPECIFIED, UNRECOGNIZED ->
                    MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_UNKNOWN;
            default -> status;
        };
    }

    public Optional<String> getParticipantContextDid(String participantContextId) {
        var response = exec(() -> stub.getParticipantContextDid(GetParticipantContextDidReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .build()));
        return response.hasDid() ? Optional.of(response.getDid()) : Optional.empty();
    }
}
