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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.cs.admin.api.domain.CanSignCause;
import org.niis.xroad.cs.admin.api.domain.CanSignResult;
import org.niis.xroad.cs.admin.api.service.DataspaceIssuerDidService;
import org.niis.xroad.edc.issuer.provisioning.proto.CredentialMapping;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.DSP_PARTICIPANT_DID_DRIFT;
import static org.niis.xroad.common.core.exception.ErrorCode.DSP_PROVISIONING_FAILED;

@ExtendWith(MockitoExtension.class)
class DataspaceIssuerProvisioningServiceImplTest {

    private static final String HOST = "issuer.example.test";
    private static final int DID_PORT = 7183;
    private static final int ISSUANCE_PORT = 7185;
    private static final int STATUSLIST_PORT = 7187;
    private static final String SCHEMA_URL = "https://example.com/schema/XRoadMembershipCredential.json";
    private static final String EXPECTED_DID = "did:web:" + HOST + "%3A" + DID_PORT + ":issuer";

    @Mock
    private IssuerProvisioningRpcClient rpcClient;
    @Mock
    private DataspaceIssuerProperties properties;
    @Mock
    private DataspaceIssuerDidService dataspaceIssuerDidService;
    @Mock
    private ConnectorCertificateCheck connectorCertificateCheck;

    private DataspaceIssuerProvisioningServiceImpl service;

    @BeforeEach
    void setUp() {
        when(properties.getHost()).thenReturn(HOST);
        lenient().when(properties.getDidPort()).thenReturn(DID_PORT);
        lenient().when(properties.getIssuancePort()).thenReturn(ISSUANCE_PORT);
        lenient().when(properties.getStatuslistPort()).thenReturn(STATUSLIST_PORT);
        lenient().when(properties.getCredentialJsonSchemaUrl()).thenReturn(SCHEMA_URL);
        lenient().when(connectorCertificateCheck.isReadyFor(HOST)).thenReturn(true);
        lenient().when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.absent(), CanSignResult.canSign(EXPECTED_DID));
        service = new DataspaceIssuerProvisioningServiceImpl(rpcClient, properties, dataspaceIssuerDidService, connectorCertificateCheck);
        service.sleeper = duration -> { };
    }

    @Test
    void provisionIssuerFailsAndCreatesNothingWhenTheCertificateIsNotReady() {
        when(connectorCertificateCheck.isReadyFor(HOST)).thenReturn(false);

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue());

        verify(rpcClient, never()).canSign(any());
        verify(rpcClient, never()).createParticipantContext(any(), any(), any(), any(), any());
        verify(dataspaceIssuerDidService, never()).register(any(), any(), anyInt(), any(), any());
    }

    @Test
    void provisionIssuerFailsAndCreatesNothingWhenTheHostIsNull() {
        when(properties.getHost()).thenReturn(null);

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue());

        verify(rpcClient, never()).canSign(any());
        verify(rpcClient, never()).createParticipantContext(any(), any(), any(), any(), any());
        verify(dataspaceIssuerDidService, never()).register(any(), any(), anyInt(), any(), any());
    }

    @Test
    void provisionIssuerEncodesPortWithPercentEncodingInDid() {
        service.provisionIssuer();

        ArgumentCaptor<String> didCaptor = ArgumentCaptor.forClass(String.class);
        verify(rpcClient).createParticipantContext(anyString(), didCaptor.capture(), anyString(), anyString(), anyString());

        String did = didCaptor.getValue();
        assertThat(did).startsWith("did:web:");
        assertThat(did).contains("%3A" + DID_PORT);
        assertThat(did).doesNotContain(":" + DID_PORT);
        assertThat(did).endsWith(":issuer");
        assertThat(did).isEqualTo("did:web:" + HOST + "%3A" + DID_PORT + ":issuer");
    }

    @Test
    void provisionIssuerPublishesTheIssuanceEndpointOfTheV1IssuerApi() {
        service.provisionIssuer();

        ArgumentCaptor<String> issuerServiceUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(rpcClient).createParticipantContext(anyString(), anyString(), issuerServiceUrlCaptor.capture(), anyString(), anyString());

        assertThat(issuerServiceUrlCaptor.getValue())
                .isEqualTo("https://" + HOST + ":" + ISSUANCE_PORT + "/api/issuance/v1/participants/issuer");
    }

    @Test
    void provisionIssuerBuildsKeyIdFromDid() {
        service.provisionIssuer();

        ArgumentCaptor<String> didCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> keyIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(rpcClient).createParticipantContext(anyString(), didCaptor.capture(), anyString(), keyIdCaptor.capture(), anyString());

        assertThat(keyIdCaptor.getValue()).isEqualTo(didCaptor.getValue() + "#key-1");
    }

    @SuppressWarnings("unchecked")
    @Test
    void provisionIssuerCreatesCredentialDefinitionWithCorrectShape() {
        service.provisionIssuer();

        ArgumentCaptor<String> profileCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Long> validityCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<List<String>> attestationsCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<CredentialMapping>> mappingsCaptor = ArgumentCaptor.forClass(List.class);

        verify(rpcClient).createCredentialDefinition(
                anyString(), anyString(), anyString(),
                profileCaptor.capture(),
                anyString(), anyString(),
                validityCaptor.capture(),
                attestationsCaptor.capture(),
                mappingsCaptor.capture()
        );

        assertThat(profileCaptor.getValue()).isEqualTo("vc11-bssl/jwt");
        assertThat(validityCaptor.getValue()).isEqualTo(2592000L);
        assertThat(attestationsCaptor.getValue()).containsExactly("xroad-membership-attestation-definition");

        List<CredentialMapping> mappings = mappingsCaptor.getValue();
        assertThat(mappings).hasSize(4);
        assertThat(mappings).extracting(CredentialMapping::getInput)
                .containsExactly("membershipType", "xroadInstance", "memberClass", "memberCode");
        assertThat(mappings).extracting(CredentialMapping::getOutput)
                .allMatch(o -> o.startsWith("credentialSubject."));
        assertThat(mappings).extracting(CredentialMapping::getRequired)
                .containsOnly(true);
    }

    @Test
    void provisionIssuerCreatesAttestationDefinitionWithHolderType() {
        service.provisionIssuer();

        verify(rpcClient).createAttestationDefinition(
                anyString(),
                eq("xroad-membership-attestation-definition"),
                eq("holder")
        );
    }

    @Test
    void provisionIssuerBindsTheHostItCheckedEvenWhenTheConfiguredHostChangesDuringTheRun() {
        when(properties.getHost()).thenReturn(HOST, "other.example.test");

        service.provisionIssuer();

        verify(connectorCertificateCheck).isReadyFor(HOST);
        verify(dataspaceIssuerDidService).register(anyString(), eq(HOST), anyInt(), anyString(), anyString());
    }

    @Test
    void provisionIssuerRegistersItsDidAfterProvisioningSucceeds() {
        service.provisionIssuer();

        String expectedDid = "did:web:" + HOST + "%3A" + DID_PORT + ":issuer";
        String expectedIssuanceUrl = "https://" + HOST + ":" + ISSUANCE_PORT + "/api/issuance/v1/participants/issuer";
        verify(dataspaceIssuerDidService).register(eq(expectedDid), eq(HOST), eq(DID_PORT), eq(expectedIssuanceUrl), anyString());

        InOrder order = inOrder(rpcClient, dataspaceIssuerDidService);
        order.verify(rpcClient).createCredentialDefinition(
                anyString(), anyString(), anyString(), anyString(), anyString(), anyString(),
                anyLong(), anyList(), anyList());
        order.verify(dataspaceIssuerDidService).register(anyString(), anyString(), eq(DID_PORT), anyString(), anyString());
    }

    @Test
    void provisionIssuerBuildsStatuslistBaseUrlFromHostAndStatuslistPort() {
        service.provisionIssuer();

        ArgumentCaptor<String> statuslistBaseUrlCaptor = ArgumentCaptor.forClass(String.class);
        verify(dataspaceIssuerDidService).register(anyString(), anyString(), anyInt(), anyString(), statuslistBaseUrlCaptor.capture());

        assertThat(statuslistBaseUrlCaptor.getValue()).isEqualTo("https://" + HOST + ":" + STATUSLIST_PORT + "/statuslist");
    }

    @Test
    void provisionIssuerCreatesParticipantContextOnlyWhenCanSignIsAbsent() {
        service.provisionIssuer();

        verify(rpcClient).createParticipantContext(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void provisionIssuerSkipsCreationWhenIssuerAlreadyCanSignForTheIntendedDid() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.canSign(EXPECTED_DID));

        service.provisionIssuer();

        verify(rpcClient, never()).createParticipantContext(any(), any(), any(), any(), any());
        verify(dataspaceIssuerDidService).register(eq(EXPECTED_DID), eq(HOST), eq(DID_PORT), anyString(), anyString());
    }

    @Test
    void provisionIssuerFailsAndCreatesNothingWhenTheIssuerCannotSignBeforeCreate() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.cannotSign(CanSignCause.NO_ACTIVE_KEY));

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue();
                    assertThat(e.getMessage())
                            .contains("existing participant context")
                            .contains(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID)
                            .contains("cannot sign")
                            .contains(CanSignCause.NO_ACTIVE_KEY.toString())
                            .doesNotContain("before set-up created anything");
                });

        verify(rpcClient, never()).createParticipantContext(any(), any(), any(), any(), any());
        verify(rpcClient, never()).createAttestationDefinition(any(), any(), any());
        verify(dataspaceIssuerDidService, never()).register(any(), any(), anyInt(), any(), any());
    }

    @Test
    void provisionIssuerFailsAndCreatesNothingWhenTheIssuerCanSignForADifferentDidBeforeCreate() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.canSign("did:web:other.example.test%3A7183:issuer"));

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> assertThat(e.isCausedBy(DSP_PARTICIPANT_DID_DRIFT)).isTrue());

        verify(rpcClient, never()).createParticipantContext(any(), any(), any(), any(), any());
        verify(rpcClient, never()).createAttestationDefinition(any(), any(), any());
        verify(dataspaceIssuerDidService, never()).register(any(), any(), anyInt(), any(), any());
    }

    @Test
    void provisionIssuerFailsAndNeverBindsWhenTheFinalCanSignCheckFails() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.absent(), CanSignResult.cannotSign(CanSignCause.DID_NOT_PUBLISHED));

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue());

        verify(rpcClient).createParticipantContext(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(dataspaceIssuerDidService, never()).register(any(), any(), anyInt(), any(), any());
    }

    @Test
    void provisionIssuerFailsAndNeverBindsWhenTheFinalCanSignCheckFindsAnotherDid() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.absent(), CanSignResult.canSign("did:web:other.example.test%3A7183:issuer"));

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue());

        verify(rpcClient).createParticipantContext(anyString(), anyString(), anyString(), anyString(), anyString());
        verify(dataspaceIssuerDidService, never()).register(any(), any(), anyInt(), any(), any());
    }

    @Test
    void provisionIssuerChecksCanSignCreatesThenChecksAgainBeforeBinding() {
        service.provisionIssuer();

        InOrder order = inOrder(rpcClient, dataspaceIssuerDidService);
        order.verify(rpcClient).canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID);
        order.verify(rpcClient).createParticipantContext(anyString(), anyString(), anyString(), anyString(), anyString());
        order.verify(rpcClient).createAttestationDefinition(anyString(), anyString(), anyString());
        order.verify(rpcClient).createCredentialDefinition(
                anyString(), anyString(), anyString(), anyString(), anyString(), anyString(),
                anyLong(), anyList(), anyList());
        order.verify(rpcClient).canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID);
        order.verify(dataspaceIssuerDidService).register(anyString(), anyString(), anyInt(), anyString(), anyString());
    }

    @Test
    void provisionIssuerRetriesATransientCanSignFailureThenSucceeds() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(
                        CanSignResult.cannotSign(CanSignCause.TIMEOUT),
                        CanSignResult.cannotSign(CanSignCause.ISSUER_SERVICE_UNREACHABLE),
                        CanSignResult.absent(),
                        CanSignResult.canSign(EXPECTED_DID));

        service.provisionIssuer();

        verify(rpcClient, times(4)).canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID);
        verify(dataspaceIssuerDidService).register(eq(EXPECTED_DID), eq(HOST), eq(DID_PORT), anyString(), anyString());
    }

    @Test
    void provisionIssuerStopsAfterTheRetryBoundWhenCanSignKeepsFailingTransiently() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.cannotSign(CanSignCause.TIMEOUT));

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue();
                    assertThat(e.getMessage())
                            .contains("did not answer the can-sign check")
                            .contains(CanSignCause.TIMEOUT.toString())
                            .doesNotContain("existing participant context");
                });

        verify(rpcClient, times(DataspaceIssuerProvisioningServiceImpl.CAN_SIGN_MAX_ATTEMPTS))
                .canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID);
        verify(rpcClient, never()).createParticipantContext(any(), any(), any(), any(), any());
        verify(dataspaceIssuerDidService, never()).register(any(), any(), anyInt(), any(), any());
    }

    @Test
    void provisionIssuerDoesNotRetryANonTransientCannotSignCause() {
        when(rpcClient.canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID))
                .thenReturn(CanSignResult.cannotSign(CanSignCause.NO_ACTIVE_KEY));

        assertThatThrownBy(() -> service.provisionIssuer())
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> assertThat(e.isCausedBy(DSP_PROVISIONING_FAILED)).isTrue());

        verify(rpcClient, times(1)).canSign(DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID);
    }

}
