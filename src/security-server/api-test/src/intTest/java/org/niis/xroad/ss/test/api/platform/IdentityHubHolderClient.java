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
package org.niis.xroad.ss.test.api.platform;

import io.grpc.ManagedChannel;
import lombok.RequiredArgsConstructor;
import org.awaitility.Awaitility;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.DeleteParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetMembershipCredentialStatusReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetParticipantContextDidReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.IdentityHubProvisioningServiceGrpc;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import org.niis.xroad.ss.test.api.Port;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Creates and deletes Identity Hub participant contexts over the stack's exposed provisioning gRPC, as a
 * client the server's mutual TLS accepts, and requests membership credentials for them. Public so a test in
 * another package can drive a holder through it.
 */
@RequiredArgsConstructor
@SuppressWarnings("checkstyle:magicnumber")
public final class IdentityHubHolderClient implements AutoCloseable {

    private static final String HOLDER_DID_TEMPLATE = "did:web:ss0%%3A7183:%s";
    private static final String CREDENTIAL_SERVICE_URL_TEMPLATE =
            "https://ds-identity-hub:7185/api/credentials/v1/participants/%s";
    private static final String CREDENTIAL_TYPE = "XRoadMembershipCredential";
    private static final String CREDENTIAL_FORMAT = "VC1_0_JWT";
    private static final MembershipCredentialStatus STATUS_ISSUED = MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED;
    private static final MembershipCredentialStatus STATUS_ERROR = MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR;
    private static final Duration STATUS_POLL_INTERVAL = Duration.ofSeconds(2);
    private static final Duration STATUS_POLL_TIMEOUT = Duration.ofSeconds(90);
    private static final Duration DELETE_PARTICIPANT_CONTEXT_POLL_INTERVAL = Duration.ofSeconds(1);
    private static final Duration DELETE_PARTICIPANT_CONTEXT_TIMEOUT = Duration.ofSeconds(90);

    private final ManagedChannel channel;

    /**
     * Builds a client wired to the given stack's exposed provisioning gRPC, with a client certificate issued
     * from the stack's OpenBao PKI.
     */
    public static IdentityHubHolderClient create(SsApiTestContainerSetup stack) {
        var channel = DsRpcChannelSupport.openMutualTlsChannel(stack, SsApiTestContainerSetup.DS_IDENTITY_HUB,
                Port.DS_RPC);
        return new IdentityHubHolderClient(channel);
    }

    /**
     * Creates a participant context for the given id, with a {@code did:web:} identity Identity Hub stores
     * and later returns unchanged from {@link #participantDid}. The DID's authority is the stack's
     * {@code ss0} address and the DID port it fans out to Identity Hub, so an issuer inside the stack
     * network resolves the holder's DID document. The credential service URL is the context's own DCP
     * storage endpoint inside the stack network, where an issuer delivers credentials.
     */
    public void createParticipantContext(String participantContextId) {
        var did = HOLDER_DID_TEMPLATE.formatted(participantContextId);
        stub().createParticipantContext(CreateParticipantContextReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .setDid(did)
                .setCredentialServiceUrl(CREDENTIAL_SERVICE_URL_TEMPLATE.formatted(participantContextId))
                .setKeyId(did + "#key-1")
                .setPrivateKeyAlias(participantContextId + "-key")
                .setReanchorMemberIdOnConflict(false)
                .build());
    }

    /**
     * Returns the DID Identity Hub stores for the given participant context, or empty if none exists.
     */
    Optional<String> participantDid(String participantContextId) {
        var response = stub().getParticipantContextDid(GetParticipantContextDidReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .build());
        return response.hasDid() ? Optional.of(response.getDid()) : Optional.empty();
    }

    /**
     * Deletes the given participant context, idempotently, retrying within a bounded wait until the server
     * accepts the call.
     */
    public void deleteParticipantContext(String participantContextId) {
        Awaitility.await()
                .pollDelay(Duration.ZERO)
                .pollInterval(DELETE_PARTICIPANT_CONTEXT_POLL_INTERVAL)
                .atMost(DELETE_PARTICIPANT_CONTEXT_TIMEOUT)
                .ignoreExceptions()
                .untilAsserted(() -> stub().deleteParticipantContext(DeleteParticipantContextReq.newBuilder()
                        .setParticipantContextId(participantContextId)
                        .build()));
    }

    /**
     * Ensures a membership credential request for the given holder participant context, targeting the given
     * issuer DID and credential definition, as a Security Server does through Identity Hub, and returns the
     * resulting status. The member id stays blank on creation and here: the server submits only when the stored
     * member id equals the request's, and a blank id keeps the holder token unsigned.
     */
    public MembershipCredentialStatus ensureMembershipCredential(String participantContextId, String issuerDid,
                                                                 String credentialDefinitionId) {
        return stub().ensureMembershipCredential(EnsureMembershipCredentialReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .addIssuerDids(issuerDid)
                .setCredentialDefinitionId(credentialDefinitionId)
                .setCredentialType(CREDENTIAL_TYPE)
                .setFormat(CREDENTIAL_FORMAT)
                .build()).getStatus();
    }

    /**
     * Polls the given participant context's membership credential status until it is terminal
     * ({@code ISSUED} or {@code ERROR}), within a bounded wait, and returns that status.
     */
    public MembershipCredentialStatus awaitTerminalMembershipCredentialStatus(String participantContextId,
                                                                              String credentialDefinitionId) {
        var terminalStatus = new AtomicReference<MembershipCredentialStatus>();
        Awaitility.await()
                .pollDelay(Duration.ZERO)
                .pollInterval(STATUS_POLL_INTERVAL)
                .atMost(STATUS_POLL_TIMEOUT)
                .until(() -> {
                    var status = membershipCredentialStatus(participantContextId, credentialDefinitionId);
                    terminalStatus.set(status);
                    return STATUS_ISSUED.equals(status) || STATUS_ERROR.equals(status);
                });
        return terminalStatus.get();
    }

    /**
     * Returns the given participant context's current membership credential status without waiting.
     */
    public MembershipCredentialStatus membershipCredentialStatus(String participantContextId,
                                                                 String credentialDefinitionId) {
        return stub().getMembershipCredentialStatus(GetMembershipCredentialStatusReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .setCredentialDefinitionId(credentialDefinitionId)
                .setFormat(CREDENTIAL_FORMAT)
                .build()).getStatus();
    }

    private IdentityHubProvisioningServiceGrpc.IdentityHubProvisioningServiceBlockingStub stub() {
        return IdentityHubProvisioningServiceGrpc.newBlockingStub(channel)
                .withDeadlineAfter(DsRpcChannelSupport.RPC_DEADLINE.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Override
    public void close() {
        channel.shutdown();
    }
}
