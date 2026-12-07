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
package org.niis.xroad.securityserver.restapi.service;

import com.apicatalog.did.Did;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.niis.xroad.ds.identity.ParticipantIdentifierScheme;
import org.niis.xroad.edc.identityhub.provisioning.proto.CredentialState;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import org.niis.xroad.securityserver.restapi.config.IdentityHubProvisioningRpcClient;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Optional;

/**
 * gRPC-backed {@link IdentityHubProvisioningClient} that delegates to {@link IdentityHubProvisioningRpcClient}.
 */
@Component
@RequiredArgsConstructor
public class GrpcIdentityHubProvisioningClient implements IdentityHubProvisioningClient {

    private final IdentityHubProvisioningRpcClient rpcClient;

    @Override
    public boolean createParticipantContext(CreateParticipantContextRequest request) {
        return rpcClient.createIdentityHubParticipantContext(request);
    }

    @Override
    public void deleteParticipantContext(String participantContextId) {
        rpcClient.deleteIdentityHubParticipantContext(participantContextId);
    }

    @Override
    public String requestMembershipCredential(String participantContextId, Collection<String> issuerDids, String holderPid,
                                              String credentialDefinitionId, String credentialType, String format) {
        return rpcClient.requestMembershipCredential(participantContextId, issuerDids, holderPid,
                credentialDefinitionId, credentialType, format);
    }

    @Override
    @Nullable
    public String getCredentialRequestState(String holderPid) {
        return rpcClient.getCredentialRequestState(holderPid);
    }

    @Override
    public CredentialState getCredentialState(String holderPid) {
        return rpcClient.getCredentialState(holderPid);
    }

    @Override
    public MembershipCredentialStatus getMembershipCredentialStatus(String participantContextId, String memberId,
                                                                    String credentialDefinitionId, String format) {
        return rpcClient.getMembershipCredentialStatus(participantContextId, memberId, credentialDefinitionId, format);
    }

    @Override
    public MembershipCredentialStatus ensureMembershipCredential(String participantContextId, String memberId,
                                                                 Collection<String> issuerDids,
                                                                 String credentialDefinitionId, String credentialType,
                                                                 String format) {
        return rpcClient.ensureMembershipCredential(participantContextId, memberId, issuerDids,
                credentialDefinitionId, credentialType, format);
    }

    @Override
    public Optional<Did> contextDid(String participantContextId) {
        return rpcClient.getParticipantContextDid(participantContextId).map(ParticipantIdentifierScheme::parseDid);
    }
}
