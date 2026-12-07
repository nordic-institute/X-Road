/*
 * The MIT License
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
package org.niis.xroad.common.acme.spring.connectortls;

import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.Extensions;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.acme.config.AcmeChallengeProperties;
import org.niis.xroad.common.exception.BadRequestException;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;
import org.niis.xroad.restapi.dstls.DsTlsAcmeAvailability;
import org.niis.xroad.restapi.dstls.DsTlsAcmeOrderResult;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.DS_TLS_CA_NOT_FOUND;

@ExtendWith(MockitoExtension.class)
class ConnectorTlsAcmeOrderProviderTest {

    private static final String HOSTNAME = "ss.example.org";

    @Mock
    private ConnectorTlsAcmeHostContext hostContext;
    @Mock
    private ConnectorTlsAcmeService connectorTlsAcmeService;
    @Mock
    private AcmeChallengeProperties acmeChallengeProperties;

    @BeforeEach
    void enableAcmeChallengePort() {
        lenient().when(acmeChallengeProperties.isAcmeChallengePortEnabled()).thenReturn(true);
    }

    private ConnectorTlsAcmeOrderProvider provider() {
        return new ConnectorTlsAcmeOrderProvider(hostContext, connectorTlsAcmeService, acmeChallengeProperties);
    }

    @Test
    void availabilityShouldBeFalseWhenNoAcmeCapableCaIsDesignated() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(nonAcmeCa("No ACME CA")));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);

        DsTlsAcmeAvailability availability = provider().getAvailability();

        assertThat(availability.available()).isFalse();
        assertThat(availability.caNames()).isEmpty();
        assertThat(availability.publicHostname()).isEqualTo(HOSTNAME);
    }

    @Test
    void availabilityShouldBeFalseWhenTheHostnameDoesNotResolve() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn(null);

        DsTlsAcmeAvailability availability = provider().getAvailability();

        assertThat(availability.available()).isFalse();
        assertThat(availability.caNames()).containsExactly("Test CA");
        assertThat(availability.publicHostname()).isNull();
    }

    @Test
    void availabilityShouldBeFalseWhenHostnameResolutionThrows() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenThrow(new IllegalArgumentException("malformed"));

        DsTlsAcmeAvailability availability = provider().getAvailability();

        assertThat(availability.available()).isFalse();
        assertThat(availability.publicHostname()).isNull();
    }

    @Test
    void availabilityShouldBeTrueWithOneAcmeCapableCa() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);

        DsTlsAcmeAvailability availability = provider().getAvailability();

        assertThat(availability.available()).isTrue();
        assertThat(availability.caNames()).containsExactly("Test CA");
    }

    @Test
    void availabilityShouldBeFalseWhenTheAcmeChallengePortIsDisabled() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);
        when(acmeChallengeProperties.isAcmeChallengePortEnabled()).thenReturn(false);

        DsTlsAcmeAvailability availability = provider().getAvailability();

        assertThat(availability.available()).isFalse();
        assertThat(availability.caNames()).containsExactly("Test CA");
        assertThat(availability.publicHostname()).isEqualTo(HOSTNAME);
    }

    @Test
    void availabilityShouldReportTheRequiredHostnamesOfTheHostContext() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(List.of("ss.example.org", "ih.example.org")));

        assertThat(provider().getAvailability().requiredHostnames()).containsExactly("ss.example.org", "ih.example.org");
    }

    @Test
    void availabilityShouldFallBackToTheCanonicalPublicHostnameWhenTheHostContextRequiresNoNames() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn("SS.Example.org.");
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of());

        assertThat(provider().getAvailability().requiredHostnames()).containsExactly("ss.example.org");
    }

    @Test
    void availabilityShouldReportNoRequiredHostnamesWhenTheHostnameDoesNotResolve() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn(null);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of());

        assertThat(provider().getAvailability().requiredHostnames()).isEmpty();
    }

    @Test
    void availabilityShouldReportTheFailureWhenTheHostContextThrows() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);
        when(hostContext.getRequiredHostnames()).thenThrow(new IllegalArgumentException("malformed"));

        DsTlsAcmeAvailability availability = provider().getAvailability();

        assertThat(availability.requiredHostnames()).isEmpty();
        assertThat(availability.requiredHostnamesError()).contains("malformed");
    }

    @Test
    void availabilityShouldListEveryAcmeCapableCaWhenSeveralAreDesignated() {
        when(hostContext.getConnectorTlsCertificationAuthorities())
                .thenReturn(List.of(acmeCa("CA one"), acmeCa("CA two"), nonAcmeCa("Manual only CA")));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);

        DsTlsAcmeAvailability availability = provider().getAvailability();

        assertThat(availability.available()).isTrue();
        assertThat(availability.caNames()).containsExactlyInAnyOrder("CA one", "CA two");
    }

    @Test
    void orderShouldRejectAnUnknownCaName() throws Exception {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Known CA")));
        KeyPair keyPair = generateRsaKeyPair();

        assertThatThrownBy(() -> provider().order("Unknown CA", "CN=ds.example.org", "ds.example.org",
                keyPair.getPrivate(), keyPair.getPublic(), null))
                .isInstanceOf(BadRequestException.class)
                .satisfies(e -> assertThat(((BadRequestException) e).getErrorDeviation().code())
                        .isEqualTo(DS_TLS_CA_NOT_FOUND.code()));
        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
    }

    @Test
    void orderShouldRejectACaWithoutAnAcmeServer() throws Exception {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(nonAcmeCa("Manual only CA")));
        KeyPair keyPair = generateRsaKeyPair();

        assertThatThrownBy(() -> provider().order("Manual only CA", "CN=ds.example.org", "ds.example.org",
                keyPair.getPrivate(), keyPair.getPublic(), null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void orderShouldEnrollWhenNoCertificateExistsYet() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        KeyPair keyPair = generateRsaKeyPair();
        X509Certificate issued = mock(X509Certificate.class);
        Instant nextRenewalTime = Instant.now().plusSeconds(3600);
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(Set.of("ds.example.org")), any())).thenReturn(List.of(issued));
        when(connectorTlsAcmeService.getNextRenewalTime(caInfo, issued)).thenReturn(nextRenewalTime);

        DsTlsAcmeOrderResult result = provider().order("Test CA", "CN=ds.example.org", "ds.example.org",
                keyPair.getPrivate(), keyPair.getPublic(), null);

        assertThat(result.certificateChain()).containsExactly(issued);
        assertThat(result.nextRenewalTime()).isEqualTo(nextRenewalTime);
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
    }

    @Test
    void orderShouldRenewWhenACertificateAlreadyExists() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        KeyPair keyPair = generateRsaKeyPair();
        X509Certificate currentCertificate = mock(X509Certificate.class);
        X509Certificate issued = mock(X509Certificate.class);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of("ds.example.org")), eq(currentCertificate), any()))
                .thenReturn(List.of(issued));
        when(connectorTlsAcmeService.getNextRenewalTime(caInfo, issued)).thenReturn(Instant.now());

        DsTlsAcmeOrderResult result = provider().order("Test CA", "CN=ds.example.org", "ds.example.org",
                keyPair.getPrivate(), keyPair.getPublic(), currentCertificate);

        assertThat(result.certificateChain()).containsExactly(issued);
        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
    }

    @Test
    void orderShouldFailFastWhenTheAcmeServerReturnsNoCertificate() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        KeyPair keyPair = generateRsaKeyPair();
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(Set.of("ds.example.org")), any())).thenReturn(List.of());

        assertThatThrownBy(() -> provider().order("Test CA", "CN=ds.example.org", "ds.example.org",
                keyPair.getPrivate(), keyPair.getPublic(), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void orderShouldPropagateAnInvalidDistinguishedNameAsIs() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        KeyPair keyPair = generateRsaKeyPair();

        assertThatThrownBy(() -> provider().order("Test CA", "not a distinguished name", "ds.example.org",
                keyPair.getPrivate(), keyPair.getPublic(), null))
                .isInstanceOf(IllegalArgumentException.class);
        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
    }

    @Test
    void availabilityShouldNotFallBackToThePublicHostnameWhenTheHostContextReissuesForCoverage() {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of());
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);

        assertThat(provider().getAvailability().requiredHostnames()).isEmpty();
    }

    @Test
    void additionalNamesShouldBeEmptyWhenTheHostContextDoesNotReissueForCoverage() {
        lenient().when(hostContext.getRequiredHostnames()).thenReturn(Set.of("ss.example.org"));

        assertThat(provider().getAdditionalSubjectAltNames()).isEmpty();
    }

    @Test
    void additionalNamesShouldBeTheCanonicalSupportedRequiredNames() {
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(
                new LinkedHashSet<>(List.of("SS.Example.org.", "10.0.0.1", "*.example.org", "ih.example.org")));

        assertThat(provider().getAdditionalSubjectAltNames()).containsExactly("ss.example.org", "ih.example.org");
    }

    @Test
    void orderShouldNameTheTypedNameAndTheRequiredNamesInOneEnrollment() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(List.of("ss.example.org", "ih.example.org")));
        KeyPair keyPair = generateRsaKeyPair();
        X509Certificate issued = mock(X509Certificate.class);
        ArgumentCaptor<byte[]> csr = ArgumentCaptor.forClass(byte[].class);
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(Set.of("ih.example.org", "ss.example.org")), csr.capture()))
                .thenReturn(List.of(issued));
        when(connectorTlsAcmeService.getNextRenewalTime(caInfo, issued)).thenReturn(Instant.now());

        provider().order("Test CA", "CN=ih.example.org", "ih.example.org", keyPair.getPrivate(), keyPair.getPublic(), null);

        assertThat(csrDnsNames(csr.getValue())).containsExactlyInAnyOrder("ih.example.org", "ss.example.org");
    }

    @Test
    void orderShouldNameTheTypedNameAndTheRequiredNamesInOneRenewal() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(List.of("ss.example.org", "ih.example.org")));
        KeyPair keyPair = generateRsaKeyPair();
        X509Certificate currentCertificate = mock(X509Certificate.class);
        X509Certificate issued = mock(X509Certificate.class);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of("ih.example.org", "ss.example.org")), eq(currentCertificate), any()))
                .thenReturn(List.of(issued));
        when(connectorTlsAcmeService.getNextRenewalTime(caInfo, issued)).thenReturn(Instant.now());

        provider().order("Test CA", "CN=ih.example.org", "ih.example.org", keyPair.getPrivate(), keyPair.getPublic(),
                currentCertificate);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
    }

    @Test
    void orderShouldNotNameATypedNameTwiceWhenItIsAlsoRequired() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(List.of("ss.example.org", "ih.example.org")));
        KeyPair keyPair = generateRsaKeyPair();
        X509Certificate issued = mock(X509Certificate.class);
        ArgumentCaptor<byte[]> csr = ArgumentCaptor.forClass(byte[].class);
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(Set.of("ss.example.org", "ih.example.org")), csr.capture()))
                .thenReturn(List.of(issued));
        when(connectorTlsAcmeService.getNextRenewalTime(caInfo, issued)).thenReturn(Instant.now());

        provider().order("Test CA", "CN=ss.example.org", "ss.example.org", keyPair.getPrivate(), keyPair.getPublic(), null);

        assertThat(csrDnsNames(csr.getValue())).containsExactlyInAnyOrder("ss.example.org", "ih.example.org");
    }

    @Test
    void orderShouldNeverNameAnUnsupportedRequiredName() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames())
                .thenReturn(new LinkedHashSet<>(List.of("ss.example.org", "10.0.0.1", "*.example.org")));
        KeyPair keyPair = generateRsaKeyPair();
        X509Certificate issued = mock(X509Certificate.class);
        ArgumentCaptor<byte[]> csr = ArgumentCaptor.forClass(byte[].class);
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(Set.of("ih.example.org", "ss.example.org")), csr.capture()))
                .thenReturn(List.of(issued));
        when(connectorTlsAcmeService.getNextRenewalTime(caInfo, issued)).thenReturn(Instant.now());

        provider().order("Test CA", "CN=ih.example.org", "ih.example.org", keyPair.getPrivate(), keyPair.getPublic(), null);

        assertThat(csrDnsNames(csr.getValue())).containsExactlyInAnyOrder("ih.example.org", "ss.example.org");
    }

    @Test
    void orderShouldNameOnlyTheTypedWildcardWhenTheHostContextDoesNotReissueForCoverage() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = acmeCa("Test CA");
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        lenient().when(hostContext.getRequiredHostnames()).thenReturn(Set.of("ss.example.org"));
        KeyPair keyPair = generateRsaKeyPair();
        X509Certificate issued = mock(X509Certificate.class);
        ArgumentCaptor<byte[]> csr = ArgumentCaptor.forClass(byte[].class);
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(Set.of("*.example.org")), csr.capture())).thenReturn(List.of(issued));
        when(connectorTlsAcmeService.getNextRenewalTime(caInfo, issued)).thenReturn(Instant.now());

        provider().order("Test CA", "CN=example.org", "*.example.org", keyPair.getPrivate(), keyPair.getPublic(), null);

        assertThat(csrDnsNames(csr.getValue())).containsExactly("*.example.org");
    }

    @Test
    void orderShouldFailWithoutOrderingWhenTheRequiredNamesCannotBeDetermined() throws Exception {
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(acmeCa("Test CA")));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenThrow(new IllegalArgumentException("malformed"));
        KeyPair keyPair = generateRsaKeyPair();

        assertThatThrownBy(() -> provider().order("Test CA", "CN=ih.example.org", "ih.example.org",
                keyPair.getPrivate(), keyPair.getPublic(), null))
                .isInstanceOf(IllegalArgumentException.class);
        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
    }

    private static ApprovedConnectorTlsCAInfo acmeCa(String name) {
        return new ApprovedConnectorTlsCAInfo(name, null, List.of(), "http://testca:8887", null, null);
    }

    private static ApprovedConnectorTlsCAInfo nonAcmeCa(String name) {
        return new ApprovedConnectorTlsCAInfo(name, null, List.of(), null, null, null);
    }

    private static List<String> csrDnsNames(byte[] derCsr) throws Exception {
        PKCS10CertificationRequest csr = new PKCS10CertificationRequest(derCsr);
        var attributes = csr.getAttributes(PKCSObjectIdentifiers.pkcs_9_at_extensionRequest);
        assertThat(attributes).hasSize(1);
        Extensions extensions = Extensions.getInstance(attributes[0].getAttrValues().toArray()[0]);
        return Arrays.stream(GeneralNames.fromExtensions(extensions, Extension.subjectAlternativeName).getNames())
                .map(name -> name.getName().toString())
                .toList();
    }

    private static KeyPair generateRsaKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }
}
