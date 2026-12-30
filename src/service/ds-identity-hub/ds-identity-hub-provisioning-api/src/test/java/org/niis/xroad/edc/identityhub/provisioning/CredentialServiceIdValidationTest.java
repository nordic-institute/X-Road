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

import ee.ria.xroad.common.identifier.ClientId;

import io.grpc.stub.StreamObserver;
import org.eclipse.edc.iam.did.spi.resolution.DidResolverRegistry;
import org.eclipse.edc.identityhub.did.ServiceEndpointValidator;
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.ParticipantManifest;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.CredentialRequestManager;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialOfferStore;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.ServiceResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.ds.identity.ParticipantIdentifierScheme;
import org.niis.xroad.ds.identityhub.memberid.ParticipantMemberIdConfig;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextResp;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.edc.identityhub.provisioning.MembershipCredentialTestFixtures.provisioningService;

@ExtendWith(MockitoExtension.class)
class CredentialServiceIdValidationTest {

    private static final String SS_HOST = "ss0.example.org:7183";
    private static final String CREDENTIAL_SERVICE_URL = "https://ss0.example.org:7185/api/credentials/v1/participants/";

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

    private final ServiceEndpointValidator validator = new ServiceEndpointValidator();

    private IdentityHubProvisioningGrpcService service;

    @BeforeEach
    void setUp() {
        lenient().when(memberIdConfig.save(anyString(), anyString())).thenReturn(ServiceResult.success());
        service = provisioningService(participantContextService, memberIdConfig, credentialRequestManager,
                new FakeHolderCredentialRequestStore(), credentialStore,
                Clock.fixed(Instant.parse("2026-12-22T08:00:00Z"), ZoneOffset.UTC),
                new HolderDataLeftovers(holderCredentialRequestStore, credentialOfferStore),
                didResolverRegistry, monitor);
    }

    @AfterEach
    void tearDown() {
        service.close();
    }

    static Stream<Arguments> productionParticipants() {
        return Stream.of(
                Arguments.of(ParticipantIdentifierScheme.SYSTEM_SEGMENT,
                        ParticipantIdentifierScheme.systemDid(SS_HOST).toString()),
                Arguments.of(memberCtxId("DEV"), memberDid("DEV")),
                Arguments.of(memberCtxId("1DEV"), memberDid("1DEV")));
    }

    @ParameterizedTest
    @MethodSource("productionParticipants")
    void validatorAcceptsCredentialServiceOfProductionParticipant(String participantContextId, String participantDid) {
        when(participantContextService.createParticipantContext(any())).thenReturn(ServiceResult.success(null));
        var request = CreateParticipantContextReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .setDid(participantDid)
                .setCredentialServiceUrl(CREDENTIAL_SERVICE_URL + participantContextId)
                .build();

        service.createParticipantContext(request, createObserver);

        var manifest = ArgumentCaptor.forClass(ParticipantManifest.class);
        verify(participantContextService).createParticipantContext(manifest.capture());
        assertThat(manifest.getValue().getServiceEndpoints()).singleElement().satisfies(published -> {
            var result = validator.validate(published);
            assertThat(result.succeeded())
                    .as("service id %s: %s", published.getId(), result.getFailureDetail())
                    .isTrue();
        });
    }

    private static String memberCtxId(String instance) {
        return ParticipantIdentifierScheme.memberCtxId(ClientId.Conf.create(instance, "COM", "222"));
    }

    private static String memberDid(String instance) {
        return ParticipantIdentifierScheme.memberDid(ClientId.Conf.create(instance, "COM", "222"), SS_HOST).toString();
    }
}
