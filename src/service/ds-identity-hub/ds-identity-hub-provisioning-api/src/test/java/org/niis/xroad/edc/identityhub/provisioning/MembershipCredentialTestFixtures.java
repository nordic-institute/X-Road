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

import io.grpc.stub.StreamObserver;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.eclipse.edc.iam.did.spi.resolution.DidResolverRegistry;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialFormat;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialSubject;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.VerifiableCredential;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.VerifiableCredentialContainer;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderRequestState;
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.CredentialRequestManager;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VcStatus;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VerifiableCredentialResource;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.spi.monitor.Monitor;
import org.mockito.ArgumentCaptor;
import org.niis.xroad.common.rpc.server.RpcResponseHandler;
import org.niis.xroad.ds.identityhub.memberid.ParticipantMemberIdConfig;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetMembershipCredentialStatusReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class MembershipCredentialTestFixtures {

    static final String PARTICIPANT_CONTEXT_ID = "ctx-1";
    static final String DEFINITION_ID = "definition-1";
    static final String CREDENTIAL_TYPE = "MembershipCredential";
    static final String JWT_FORMAT = "vc11-sl2021/jwt";
    static final String MEMBER_INSTANCE = "DEV";
    static final String MEMBER_CLASS = "COM";
    static final String MEMBER_CODE = "222";
    static final String MEMBER_ID = MEMBER_INSTANCE + "/" + MEMBER_CLASS + "/" + MEMBER_CODE;

    static EnsureMembershipCredentialReq ensureRequest(String... issuerDids) {
        return EnsureMembershipCredentialReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(MEMBER_ID)
                .addAllIssuerDids(List.of(issuerDids))
                .setCredentialDefinitionId(DEFINITION_ID)
                .setCredentialType(CREDENTIAL_TYPE)
                .setFormat(JWT_FORMAT)
                .build();
    }

    static GetMembershipCredentialStatusReq statusRequest() {
        return statusRequest(MEMBER_ID, JWT_FORMAT);
    }

    static GetMembershipCredentialStatusReq statusRequest(String memberId, String format) {
        return GetMembershipCredentialStatusReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(memberId)
                .setCredentialDefinitionId(DEFINITION_ID)
                .setFormat(format)
                .build();
    }

    @SuppressWarnings("unchecked")
    static MembershipCredentialStatus ensureStatus(IdentityHubProvisioningGrpcService service,
                                                   EnsureMembershipCredentialReq request) {
        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);
        service.ensureMembershipCredential(request, observer);
        var response = ArgumentCaptor.forClass(EnsureMembershipCredentialResp.class);
        verify(observer).onNext(response.capture());
        return response.getValue().getStatus();
    }

    static IdentityHubProvisioningGrpcService provisioningService(
            IdentityHubParticipantContextService participantContextService,
            ParticipantMemberIdConfig memberIdConfig,
            CredentialRequestManager credentialRequestManager,
            HolderCredentialRequestStore requestStore,
            CredentialStore credentialStore,
            Clock clock,
            HolderDataLeftovers holderDataLeftovers,
            DidResolverRegistry didResolverRegistry,
            Monitor monitor) {
        var backoff = new MembershipCredentialBackoff(requestStore, clock);
        return new IdentityHubProvisioningGrpcService(participantContextService, memberIdConfig,
                credentialRequestManager,
                new MembershipCredentialStatusLookup(requestStore, new CredentialStateLookup(credentialStore),
                        backoff, monitor),
                backoff, holderDataLeftovers, didResolverRegistry, new RpcResponseHandler(), monitor);
    }

    static HolderCredentialRequest holderRequestFor(String issuerDid, String id, HolderRequestState state,
                                                    long stateTimestamp) {
        return HolderCredentialRequest.Builder.newInstance()
                .id(id)
                .issuerDid(issuerDid)
                .participantContextId(PARTICIPANT_CONTEXT_ID)
                .requestedCredential(DEFINITION_ID, CREDENTIAL_TYPE, JWT_FORMAT)
                .state(state.code())
                .stateTimestamp(stateTimestamp)
                .build();
    }

    static VerifiableCredentialResource membershipCredential(String memberCode) {
        return memberCredential(1L, VcStatus.ISSUED, false, MEMBER_INSTANCE, MEMBER_CLASS, memberCode);
    }

    static VerifiableCredentialResource memberCredential(long timestamp, VcStatus state, boolean superseded,
                                                         String instance, String memberClass, Object memberCode) {
        return withSubject(credential(timestamp, state, superseded), instance, memberClass, memberCode);
    }

    static VerifiableCredentialResource memberCredential(long timestamp, VcStatus state, Instant issuanceDate,
                                                         Instant expirationDate) {
        return withSubject(credential(timestamp, state, false, issuanceDate, expirationDate),
                MEMBER_INSTANCE, MEMBER_CLASS, MEMBER_CODE);
    }

    static VerifiableCredentialResource credential(long timestamp, VcStatus state, boolean superseded) {
        return credential(timestamp, state, superseded, null, null);
    }

    private static VerifiableCredentialResource credential(long timestamp, VcStatus state, boolean superseded,
                                                           Instant issuanceDate, Instant expirationDate) {
        var verifiableCredential = mock(VerifiableCredential.class);
        lenient().when(verifiableCredential.getIssuanceDate()).thenReturn(issuanceDate);
        lenient().when(verifiableCredential.getExpirationDate()).thenReturn(expirationDate);
        var container = new VerifiableCredentialContainer("raw", CredentialFormat.VC1_0_JWT, verifiableCredential);
        var credential = mock(VerifiableCredentialResource.class);
        lenient().when(credential.getTimestamp()).thenReturn(timestamp);
        lenient().when(credential.getStateAsEnum()).thenReturn(state);
        lenient().when(credential.isSuperseded()).thenReturn(superseded);
        lenient().when(credential.getVerifiableCredential()).thenReturn(container);
        return credential;
    }

    private static VerifiableCredentialResource withSubject(VerifiableCredentialResource credential, String instance,
                                                            String memberClass, Object memberCode) {
        var subject = CredentialSubject.Builder.newInstance()
                .id("did:web:holder.example.com")
                .claim("membershipType", "MEMBER")
                .claim("xroadInstance", instance)
                .claim("memberClass", memberClass)
                .claim("memberCode", memberCode)
                .build();
        var verifiableCredential = credential.getVerifiableCredential().credential();
        lenient().when(verifiableCredential.getCredentialSubject()).thenReturn(List.of(subject));
        return credential;
    }
}
