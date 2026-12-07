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
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.Extensions;
import org.bouncycastle.asn1.x509.GeneralName;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.acme.spring.scheduling.CertificateRenewalScheduler;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;
import org.niis.xroad.restapi.dstls.DsTlsCertificateStatus;
import org.niis.xroad.restapi.service.DsTlsCertificateService;
import org.niis.xroad.test.ConnectorTlsCoverageFixture;

import javax.security.auth.x500.X500Principal;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConnectorTlsAcmeCertificateRenewalWorkerTest {

    private static final String HOSTNAME = "ds.example.org";
    private static final String CA_NAME = "Test CA";
    private static final String CA_URL = "http://testca:8887";

    @Mock
    private GlobalConfProvider globalConfProvider;
    @Mock
    private DsTlsCertificateService connectorTlsCertificateService;
    @Mock
    private ConnectorTlsAcmeService connectorTlsAcmeService;
    @Mock
    private ConnectorTlsAcmeHostContext hostContext;
    @Mock
    private CertificateRenewalScheduler scheduler;

    private ConnectorTlsAcmeCertificateRenewalWorker worker;

    @BeforeEach
    void setUp() {
        lenient().when(globalConfProvider.isValid()).thenReturn(true);
        lenient().when(hostContext.requiresValidGlobalConf()).thenReturn(true);
        lenient().when(connectorTlsCertificateService.recordAcmeOutcome(any())).thenReturn(true);
        lenient().when(connectorTlsCertificateService.recordManualCertificateNotice(any())).thenReturn(true);
        lenient().when(connectorTlsCertificateService.recordAcmeOutcomeIfNoError(any())).thenReturn(true);
        lenient().when(connectorTlsCertificateService.storeRenewedCertificate(any(), any(), any(), any())).thenReturn(true);
        worker = new ConnectorTlsAcmeCertificateRenewalWorker(globalConfProvider, connectorTlsCertificateService,
                connectorTlsAcmeService, hostContext);
    }

    @Test
    void executeShouldPauseNotFailWhenGlobalConfIsInvalid() {
        when(globalConfProvider.isValid()).thenReturn(false);

        worker.execute(scheduler);

        verify(scheduler).globalConfInvalidated();
        verify(scheduler, never()).success();
        verify(scheduler, never()).failure();
        verify(hostContext).requiresValidGlobalConf();
        verifyNoMoreInteractions(hostContext);
        verifyNoInteractions(connectorTlsCertificateService, connectorTlsAcmeService);
    }

    @Test
    void executeShouldProceedWhenGlobalConfIsInvalidButHostContextDoesNotRequireIt() {
        // requiresValidGlobalConf() short-circuits the gate, so isValid() is never even consulted - stubbed
        // leniently only to document that its value genuinely doesn't matter here.
        lenient().when(globalConfProvider.isValid()).thenReturn(false);
        when(hostContext.requiresValidGlobalConf()).thenReturn(false);
        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(false, null));

        worker.execute(scheduler);

        verify(scheduler, never()).globalConfInvalidated();
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldSkipWithoutAnyBookkeepingWhenNoCertificateIsStored() {
        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, null));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(hostContext, never()).getConnectorTlsCertificationAuthorities();
        verify(hostContext, never()).notifyEnrollmentSuccess(any(), anyBoolean());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verifyNoInteractions(connectorTlsAcmeService);
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldSkipWithoutBookkeepingWhenTheIssuerIsNotADesignatedCa() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA",
                "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(connectorTlsCaInfo(caCert, CA_NAME, CA_URL)));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(connectorTlsAcmeService, never()).getNextRenewalTime(any(), any());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldSkipWithoutBookkeepingWhenTheIssuingCaHasNoAcmeServer() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME,
                "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(connectorTlsCaInfo(caCert, CA_NAME, null)));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(connectorTlsAcmeService, never()).getNextRenewalTime(any(), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldSkipPreservingAPriorErrorWhenNotYetDue() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME,
                "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(hostContext, never()).notifyEnrollmentSuccess(any(), anyBoolean());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldRenewFromTheIssuingCaCopyingSubjectAndRenewingForTheRequiredName() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);

        String subjectDn = "CN=" + HOSTNAME + ",OU=Dataspace,O=Example Org,C=US";
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, subjectDn,
                generateRsaKeyPair(), "extra.example.org", HOSTNAME);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of(HOSTNAME));

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        Instant nextRenewal = Instant.now().plus(60, ChronoUnit.DAYS);
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(nextRenewal);

        worker.execute(scheduler);

        ArgumentCaptor<byte[]> certRequestCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), certRequestCaptor.capture());

        PKCS10CertificationRequest csr = new PKCS10CertificationRequest(certRequestCaptor.getValue());
        X500Principal csrSubject = new X500Principal(csr.getSubject().getEncoded());
        assertThat(csrSubject.getName()).isEqualTo(currentCertificate.getSubjectX500Principal().getName());

        verify(connectorTlsCertificateService).storeRenewedCertificate(eq(currentCertificate), any(), eq(new X509Certificate[]{newCert}),
                eq(nextRenewal));
        verify(hostContext).notifyEnrollmentSuccess(HOSTNAME, true);
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldFallBackToThePublicHostnameWhenTheCertificateHasNoSan() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair());

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any());
        verify(hostContext).notifyEnrollmentSuccess(HOSTNAME, true);
        verify(scheduler).success();
    }

    @Test
    void executeShouldRenewFromTheMatchingCaWhenSeveralAcmeCapableCasAreDesignated() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo matchingCa = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);

        X509Certificate otherCaCert = selfSignedCertificate(generateRsaKeyPair(), "CN=Other CA");
        ApprovedConnectorTlsCAInfo otherCa = connectorTlsCaInfo(otherCaCert, "Other CA", "http://otherca:8887");

        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(otherCa, matchingCa));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(matchingCa), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(matchingCa), eq(Set.of(HOSTNAME)), eq(currentCertificate), any()))
                .thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(matchingCa), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(matchingCa), eq(Set.of(HOSTNAME)), eq(currentCertificate), any());
        verify(connectorTlsAcmeService, never()).renew(eq(otherCa), any(), any(), any());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(anyString());
        verify(scheduler).success();
    }

    @Test
    void executeShouldGenerateAFreshKeyPairForEveryRenewal() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);
        worker.execute(scheduler);

        ArgumentCaptor<PrivateKey> keyCaptor = ArgumentCaptor.forClass(PrivateKey.class);
        verify(connectorTlsCertificateService, times(2)).storeRenewedCertificate(any(), keyCaptor.capture(), any(), any());
        assertThat(keyCaptor.getAllValues()).hasSize(2);
        assertThat(keyCaptor.getAllValues().get(0)).isNotEqualTo(keyCaptor.getAllValues().get(1));
    }

    @Test
    void executeShouldRecordAndNotifyOnRenewalFailure() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any()))
                .thenThrow(new IllegalStateException("CA unreachable"));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(connectorTlsCertificateService).recordAcmeOutcome("CA unreachable");
        verify(hostContext).notifyEnrollmentFailure(HOSTNAME, "CA unreachable");
        verify(scheduler).failure();
        verify(scheduler, never()).success();
    }

    @Test
    void executeShouldNotSendASecondFailureNotificationWhenTheErrorIsUnchanged() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any()))
                .thenThrow(new IllegalStateException("CA unreachable"));
        when(connectorTlsCertificateService.recordAcmeOutcome("CA unreachable")).thenReturn(false);

        worker.execute(scheduler);

        verify(connectorTlsCertificateService).recordAcmeOutcome("CA unreachable");
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).failure();
    }

    @Test
    void executeShouldNotifyUsingTheConfiguredHostnameSourceWhenNoSanAndHostnameResolutionFails() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair());

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(hostContext.getPublicHostname()).thenThrow(new IllegalArgumentException("bad hostname"));
        when(hostContext.getConfiguredHostnameSource()).thenReturn("https://");

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(connectorTlsCertificateService).recordAcmeOutcome(anyString());
        verify(hostContext).notifyEnrollmentFailure(eq("https://"), anyString());
        verify(scheduler).failure();
    }

    @Test
    void executeShouldRenewUsingTheFirstDnsSanWhenOtherSanTypesPrecedeIt() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateWithSans(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), new GeneralName[]{
                        new GeneralName(GeneralName.rfc822Name, "admin@example.org"),
                        new GeneralName(GeneralName.iPAddress, "192.0.2.10"),
                        new GeneralName(GeneralName.dNSName, HOSTNAME)});

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any());
        verify(hostContext, never()).getPublicHostname();
        verify(hostContext).notifyEnrollmentSuccess(HOSTNAME, true);
        verify(scheduler).success();
    }

    @Test
    void executeShouldFallBackToThePublicHostnameWhenTheCertificateHasOnlyNonDnsSans() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateWithSans(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), new GeneralName[]{new GeneralName(GeneralName.iPAddress, "192.0.2.10")});

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(hostContext.getPublicHostname()).thenReturn(HOSTNAME);

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any());
        verify(hostContext).notifyEnrollmentSuccess(HOSTNAME, true);
        verify(scheduler).success();
    }

    @Test
    void executeShouldSkipTheSuccessNotificationWhenTheSlotChangedDuringRenewal() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsCertificateService.storeRenewedCertificate(eq(currentCertificate), any(), any(), any())).thenReturn(false);

        worker.execute(scheduler);

        verify(hostContext, never()).notifyEnrollmentSuccess(any(), anyBoolean());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldReissueAnUncoveredAcmeCertificateAtOnceWithoutReplacesAndThenOrderNothing() throws Exception {
        String registeredHost = "new.example.org";
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate uncoveredCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        X509Certificate reissuedCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + registeredHost,
                generateRsaKeyPair(), registeredHost);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, uncoveredCertificate),
                new DsTlsCertificateStatus(true, reissuedCertificate));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of(registeredHost));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        Instant nextRenewal = Instant.now().plus(60, ChronoUnit.DAYS);
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(reissuedCertificate))).thenReturn(nextRenewal);
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(Set.of(registeredHost)), any())).thenReturn(List.of(reissuedCertificate));

        worker.execute(scheduler);

        ArgumentCaptor<byte[]> certRequestCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(connectorTlsAcmeService).enroll(eq(caInfo), eq(Set.of(registeredHost)), certRequestCaptor.capture());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsAcmeService, never()).getNextRenewalTime(eq(caInfo), eq(uncoveredCertificate));
        PKCS10CertificationRequest csr = new PKCS10CertificationRequest(certRequestCaptor.getValue());
        assertThat(csr.getSubject().toString()).isEqualTo("CN=" + registeredHost);
        verify(connectorTlsCertificateService).storeRenewedCertificate(eq(uncoveredCertificate), any(),
                eq(new X509Certificate[]{reissuedCertificate}), eq(nextRenewal));
        verify(hostContext).notifyEnrollmentSuccess(registeredHost, true);
        verify(scheduler).success();

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, times(1)).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsCertificateService, times(1)).storeRenewedCertificate(any(), any(), any(), any());
        verify(scheduler, times(2)).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldReissueAnUncoveredAcmeCertificateForExactlyTheRequiredNames() throws Exception {
        String first = "new.example.org";
        String second = "credentials.example.org";
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate uncoveredCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME, first);
        X509Certificate reissuedCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + first,
                generateRsaKeyPair(), first, second);
        Set<String> requiredNames = new LinkedHashSet<>(List.of(first, second));

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, uncoveredCertificate));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(requiredNames);
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(reissuedCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(requiredNames), any())).thenReturn(List.of(reissuedCertificate));

        worker.execute(scheduler);

        ArgumentCaptor<byte[]> certRequestCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(connectorTlsAcmeService).enroll(eq(caInfo), eq(requiredNames), certRequestCaptor.capture());
        PKCS10CertificationRequest csr = new PKCS10CertificationRequest(certRequestCaptor.getValue());
        assertThat(csr.getSubject().toString()).isEqualTo("CN=" + first);
        assertThat(requestedDnsNames(csr)).containsExactlyInAnyOrder(first, second);
        verify(scheduler).success();
    }

    @Test
    void executeShouldRenewADueCertificateForEveryRequiredName() throws Exception {
        String second = "credentials.example.org";
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME, second);
        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME, second);
        Set<String> requiredNames = new LinkedHashSet<>(List.of(HOSTNAME, second));

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenReturn(requiredNames);
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().minus(1, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(requiredNames), eq(currentCertificate), any()))
                .thenReturn(List.of(newCert));

        worker.execute(scheduler);

        ArgumentCaptor<byte[]> certRequestCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(requiredNames), eq(currentCertificate), certRequestCaptor.capture());
        assertThat(requestedDnsNames(new PKCS10CertificationRequest(certRequestCaptor.getValue())))
                .containsExactlyInAnyOrder(HOSTNAME, second);
        verify(scheduler).success();
    }

    @Test
    void executeShouldSendOneNoticeForAnUncoveredManualCertificateAndANewOneWhenTheMissingNamesChange() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        AtomicReference<String> recordedError = new AtomicReference<>();

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(true);
        when(connectorTlsCertificateService.recordManualCertificateNotice(any())).thenAnswer(invocation ->
                !Objects.equals(recordedError.getAndSet(invocation.getArgument(0)), invocation.getArgument(0)));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of("new.example.org"), Set.of("new.example.org"),
                new LinkedHashSet<>(List.of("new.example.org", "other.example.org")));

        worker.execute(scheduler);

        verify(hostContext).notifyManualCertificateNotCovering(Set.of("new.example.org"));
        assertThat(recordedError.get()).contains("new.example.org");

        worker.execute(scheduler);

        verify(hostContext, times(1)).notifyManualCertificateNotCovering(any());

        worker.execute(scheduler);

        verify(hostContext).notifyManualCertificateNotCovering(new LinkedHashSet<>(List.of("new.example.org", "other.example.org")));
        verify(hostContext, times(2)).notifyManualCertificateNotCovering(any());
        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(scheduler, times(3)).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldSendTheNoticeForAnUncoveredManualCertificateOfAnUndesignatedIssuer() throws Exception {
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA", "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(true);
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of("new.example.org"));

        worker.execute(scheduler);

        verify(hostContext).notifyManualCertificateNotCovering(Set.of("new.example.org"));
        verifyNoInteractions(connectorTlsAcmeService);
        verify(scheduler).success();
    }

    @Test
    void executeShouldSendNoNoticeForAManualCertificateThatCoversTheRequiredNames() throws Exception {
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA", "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(true);
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of(HOSTNAME));

        worker.execute(scheduler);

        verify(hostContext, never()).notifyManualCertificateNotCovering(any());
        verify(connectorTlsCertificateService, never()).recordManualCertificateNotice(any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldSendNoNoticeForAManualCertificateWhenOnlyUnsupportedNamesAreMissing() throws Exception {
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA", "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(true);
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(List.of(HOSTNAME, "192.0.2.10", "*.example.org")));

        worker.execute(scheduler);

        verify(hostContext, never()).notifyManualCertificateNotCovering(any());
        verify(connectorTlsCertificateService, never()).recordManualCertificateNotice(any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldSendNoNoticeForAnUncoveredManualCertificateWhenTheHostContextDoesNotOptIn() throws Exception {
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA", "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(true);
        lenient().when(hostContext.getRequiredHostnames()).thenReturn(Set.of("new.example.org"));

        worker.execute(scheduler);

        verify(hostContext, never()).notifyManualCertificateNotCovering(any());
        verify(connectorTlsCertificateService, never()).recordManualCertificateNotice(any());
        verifyNoInteractions(connectorTlsAcmeService);
        verify(scheduler).success();
    }

    @Test
    void executeShouldNotRenewADueManualCertificateSignedByADesignatedAcmeCa() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(true);
        lenient().when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        lenient().when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().minus(1, ChronoUnit.DAYS));
        lenient().when(hostContext.getRequiredHostnames()).thenReturn(Set.of(HOSTNAME));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(hostContext, never()).notifyManualCertificateNotCovering(any());
        verify(connectorTlsCertificateService, never()).recordManualCertificateNotice(any());
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldClearTheNoticeWhenAManualCertificateCoversTheRequiredNamesAgainAndNoticeAgainWhenUncoveredAgain()
            throws Exception {
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA", "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(true);
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of("new.example.org"), Set.of(HOSTNAME), Set.of("new.example.org"));

        worker.execute(scheduler);

        verify(hostContext, times(1)).notifyManualCertificateNotCovering(Set.of("new.example.org"));
        verify(connectorTlsCertificateService, never()).clearManualCertificateNotice();

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, times(1)).clearManualCertificateNotice();
        verify(hostContext, times(1)).notifyManualCertificateNotCovering(any());

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, times(2)).recordManualCertificateNotice(any());
        verify(hostContext, times(2)).notifyManualCertificateNotCovering(Set.of("new.example.org"));
        verify(scheduler, times(3)).success();
    }

    @Test
    void executeShouldRenewACertificateWithoutAManualRecordWhenDue() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        X509Certificate renewed = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate)).thenReturn(false);
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of(HOSTNAME));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(renewed))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(renewed));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService).storeRenewedCertificate(
                eq(currentCertificate), any(), eq(new X509Certificate[]{renewed}), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldNotStoreAChainThatMissesAnOrderedNameAndShouldFail() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        X509Certificate wrongNames = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=other.example.org",
                generateRsaKeyPair(), "other.example.org");

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of(HOSTNAME));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any()))
                .thenReturn(List.of(wrongNames));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(connectorTlsCertificateService).recordAcmeOutcome(contains(HOSTNAME));
        verify(scheduler).failure();
        verify(scheduler, never()).success();
    }

    @Test
    void executeShouldFailWhenReadingTheStoredCertificateThrows() {
        when(connectorTlsCertificateService.getStatus()).thenThrow(new IllegalStateException("vault unavailable"));

        worker.execute(scheduler);

        verify(scheduler).failure();
        verify(scheduler, never()).success();
        verifyNoInteractions(connectorTlsAcmeService);
    }

    @Test
    void executeShouldFailWhenReadingTheManualRecordThrows() throws Exception {
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA", "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.isManualCertificate(currentCertificate))
                .thenThrow(new IllegalStateException("vault unavailable"));

        worker.execute(scheduler);

        verify(scheduler).failure();
        verify(scheduler, never()).success();
    }

    @Test
    void executeShouldWriteNothingAndSendNoNoticeWhenTheUnsupportedNamesAreAlreadyRecorded() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(connectorTlsCertificateService.recordAcmeOutcomeIfNoError(anyString())).thenReturn(false);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(List.of(HOSTNAME, "*.example.org")));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldSendNoFailureNoticeForUnsupportedNamesRightAfterASuccessfulOrder() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        X509Certificate renewed = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(List.of(HOSTNAME, "*.example.org")));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(renewed))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(renewed));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService).recordAcmeOutcomeIfNoError(contains("*.example.org"));
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldRenewADueCertificateWithItsOwnNamesAndRecordTheErrorWhenTheRequiredNamesCannotBeDetermined() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        X509Certificate renewed = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenThrow(new IllegalStateException("lookup failed"));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(renewed))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any())).thenReturn(List.of(renewed));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService).storeRenewedCertificate(
                eq(currentCertificate), any(), eq(new X509Certificate[]{renewed}), any());
        verify(connectorTlsCertificateService).recordAcmeOutcome(contains("lookup failed"));
        verify(scheduler).failure();
        verify(scheduler, never()).success();
    }

    @Test
    void executeShouldNotReissueButRecordTheErrorWhenTheRequiredNamesCannotBeDeterminedAndNothingIsDue() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenThrow(new IllegalStateException("lookup failed"));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsCertificateService).recordAcmeOutcome(contains("lookup failed"));
        verify(scheduler).failure();
    }

    @Test
    void executeShouldNotReissueAnUncoveredCertificateWhenTheHostContextDoesNotOptIn() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenReturn(Set.of("new.example.org"));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldOrderNothingWhenTheCertificateCoversEveryRequiredNameOfTheSharedFixture() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = fixtureCertificate(caKeyPair);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(ConnectorTlsCoverageFixture.COVERED));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldReissueWhenTheSharedFixtureHasUncoveredButSupportedNames() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = fixtureCertificate(caKeyPair);
        Set<String> requiredNames = new LinkedHashSet<>(ConnectorTlsCoverageFixture.COVERED);
        requiredNames.addAll(ConnectorTlsCoverageFixture.UNCOVERED_SUPPORTED);
        X509Certificate reissuedCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=ss.example.org",
                generateRsaKeyPair(), requiredNames.toArray(String[]::new));

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(requiredNames);
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(reissuedCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(requiredNames), any())).thenReturn(List.of(reissuedCertificate));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).enroll(eq(caInfo), eq(requiredNames), any());
        verify(scheduler).success();
    }

    @Test
    void executeShouldReissueForTheSupportedNamesOnlyAndRecordTheUnsupportedNamesOfTheSharedFixture() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = fixtureCertificate(caKeyPair);
        Set<String> supportedNames = new LinkedHashSet<>(ConnectorTlsCoverageFixture.COVERED);
        supportedNames.addAll(ConnectorTlsCoverageFixture.UNCOVERED_SUPPORTED);
        X509Certificate reissuedCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=ss.example.org",
                generateRsaKeyPair(), supportedNames.toArray(String[]::new));

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(ConnectorTlsCoverageFixture.requiredNames()));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(reissuedCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(supportedNames), any())).thenReturn(List.of(reissuedCertificate));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).enroll(eq(caInfo), eq(supportedNames), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        assertRecordedErrorNames(ConnectorTlsCoverageFixture.UNSUPPORTED);
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldOrderNothingButRecordTheUnsupportedNamesWhenTheSupportedNamesAreCoveredAndNotDue() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = fixtureCertificate(caKeyPair);
        Set<String> requiredNames = new LinkedHashSet<>(ConnectorTlsCoverageFixture.COVERED);
        requiredNames.addAll(ConnectorTlsCoverageFixture.UNSUPPORTED);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.isCoverageReissueEnabled()).thenReturn(true);
        when(hostContext.getRequiredHostnames()).thenReturn(requiredNames);
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        assertRecordedErrorNames(ConnectorTlsCoverageFixture.UNSUPPORTED);
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @ParameterizedTest
    @ValueSource(strings = {"192.0.2.10", "*.example.org", "2001:db8::1"})
    void executeShouldRenewADueCertificateForTheSupportedNamesOnlyAndRecordTheUnsupportedName(String unsupportedName)
            throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        X509Certificate renewedCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);
        Set<String> requiredNames = new LinkedHashSet<>(List.of(HOSTNAME, unsupportedName));

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenReturn(requiredNames);
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().minusSeconds(1));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(renewedCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), any()))
                .thenReturn(List.of(renewedCertificate));

        worker.execute(scheduler);

        ArgumentCaptor<byte[]> certRequestCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(Set.of(HOSTNAME)), eq(currentCertificate), certRequestCaptor.capture());
        assertThat(requestedDnsNames(new PKCS10CertificationRequest(certRequestCaptor.getValue()))).containsExactly(HOSTNAME);
        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        assertRecordedErrorNames(List.of(unsupportedName));
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldOrderNothingButRecordTheErrorWhenNoRequiredNameIsSupported() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(selfSignedCertificate(caKeyPair, "CN=" + CA_NAME), CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getRequiredHostnames()).thenReturn(new LinkedHashSet<>(ConnectorTlsCoverageFixture.UNSUPPORTED));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().minusSeconds(1));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        assertRecordedErrorNames(ConnectorTlsCoverageFixture.UNSUPPORTED);
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    private void assertRecordedErrorNames(List<String> unsupportedNames) {
        ArgumentCaptor<String> errorCaptor = ArgumentCaptor.forClass(String.class);
        verify(connectorTlsCertificateService).recordAcmeOutcomeIfNoError(errorCaptor.capture());
        assertThat(errorCaptor.getValue()).contains(unsupportedNames.toArray(String[]::new));
    }

    private static X509Certificate fixtureCertificate(KeyPair caKeyPair) throws Exception {
        return certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=ss.example.org", generateRsaKeyPair(),
                ConnectorTlsCoverageFixture.CERTIFICATE_DNS_NAMES.toArray(String[]::new));
    }

    private static List<String> requestedDnsNames(PKCS10CertificationRequest csr) {
        var attributes = csr.getAttributes(PKCSObjectIdentifiers.pkcs_9_at_extensionRequest);
        assertThat(attributes).hasSize(1);
        Extensions extensions = Extensions.getInstance(attributes[0].getAttrValues().toArray()[0]);
        return Arrays.stream(GeneralNames.fromExtensions(extensions, Extension.subjectAlternativeName).getNames())
                .filter(name -> name.getTagNo() == GeneralName.dNSName)
                .map(name -> name.getName().toString())
                .toList();
    }

    private static ApprovedConnectorTlsCAInfo connectorTlsCaInfo(X509Certificate caCert, String name, String acmeServerDirectoryUrl) {
        return new ApprovedConnectorTlsCAInfo(name, caCert, List.of(), acmeServerDirectoryUrl, null, null);
    }

    private static KeyPair generateRsaKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private static X509Certificate selfSignedCertificate(KeyPair keyPair, String subjectDn) throws Exception {
        return certificateSignedBy(keyPair, subjectDn, subjectDn, keyPair);
    }

    private static X509Certificate certificateSignedBy(KeyPair issuerKeyPair, String issuerDn, String subjectDn,
                                                        KeyPair subjectKeyPair, String... dnsSans) throws Exception {
        GeneralName[] names = new GeneralName[dnsSans.length];
        for (int i = 0; i < dnsSans.length; i++) {
            names[i] = new GeneralName(GeneralName.dNSName, dnsSans[i]);
        }
        return certificateWithSans(issuerKeyPair, issuerDn, subjectDn, subjectKeyPair, names);
    }

    private static X509Certificate certificateWithSans(KeyPair issuerKeyPair, String issuerDn, String subjectDn,
                                                        KeyPair subjectKeyPair, GeneralName[] sans) throws Exception {
        X500Name issuer = new X500Name(issuerDn);
        X500Name subject = new X500Name(subjectDn);
        var certBuilder = new JcaX509v3CertificateBuilder(
                issuer,
                BigInteger.valueOf(System.nanoTime()),
                Date.from(Instant.now().minus(1, ChronoUnit.DAYS)),
                Date.from(Instant.now().plus(365, ChronoUnit.DAYS)),
                subject,
                subjectKeyPair.getPublic());
        if (sans.length > 0) {
            certBuilder.addExtension(Extension.subjectAlternativeName, false, new GeneralNames(sans));
        }
        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA").build(issuerKeyPair.getPrivate());
        return new JcaX509CertificateConverter().getCertificate(certBuilder.build(signer));
    }
}
