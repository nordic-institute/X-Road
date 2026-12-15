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

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.GeneralName;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.acme.spring.scheduling.CertificateRenewalScheduler;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;
import org.niis.xroad.restapi.dstls.DsTlsCertificateStatus;
import org.niis.xroad.restapi.service.DsTlsCertificateService;
import org.slf4j.LoggerFactory;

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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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
    private static final String NEW_HOST = "new.example.org";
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
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final Logger workerLogger = (Logger) LoggerFactory.getLogger(ConnectorTlsAcmeCertificateRenewalWorker.class);

    @BeforeEach
    void setUp() {
        lenient().when(globalConfProvider.isValid()).thenReturn(true);
        lenient().when(hostContext.requiresValidGlobalConf()).thenReturn(true);
        lenient().when(connectorTlsCertificateService.recordAcmeOutcome(any())).thenReturn(true);
        lenient().when(connectorTlsCertificateService.storeRenewedCertificate(any(), any(), any(), any())).thenReturn(true);
        worker = new ConnectorTlsAcmeCertificateRenewalWorker(globalConfProvider, connectorTlsCertificateService,
                connectorTlsAcmeService, hostContext);
        appender.start();
        workerLogger.addAppender(appender);
    }

    @AfterEach
    void releaseLog() {
        workerLogger.detachAppender(appender);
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
    void executeShouldRenewFromTheIssuingCaCopyingSubjectAndFirstSan() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);

        String subjectDn = "CN=" + HOSTNAME + ",OU=Dataspace,O=Example Org,C=US";
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, subjectDn,
                generateRsaKeyPair(), HOSTNAME, "extra.example.org");

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));

        X509Certificate newCert = selfSignedCertificate(generateRsaKeyPair(), "CN=" + HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        Instant nextRenewal = Instant.now().plus(60, ChronoUnit.DAYS);
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(nextRenewal);

        worker.execute(scheduler);

        ArgumentCaptor<byte[]> certRequestCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), certRequestCaptor.capture());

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

        X509Certificate newCert = selfSignedCertificate(generateRsaKeyPair(), "CN=" + HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any());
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

        X509Certificate newCert = selfSignedCertificate(generateRsaKeyPair(), "CN=" + HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(matchingCa), eq(HOSTNAME), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(matchingCa), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(matchingCa), eq(HOSTNAME), eq(currentCertificate), any());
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

        X509Certificate newCert = selfSignedCertificate(generateRsaKeyPair(), "CN=" + HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any())).thenReturn(List.of(newCert));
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
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any()))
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
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any()))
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
        when(hostContext.getConfiguredHostnameSource()).thenReturn("ss.example.org");

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(connectorTlsCertificateService).recordAcmeOutcome(anyString());
        verify(hostContext).notifyEnrollmentFailure(eq("ss.example.org"), anyString());
        verify(scheduler).failure();
    }

    @Test
    void executeShouldNotifyWithoutAnIdentifierWhenNoSanAndNoConfiguredHostnameSource() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair());

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate))).thenReturn(Instant.now().minusSeconds(1));
        when(hostContext.getPublicHostname()).thenThrow(new IllegalArgumentException("bad hostname"));
        when(hostContext.getConfiguredHostnameSource()).thenReturn(null);

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(hostContext).notifyEnrollmentFailure(isNull(), anyString());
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

        X509Certificate newCert = selfSignedCertificate(generateRsaKeyPair(), "CN=" + HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any());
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

        X509Certificate newCert = selfSignedCertificate(generateRsaKeyPair(), "CN=" + HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService).renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any());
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

        X509Certificate newCert = selfSignedCertificate(generateRsaKeyPair(), "CN=" + HOSTNAME);
        when(connectorTlsAcmeService.renew(eq(caInfo), eq(HOSTNAME), eq(currentCertificate), any())).thenReturn(List.of(newCert));
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        when(connectorTlsCertificateService.storeRenewedCertificate(eq(currentCertificate), any(), any(), any())).thenReturn(false);

        worker.execute(scheduler);

        verify(hostContext, never()).notifyEnrollmentSuccess(any(), anyBoolean());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldReissueForTheCurrentHostWhenTheCertificateDoesNotNameItAndIsNotDue() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(hostContext.reissueOnHostChange()).thenReturn(true);
        when(hostContext.getPublicHostname()).thenReturn(NEW_HOST);
        lenient().when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        X509Certificate newCert = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + NEW_HOST, generateRsaKeyPair(), NEW_HOST);
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(NEW_HOST), any())).thenReturn(List.of(newCert));
        Instant nextRenewal = Instant.now().plus(60, ChronoUnit.DAYS);
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(newCert))).thenReturn(nextRenewal);

        worker.execute(scheduler);

        ArgumentCaptor<byte[]> certRequestCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(connectorTlsAcmeService).enroll(eq(caInfo), eq(NEW_HOST), certRequestCaptor.capture());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());

        PKCS10CertificationRequest csr = new PKCS10CertificationRequest(certRequestCaptor.getValue());
        assertThat(new X500Principal(csr.getSubject().getEncoded()).getName()).isEqualTo("CN=" + NEW_HOST);
        assertThat(csrGeneralNames(csr)).containsExactly(GeneralName.dNSName + ":" + NEW_HOST);

        verify(connectorTlsCertificateService).storeRenewedCertificate(eq(currentCertificate), any(), eq(new X509Certificate[]{newCert}),
                eq(nextRenewal));
        verify(hostContext).notifyEnrollmentSuccess(NEW_HOST, true);
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    @Test
    void executeShouldNotReissueWhenASanCoversTheHostInAnotherLetterCase() throws Exception {
        assertNoReissueWhenNotDue("DS.Example.ORG", HOSTNAME);
    }

    @Test
    void executeShouldNotReissueWhenANonFirstSanCoversTheHost() throws Exception {
        assertNoReissueWhenNotDue(HOSTNAME, "other.example.org", HOSTNAME);
    }

    @Test
    void executeShouldIgnoreAHostMismatchWhenTheHostContextDoesNotOptIn() throws Exception {
        assertNoReissueWhenNotDue(false, NEW_HOST, HOSTNAME);
    }

    @Test
    void executeShouldSkipTheHostCheckWithoutErrorWhenTheHostIsUnknown() throws Exception {
        assertNoReissueWhenNotDue(true, null, HOSTNAME);
    }

    @Test
    void executeShouldNotifyTheHostBeingOrderedWhenTheReissueOrderFails() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = givenStoredCertificateNotNamingTheNewHost();
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(NEW_HOST), any())).thenThrow(new IllegalStateException("order failed"));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService).recordAcmeOutcome(any());
        verify(hostContext).notifyEnrollmentFailure(eq(NEW_HOST), any());
        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(scheduler).failure();
        verify(scheduler, never()).success();
    }

    @Test
    void executeShouldStoreNothingWhenTheIssuedCertificateDoesNotNameTheNewHost() throws Exception {
        ApprovedConnectorTlsCAInfo caInfo = givenStoredCertificateNotNamingTheNewHost();
        X509Certificate otherCert = certificateSignedBy(generateRsaKeyPair(), "CN=" + CA_NAME, "CN=other.example.org",
                generateRsaKeyPair(), "other.example.org");
        when(connectorTlsAcmeService.enroll(eq(caInfo), eq(NEW_HOST), any())).thenReturn(List.of(otherCert));

        worker.execute(scheduler);

        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(connectorTlsCertificateService).recordAcmeOutcome(any());
        verify(hostContext).notifyEnrollmentFailure(eq(NEW_HOST), any());
        verify(hostContext, never()).notifyEnrollmentSuccess(any(), anyBoolean());
        verify(scheduler).failure();
        verify(scheduler, never()).success();
    }

    @Test
    void executeShouldWarnAndNotReissueWhenTheIssuerIsNotADesignatedCaAndTheCertificateDoesNotNameTheHost() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA",
                "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(connectorTlsCaInfo(caCert, CA_NAME, CA_URL)));
        lenient().when(hostContext.reissueOnHostChange()).thenReturn(true);
        lenient().when(hostContext.getPublicHostname()).thenReturn(NEW_HOST);

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).success();
        verify(scheduler, never()).failure();
        assertThat(warningsNaming(NEW_HOST)).hasSize(1);
    }

    @Test
    void executeShouldWarnAndNotReissueWhenTheIssuingCaHasNoAcmeServerAndTheCertificateDoesNotNameTheHost() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME,
                "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(connectorTlsCaInfo(caCert, CA_NAME, null)));
        lenient().when(hostContext.reissueOnHostChange()).thenReturn(true);
        lenient().when(hostContext.getPublicHostname()).thenReturn(NEW_HOST);

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).success();
        verify(scheduler, never()).failure();
        assertThat(warningsNaming(NEW_HOST)).hasSize(1);
    }

    @Test
    void executeShouldNotWarnWhenTheCertificateOfANonDesignatedIssuerNamesTheHost() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA",
                "CN=" + NEW_HOST, generateRsaKeyPair(), NEW_HOST);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(connectorTlsCaInfo(caCert, CA_NAME, CA_URL)));
        when(hostContext.reissueOnHostChange()).thenReturn(true);
        when(hostContext.getPublicHostname()).thenReturn(NEW_HOST);

        worker.execute(scheduler);

        assertThat(warnings()).isEmpty();
        verify(scheduler).success();
    }

    @Test
    void executeShouldNotWarnWhenTheHostContextDoesNotOptInAndTheIssuerIsNotADesignatedCa() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        X509Certificate currentCertificate = certificateSignedBy(generateRsaKeyPair(), "CN=Unrelated CA",
                "CN=" + HOSTNAME, generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(connectorTlsCaInfo(caCert, CA_NAME, CA_URL)));
        when(hostContext.reissueOnHostChange()).thenReturn(false);
        lenient().when(hostContext.getPublicHostname()).thenReturn(NEW_HOST);

        worker.execute(scheduler);

        assertThat(warnings()).isEmpty();
        verify(scheduler).success();
    }

    @Test
    void executeShouldNotWarnWhenTheCertificateOfACaWithoutAcmeServerNamesTheHost() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME,
                "CN=" + NEW_HOST, generateRsaKeyPair(), NEW_HOST);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(connectorTlsCaInfo(caCert, CA_NAME, null)));
        when(hostContext.reissueOnHostChange()).thenReturn(true);
        when(hostContext.getPublicHostname()).thenReturn(NEW_HOST);

        worker.execute(scheduler);

        assertThat(warnings()).isEmpty();
        verify(scheduler).success();
    }

    private List<String> warnings() {
        return appender.list.stream()
                .filter(event -> event.getLevel() == Level.WARN)
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
    }

    private List<String> warningsNaming(String host) {
        return warnings().stream().filter(message -> message.contains(host)).toList();
    }

    private void assertNoReissueWhenNotDue(String host, String... certificateSans) throws Exception {
        assertNoReissueWhenNotDue(true, host, certificateSans);
    }

    private ApprovedConnectorTlsCAInfo givenStoredCertificateNotNamingTheNewHost() throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), HOSTNAME);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(hostContext.reissueOnHostChange()).thenReturn(true);
        when(hostContext.getPublicHostname()).thenReturn(NEW_HOST);
        lenient().when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));
        return caInfo;
    }

    private void assertNoReissueWhenNotDue(boolean optedIn, String host, String... certificateSans) throws Exception {
        KeyPair caKeyPair = generateRsaKeyPair();
        X509Certificate caCert = selfSignedCertificate(caKeyPair, "CN=" + CA_NAME);
        ApprovedConnectorTlsCAInfo caInfo = connectorTlsCaInfo(caCert, CA_NAME, CA_URL);
        X509Certificate currentCertificate = certificateSignedBy(caKeyPair, "CN=" + CA_NAME, "CN=" + HOSTNAME,
                generateRsaKeyPair(), certificateSans);

        when(connectorTlsCertificateService.getStatus()).thenReturn(new DsTlsCertificateStatus(true, currentCertificate));
        when(hostContext.getConnectorTlsCertificationAuthorities()).thenReturn(List.of(caInfo));
        when(hostContext.reissueOnHostChange()).thenReturn(optedIn);
        if (optedIn) {
            when(hostContext.getPublicHostname()).thenReturn(host);
        } else {
            lenient().when(hostContext.getPublicHostname()).thenReturn(host);
        }
        when(connectorTlsAcmeService.getNextRenewalTime(eq(caInfo), eq(currentCertificate)))
                .thenReturn(Instant.now().plus(60, ChronoUnit.DAYS));

        worker.execute(scheduler);

        verify(connectorTlsAcmeService, never()).enroll(any(), any(), any());
        verify(connectorTlsAcmeService, never()).renew(any(), any(), any(), any());
        verify(connectorTlsCertificateService, never()).storeRenewedCertificate(any(), any(), any(), any());
        verify(connectorTlsCertificateService, never()).recordAcmeOutcome(any());
        verify(hostContext, never()).notifyEnrollmentFailure(any(), any());
        verify(scheduler).success();
        verify(scheduler, never()).failure();
    }

    private static List<String> csrGeneralNames(PKCS10CertificationRequest csr) {
        GeneralNames names = GeneralNames.fromExtensions(csr.getRequestedExtensions(), Extension.subjectAlternativeName);
        return Arrays.stream(names.getNames()).map(name -> name.getTagNo() + ":" + name.getName()).toList();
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
