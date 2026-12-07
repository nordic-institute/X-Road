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
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.iam.did.spi.document.Service;
import org.eclipse.edc.iam.did.spi.resolution.DidResolverRegistry;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialFormat;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialSubject;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.VerifiableCredential;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.VerifiableCredentialContainer;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderRequestState;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.CredentialRequestManager;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VcStatus;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VerifiableCredentialResource;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.result.StoreResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.rpc.server.RpcResponseHandler;
import org.niis.xroad.ds.identityhub.memberid.ParticipantMemberIdConfig;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.EnsureMembershipCredentialResp;
import org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus;
import org.niis.xroad.test.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ABSENT;
import static org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR;
import static org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ISSUED;

@ExtendWith(MockitoExtension.class)
class MembershipCredentialBackoffTest {

    private static final String PARTICIPANT_CONTEXT_ID = "ctx-1";
    private static final String DEFINITION_ID = "definition-1";
    private static final String CREDENTIAL_TYPE = "MembershipCredential";
    private static final String JWT_FORMAT = "vc11-sl2021/jwt";
    private static final String MEMBER_INSTANCE = "DEV";
    private static final String MEMBER_CLASS = "COM";
    private static final String MEMBER_CODE = "222";
    private static final String MEMBER_ID = MEMBER_INSTANCE + "/" + MEMBER_CLASS + "/" + MEMBER_CODE;
    private static final String FIRST_ISSUER_DID = "did:web:issuer-1.example.com";
    private static final String SECOND_ISSUER_DID = "did:web:issuer-2.example.com";
    private static final int PROBES_PER_SUBMIT = 2;
    private static final Duration MAX_PAUSE = Duration.ofMinutes(15);

    @Mock
    private IdentityHubParticipantContextService participantContextService;
    @Mock
    private ParticipantMemberIdConfig memberIdConfig;
    @Mock
    private CredentialRequestManager credentialRequestManager;
    @Mock
    private ParticipantCredentialRecordsPurger recordsPurger;
    @Mock
    private CredentialStore credentialStore;
    @Mock
    private DidResolverRegistry didResolverRegistry;
    @Mock
    private Monitor monitor;

    private final FakeHolderCredentialRequestStore requestStore = new FakeHolderCredentialRequestStore();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-07T08:00:00Z"));
    private final List<VerifiableCredentialResource> heldCredentials = new ArrayList<>();
    private final AtomicInteger probes = new AtomicInteger();
    private int submitted;
    private HolderRequestState nextOutcome = HolderRequestState.ERROR;
    private VerifiableCredentialResource deliveredCredential;
    private IdentityHubProvisioningGrpcService service;

    @BeforeEach
    void setUp() {
        deliveredCredential = membershipCredential(MEMBER_CODE);
        lenient().when(memberIdConfig.find(PARTICIPANT_CONTEXT_ID)).thenReturn(Optional.of(MEMBER_ID));
        lenient().when(credentialStore.query(any()))
                .thenAnswer(_ -> StoreResult.success(List.copyOf(heldCredentials)));
        lenient().when(didResolverRegistry.resolve(anyString())).thenAnswer(invocation -> {
            probes.incrementAndGet();
            return Result.success(DidDocument.Builder.newInstance()
                    .id(invocation.getArgument(0))
                    .service(List.of(new Service("issuer-service",
                            CredentialRequestManager.ISSUER_SERVICE_ENDPOINT_TYPE, "https://issuer.example.com")))
                    .build());
        });
        lenient().when(credentialRequestManager.initiateRequest(anyString(), anyString(), anyString(), any()))
                .thenAnswer(invocation -> finishRequest(invocation.getArgument(0), invocation.getArgument(1),
                        invocation.getArgument(2)));
        var credentialStateLookup = new CredentialStateLookup(credentialStore, monitor);
        var backoff = new MembershipCredentialBackoff(requestStore, clock);
        service = new IdentityHubProvisioningGrpcService(participantContextService, memberIdConfig,
                credentialRequestManager, recordsPurger, credentialStateLookup,
                new MembershipCredentialStatusLookup(requestStore, credentialStateLookup, backoff, monitor), backoff,
                didResolverRegistry, new RpcResponseHandler(), monitor);
    }

    @AfterEach
    void tearDown() {
        service.close();
    }

    @Test
    void pauseDoublesFromTwentySecondsToFifteenMinutesAndNothingIsSubmittedOrProbedBeforeItEnds() {
        assertThat(ensureStatus()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
        var pausesInSeconds = List.of(20L, 40L, 80L, 160L, 320L, 640L, 900L, 900L, 900L, 900L);

        for (var pauseSeconds : pausesInSeconds) {
            var pause = Duration.ofSeconds(pauseSeconds);
            var submittedBefore = submitted;

            clock.advance(pause.minusMillis(1));
            assertThat(ensureWhilePausedChangesNothing()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR);

            clock.advance(Duration.ofMillis(1));
            assertThat(ensureStatus()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
            assertThat(submitted).isEqualTo(submittedBefore + 1);
        }
    }

    @Test
    void afterMoreThanTwentyFailedRequestsTheNextOneIsStillSubmittedAndSuccessRecoversTheParticipantContext() {
        for (var failed = 1; failed <= 25; failed++) {
            assertThat(ensureStatus()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
            assertThat(submitted).isEqualTo(failed);
            clock.advance(MAX_PAUSE);
        }
        assertThat(requestRowCount()).isEqualTo(25);
        nextOutcome = HolderRequestState.ISSUED;

        assertThat(ensureStatus()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);

        assertThat(submitted).isEqualTo(26);
        assertThat(requestRowCount()).isEqualTo(26);
        awaitProbesOfSubmittedRequests();
        assertThat(ensureStatus()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);
        assertThat(submitted).isEqualTo(26);
    }

    @Test
    void newestIssuedRequestWithNoCredentialHeldIsBackedOffUntilItsPauseEnds() {
        requestStore.save(request("issued-request", HolderRequestState.ISSUED, clock.millis()));

        clock.advance(Duration.ofSeconds(20).minusMillis(1));
        assertThat(ensureWhilePausedChangesNothing()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);

        clock.advance(Duration.ofMillis(1));
        ensureStatus();
        assertThat(submitted).isEqualTo(1);
    }

    @Test
    void issuedRequestCountsLikeAFailedOneSoThePauseKeepsGrowing() {
        var newest = clock.millis();
        var minute = Duration.ofMinutes(1).toMillis();
        requestStore.save(request("failed-request-1", HolderRequestState.ERROR, newest - 10 * minute));
        requestStore.save(request("failed-request-2", HolderRequestState.ERROR, newest - 5 * minute));
        requestStore.save(request("issued-request", HolderRequestState.ISSUED, newest));

        clock.advance(Duration.ofSeconds(80).minusMillis(1));
        assertThat(ensureWhilePausedChangesNothing()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ABSENT);

        clock.advance(Duration.ofMillis(1));
        ensureStatus();
        assertThat(submitted).isEqualTo(1);
    }

    @Test
    void firstRequestAfterAnOwnerChangeIsImmediateWhenTheNewestFinishedRequestIsOlderThanThePause() {
        heldCredentials.add(membershipCredential("111"));
        requestStore.save(request("previous-owner-request", HolderRequestState.ISSUED,
                clock.millis() - Duration.ofMinutes(1).toMillis()));
        nextOutcome = HolderRequestState.ISSUED;

        assertThat(ensureStatus()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ISSUED);

        assertThat(submitted).isEqualTo(1);
    }

    @Test
    void secondEnsureInsideTheSamePauseCreatesNoRequestAndProbesNoIssuer() {
        assertThat(ensureStatus()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
        assertThat(requestRowCount()).isEqualTo(1);

        clock.advance(Duration.ofSeconds(5));
        assertThat(ensureWhilePausedChangesNothing()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR);
        clock.advance(Duration.ofSeconds(5));
        assertThat(ensureWhilePausedChangesNothing()).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR);

        assertThat(requestRowCount()).isEqualTo(1);
    }

    private ServiceResult<String> finishRequest(String participantContextId, String issuerDid, String holderPid) {
        submitted++;
        requestStore.save(HolderCredentialRequest.Builder.newInstance()
                .id(holderPid)
                .issuerDid(issuerDid)
                .participantContextId(participantContextId)
                .requestedCredential(DEFINITION_ID, CREDENTIAL_TYPE, JWT_FORMAT)
                .state(nextOutcome.code())
                .stateTimestamp(clock.millis())
                .build());
        if (nextOutcome == HolderRequestState.ISSUED) {
            heldCredentials.add(deliveredCredential);
        }
        return ServiceResult.success(holderPid);
    }

    private MembershipCredentialStatus ensureWhilePausedChangesNothing() {
        awaitProbesOfSubmittedRequests();
        var rowsBefore = requestRowCount();
        var submittedBefore = submitted;
        var probesBefore = probes.get();

        var status = ensureStatus();

        assertThat(submitted).isEqualTo(submittedBefore);
        assertThat(requestRowCount()).isEqualTo(rowsBefore);
        assertThat(probes.get()).isEqualTo(probesBefore);
        return status;
    }

    private void awaitProbesOfSubmittedRequests() {
        await().untilAsserted(() -> assertThat(probes.get()).isEqualTo(PROBES_PER_SUBMIT * submitted));
    }

    private int requestRowCount() {
        return requestStore.query(QuerySpec.Builder.newInstance()
                .filter(new Criterion("participantContextId", "=", PARTICIPANT_CONTEXT_ID))
                .limit(Integer.MAX_VALUE)
                .build()).size();
    }

    @SuppressWarnings("unchecked")
    private MembershipCredentialStatus ensureStatus() {
        StreamObserver<EnsureMembershipCredentialResp> observer = mock(StreamObserver.class);
        service.ensureMembershipCredential(EnsureMembershipCredentialReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setMemberId(MEMBER_ID)
                .addIssuerDids(FIRST_ISSUER_DID)
                .addIssuerDids(SECOND_ISSUER_DID)
                .setCredentialDefinitionId(DEFINITION_ID)
                .setCredentialType(CREDENTIAL_TYPE)
                .setFormat(JWT_FORMAT)
                .build(), observer);
        var response = ArgumentCaptor.forClass(EnsureMembershipCredentialResp.class);
        verify(observer).onNext(response.capture());
        return response.getValue().getStatus();
    }

    private static HolderCredentialRequest request(String id, HolderRequestState state, long stateTimestamp) {
        return HolderCredentialRequest.Builder.newInstance()
                .id(id)
                .issuerDid(FIRST_ISSUER_DID)
                .participantContextId(PARTICIPANT_CONTEXT_ID)
                .requestedCredential(DEFINITION_ID, CREDENTIAL_TYPE, JWT_FORMAT)
                .state(state.code())
                .stateTimestamp(stateTimestamp)
                .build();
    }

    private static VerifiableCredentialResource membershipCredential(String memberCode) {
        var subject = CredentialSubject.Builder.newInstance()
                .id("did:web:holder.example.com")
                .claim("membershipType", "MEMBER")
                .claim("xroadInstance", MEMBER_INSTANCE)
                .claim("memberClass", MEMBER_CLASS)
                .claim("memberCode", memberCode)
                .build();
        var verifiableCredential = mock(VerifiableCredential.class);
        lenient().when(verifiableCredential.getCredentialSubject()).thenReturn(List.of(subject));
        var credential = mock(VerifiableCredentialResource.class);
        lenient().when(credential.getTimestamp()).thenReturn(1L);
        lenient().when(credential.getStateAsEnum()).thenReturn(VcStatus.ISSUED);
        lenient().when(credential.getVerifiableCredential())
                .thenReturn(new VerifiableCredentialContainer("raw", CredentialFormat.VC1_0_JWT, verifiableCredential));
        return credential;
    }
}
