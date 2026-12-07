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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.edc.identityhub.provisioning.proto.CredentialState;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import org.niis.xroad.securityserver.restapi.config.IdentityHubProvisioningRpcClient;
import org.niis.xroad.securityserver.restapi.service.IdentityHubProvisioningClient.CreateParticipantContextRequest;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrpcIdentityHubProvisioningClientTest {

    private static final String CTX_ID = "test-ctx";
    private static final Did DID = Did.parse("did:web:example");
    private static final String MEMBER_ID = "TEST/GOV/1234";
    private static final String CRED_SERVICE_URL = "https://cred.example/v1";
    private static final String KEY_ID = DID + "#key-1";
    private static final String KEY_ALIAS = CTX_ID + "-key";
    private static final Set<String> ISSUER_DIDS = Set.of("did:web:issuer.example");
    private static final String HOLDER_PID = "holder-pid-0";
    private static final String CRED_DEF_ID = "xroad-membership-credential-definition";
    private static final String CRED_TYPE = "XRoadMembershipCredential";
    private static final String FORMAT = "VC1_0_JWT";

    @Mock
    private IdentityHubProvisioningRpcClient rpcClient;

    @InjectMocks
    private GrpcIdentityHubProvisioningClient client;

    @Test
    void createParticipantContextDelegatesToRpcClient() {
        var request = createRequest(false);
        when(rpcClient.createIdentityHubParticipantContext(request)).thenReturn(true);

        var result = client.createParticipantContext(request);

        assertThat(result).isTrue();
        verify(rpcClient).createIdentityHubParticipantContext(request);
    }

    @Test
    void createParticipantContextForwardsReanchorFlagAndReturnedAnchor() {
        var request = createRequest(true);
        when(rpcClient.createIdentityHubParticipantContext(request)).thenReturn(false);

        var result = client.createParticipantContext(request);

        assertThat(result).isFalse();
        verify(rpcClient).createIdentityHubParticipantContext(request);
    }

    private static CreateParticipantContextRequest createRequest(boolean reanchorMemberIdOnConflict) {
        return CreateParticipantContextRequest.builder()
                .participantContextId(CTX_ID)
                .did(DID)
                .memberId(MEMBER_ID)
                .credentialServiceUrl(CRED_SERVICE_URL)
                .keyId(KEY_ID)
                .privateKeyAlias(KEY_ALIAS)
                .reanchorMemberIdOnConflict(reanchorMemberIdOnConflict)
                .build();
    }

    @Test
    void deleteParticipantContextDelegatesToRpcClient() {
        client.deleteParticipantContext(CTX_ID);

        verify(rpcClient).deleteIdentityHubParticipantContext(CTX_ID);
    }

    @Test
    void requestMembershipCredentialDelegatesToRpcClientAndReturnsRequestId() {
        when(rpcClient.requestMembershipCredential(CTX_ID, ISSUER_DIDS, HOLDER_PID, CRED_DEF_ID, CRED_TYPE, FORMAT))
                .thenReturn("req-id-1");

        var result = client.requestMembershipCredential(CTX_ID, ISSUER_DIDS, HOLDER_PID, CRED_DEF_ID, CRED_TYPE, FORMAT);

        assertThat(result).isEqualTo("req-id-1");
        verify(rpcClient).requestMembershipCredential(CTX_ID, ISSUER_DIDS, HOLDER_PID, CRED_DEF_ID, CRED_TYPE, FORMAT);
    }

    @Test
    void getCredentialRequestStateDelegatesToRpcClientAndReturnsStatus() {
        when(rpcClient.getCredentialRequestState(HOLDER_PID)).thenReturn("REQUESTED");

        var result = client.getCredentialRequestState(HOLDER_PID);

        assertThat(result).isEqualTo("REQUESTED");
        verify(rpcClient).getCredentialRequestState(HOLDER_PID);
    }

    @Test
    void getCredentialStateDelegatesToRpcClientAndReturnsState() {
        when(rpcClient.getCredentialState(HOLDER_PID)).thenReturn(CredentialState.EXPIRED);

        var result = client.getCredentialState(HOLDER_PID);

        assertThat(result).isEqualTo(CredentialState.EXPIRED);
        verify(rpcClient).getCredentialState(HOLDER_PID);
    }

    @Test
    void getMembershipCredentialStatusDelegatesToRpcClientAndReturnsStatus() {
        when(rpcClient.getMembershipCredentialStatus(CTX_ID, MEMBER_ID, CRED_DEF_ID, FORMAT))
                .thenReturn(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED);

        var result = client.getMembershipCredentialStatus(CTX_ID, MEMBER_ID, CRED_DEF_ID, FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED);
        verify(rpcClient).getMembershipCredentialStatus(CTX_ID, MEMBER_ID, CRED_DEF_ID, FORMAT);
    }

    @Test
    void getCredentialRequestStateReturnsNullWhenRpcClientReturnsNull() {
        when(rpcClient.getCredentialRequestState(HOLDER_PID)).thenReturn(null);

        var result = client.getCredentialRequestState(HOLDER_PID);

        assertThat(result).isNull();
    }

    @Test
    void contextDidDelegatesToRpcClientAndReturnsDid() {
        when(rpcClient.getParticipantContextDid(CTX_ID)).thenReturn(Optional.of("did:web:example"));

        var result = client.contextDid(CTX_ID);

        assertThat(result).contains(DID);
        verify(rpcClient).getParticipantContextDid(CTX_ID);
    }

    @Test
    void contextDidReturnsEmptyWhenRpcClientReturnsEmpty() {
        when(rpcClient.getParticipantContextDid(CTX_ID)).thenReturn(Optional.empty());

        assertThat(client.contextDid(CTX_ID)).isEmpty();
    }
}
