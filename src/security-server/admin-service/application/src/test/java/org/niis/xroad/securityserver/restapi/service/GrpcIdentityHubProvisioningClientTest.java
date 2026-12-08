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
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import org.niis.xroad.securityserver.restapi.config.IdentityHubProvisioningRpcClient;
import org.niis.xroad.securityserver.restapi.service.IdentityHubProvisioningClient.CreateParticipantContextRequest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.securityserver.restapi.service.CredentialTestConstants.CREDENTIAL_DEFINITION_ID;
import static org.niis.xroad.securityserver.restapi.service.CredentialTestConstants.CREDENTIAL_FORMAT;

@ExtendWith(MockitoExtension.class)
class GrpcIdentityHubProvisioningClientTest {

    private static final String CTX_ID = "test-ctx";
    private static final Did DID = Did.parse("did:web:example");
    private static final String MEMBER_ID = "TEST/GOV/1234";
    private static final String CRED_SERVICE_URL = "https://cred.example/v1";
    private static final String KEY_ID = DID + "#key-1";
    private static final String KEY_ALIAS = CTX_ID + "-key";

    @Mock
    private IdentityHubProvisioningRpcClient rpcClient;

    @InjectMocks
    private GrpcIdentityHubProvisioningClient client;

    @Test
    void createParticipantContextDelegatesToRpcClient() {
        var request = createRequest();

        client.createParticipantContext(request);

        verify(rpcClient).createIdentityHubParticipantContext(request);
    }

    private static CreateParticipantContextRequest createRequest() {
        return CreateParticipantContextRequest.builder()
                .participantContextId(CTX_ID)
                .did(DID)
                .memberId(MEMBER_ID)
                .credentialServiceUrl(CRED_SERVICE_URL)
                .keyId(KEY_ID)
                .privateKeyAlias(KEY_ALIAS)
                .build();
    }

    @Test
    void deleteParticipantContextDelegatesToRpcClient() {
        client.deleteParticipantContext(CTX_ID);

        verify(rpcClient).deleteIdentityHubParticipantContext(CTX_ID);
    }

    @Test
    void getMembershipCredentialStatusDelegatesToRpcClientAndReturnsStatus() {
        when(rpcClient.getMembershipCredentialStatus(CTX_ID, MEMBER_ID, CREDENTIAL_DEFINITION_ID, CREDENTIAL_FORMAT))
                .thenReturn(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED);

        var result = client.getMembershipCredentialStatus(CTX_ID, MEMBER_ID, CREDENTIAL_DEFINITION_ID,
                CREDENTIAL_FORMAT);

        assertThat(result).isEqualTo(MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_EXPIRED);
        verify(rpcClient).getMembershipCredentialStatus(CTX_ID, MEMBER_ID, CREDENTIAL_DEFINITION_ID,
                CREDENTIAL_FORMAT);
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
