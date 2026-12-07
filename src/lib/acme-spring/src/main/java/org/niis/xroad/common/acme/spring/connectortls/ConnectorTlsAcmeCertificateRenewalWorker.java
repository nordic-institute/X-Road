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

import ee.ria.xroad.common.crypto.RsaKeyManager;
import ee.ria.xroad.common.util.CertUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.acme.spring.scheduling.AcmeRenewalWorker;
import org.niis.xroad.common.acme.spring.scheduling.CertificateRenewalScheduler;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;
import org.niis.xroad.restapi.dstls.DsTlsCsrBuilder;
import org.niis.xroad.restapi.service.DsTlsCertificateService;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.SignatureException;
import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.niis.xroad.restapi.service.DsTlsCertificateService.describeError;

/**
 * Renews a product's own DS TLS certificate via ACME. It never orders a first certificate, and it never replaces a
 * certificate that an administrator uploaded (see {@link DsTlsCertificateService#isManualCertificate}). Any other
 * stored certificate is renewed when a designated DS TLS CA with an ACME server issued it and the renewal is due.
 * <p>
 * Runs on its own {@link CertificateRenewalScheduler} instance, wired by
 * {@link ConnectorTlsAcmeCertificateRenewalSchedulingConfig}. A failure of any kind in a cycle, a failed vault
 * read included, makes the scheduler back off.
 * <p>
 * When the host context opts in with {@link ConnectorTlsAcmeHostContext#isCoverageReissueEnabled()}:
 * <ul>
 *     <li>an ordered certificate that misses a required host name is replaced at once, not only when due;</li>
 *     <li>an uploaded certificate that misses a required host name is not replaced. The missing names are recorded
 *     and reported once through {@link ConnectorTlsAcmeHostContext#notifyManualCertificateNotCovering}, and the
 *     notice is cleared when the certificate covers the names again.</li>
 * </ul>
 * Required wildcard and IP address names are unsupported: they are left out of every order and never cause a
 * reissue, and the last error names them.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConnectorTlsAcmeCertificateRenewalWorker implements AcmeRenewalWorker {

    public static final String SCHEDULER_BEAN_NAME = "connectorTlsAcmeCertificateRenewalScheduler";

    private static final int DS_TLS_KEY_LENGTH = 2048;

    private final GlobalConfProvider globalConfProvider;
    private final DsTlsCertificateService connectorTlsCertificateService;
    private final ConnectorTlsAcmeService connectorTlsAcmeService;
    private final ConnectorTlsAcmeHostContext hostContext;

    @Override
    public void execute(CertificateRenewalScheduler scheduler) {
        log.info("DS TLS ACME certificate renewal cycle started");

        if (hostContext.requiresValidGlobalConf() && !globalConfProvider.isValid()) {
            log.debug("Invalid global configuration, pausing DS TLS ACME renewal");
            if (scheduler != null) {
                scheduler.globalConfInvalidated();
            }
            return;
        }

        boolean failed;
        try {
            failed = !runCycle();
        } catch (Exception ex) {
            log.error("DS TLS ACME renewal cycle failed", ex);
            failed = true;
        }
        finishCycle(scheduler, failed);
    }

    /**
     * @return {@code true} on success (including a skipped or not-yet-due cycle), {@code false} on a real failure
     */
    private boolean runCycle() {
        X509Certificate currentCertificate = connectorTlsCertificateService.getStatus().certificate();
        if (currentCertificate == null) {
            log.debug("No DS TLS certificate is stored, DS TLS ACME renewal skipped");
            return true;
        }
        if (connectorTlsCertificateService.isManualCertificate(currentCertificate)) {
            return runManualCycle(currentCertificate);
        }
        ApprovedConnectorTlsCAInfo issuingCa = resolveIssuingCa(currentCertificate, hostContext.getConnectorTlsCertificationAuthorities());
        if (issuingCa == null) {
            log.debug("The DS TLS certificate's issuer is not a designated DS TLS CA, renewal skipped");
            return true;
        }
        if (isBlank(issuingCa.getAcmeServerDirectoryUrl())) {
            log.debug("The DS TLS certificate's issuing CA '{}' has no ACME server, renewal skipped", issuingCa.getName());
            return true;
        }

        Set<String> requiredNames;
        try {
            requiredNames = hostContext.getRequiredHostnames();
        } catch (Exception ex) {
            return runWithoutRequiredNames(issuingCa, currentCertificate, ex);
        }
        try {
            CertUtils.HostNameCoverage coverage = CertUtils.checkHostNameCoverage(currentCertificate, requiredNames);
            boolean stored = orderIfNeeded(issuingCa, currentCertificate, coverage);
            recordUnsupportedNames(currentCertificate, coverage, stored);
            return true;
        } catch (Exception ex) {
            log.error("DS TLS ACME renewal failed", ex);
            notifyAndRecord(currentCertificate, describeError(ex));
            return false;
        }
    }

    private boolean runManualCycle(X509Certificate currentCertificate) {
        if (!hostContext.isCoverageReissueEnabled()) {
            log.debug("The DS TLS certificate was uploaded by an administrator, it is never renewed");
            return true;
        }
        try {
            Set<String> missingNames = CertUtils.checkHostNameCoverage(currentCertificate, hostContext.getRequiredHostnames())
                    .supportedUncovered();
            if (missingNames.isEmpty()) {
                connectorTlsCertificateService.clearManualCertificateNotice();
            } else if (connectorTlsCertificateService.recordManualCertificateNotice(
                    "The manually uploaded DS TLS certificate does not cover the required host names " + missingNames
                            + " and is not replaced automatically")) {
                hostContext.notifyManualCertificateNotCovering(missingNames);
            }
            return true;
        } catch (Exception ex) {
            log.error("Checking the manually uploaded DS TLS certificate failed", ex);
            return false;
        }
    }

    /**
     * The cycle for a certificate whose required host names cannot be determined: a due renewal still runs, with
     * the certificate's own names, and the lookup error is recorded. A coverage reissue needs the names, so it is
     * skipped. The cycle counts as failed either way.
     */
    private boolean runWithoutRequiredNames(ApprovedConnectorTlsCAInfo issuingCa, X509Certificate currentCertificate,
                                            Exception lookupError) {
        log.error("The required host names of the DS TLS certificate cannot be determined", lookupError);
        try {
            if (isDue(issuingCa, currentCertificate)) {
                renew(issuingCa, currentCertificate, Set.of());
            }
        } catch (Exception ex) {
            log.error("DS TLS ACME renewal failed", ex);
            notifyAndRecord(currentCertificate, describeError(ex));
            return false;
        }
        notifyAndRecord(currentCertificate, "The required host names cannot be determined: " + describeError(lookupError));
        return false;
    }

    /**
     * @return whether a certificate was stored
     */
    private boolean orderIfNeeded(ApprovedConnectorTlsCAInfo issuingCa, X509Certificate currentCertificate,
                                  CertUtils.HostNameCoverage coverage) {
        Set<String> orderableNames = coverage.supported();
        if (hostContext.isCoverageReissueEnabled() && !coverage.supportedUncovered().isEmpty()) {
            return reissue(issuingCa, currentCertificate, orderableNames);
        }
        if (!isDue(issuingCa, currentCertificate)) {
            log.debug("DS TLS certificate is not yet due for renewal");
            return false;
        }
        if (orderableNames.isEmpty() && !coverage.unsupported().isEmpty()) {
            log.debug("No required host name is supported, DS TLS ACME renewal skipped");
            return false;
        }
        return renew(issuingCa, currentCertificate, orderableNames);
    }

    private boolean isDue(ApprovedConnectorTlsCAInfo issuingCa, X509Certificate currentCertificate) {
        return !Instant.now().isBefore(connectorTlsAcmeService.getNextRenewalTime(issuingCa, currentCertificate));
    }

    private void recordUnsupportedNames(X509Certificate currentCertificate, CertUtils.HostNameCoverage coverage,
                                        boolean storedThisCycle) {
        if (coverage.unsupported().isEmpty()) {
            return;
        }
        String error = "No DS TLS certificate is ordered for the required host names " + coverage.unsupported()
                + ": wildcard and IP address names are unsupported";
        if (connectorTlsCertificateService.recordAcmeOutcomeIfNoError(error) && !storedThisCycle) {
            hostContext.notifyEnrollmentFailure(identifierForNotification(currentCertificate), error);
        }
    }

    private void notifyAndRecord(X509Certificate currentCertificate, String error) {
        if (connectorTlsCertificateService.recordAcmeOutcome(error)) {
            hostContext.notifyEnrollmentFailure(identifierForNotification(currentCertificate), error);
        }
    }

    private boolean renew(ApprovedConnectorTlsCAInfo caInfo, X509Certificate currentCertificate, Set<String> orderableNames) {
        Set<String> names = orderableNames.isEmpty() ? Set.of(resolveSubjectAltName(currentCertificate)) : orderableNames;
        return orderAndStore(caInfo, currentCertificate, currentCertificate.getSubjectX500Principal().getName(), names, true);
    }

    private boolean reissue(ApprovedConnectorTlsCAInfo caInfo, X509Certificate currentCertificate, Set<String> orderableNames) {
        return orderAndStore(caInfo, currentCertificate, "CN=" + orderableNames.iterator().next(), orderableNames, false);
    }

    private boolean orderAndStore(ApprovedConnectorTlsCAInfo caInfo, X509Certificate currentCertificate, String subject,
                                  Set<String> names, boolean replacesCurrent) {
        KeyPair keyPair = new RsaKeyManager(DS_TLS_KEY_LENGTH).generateKeyPair();
        byte[] certRequest = DsTlsCsrBuilder.buildDer(keyPair.getPrivate(), keyPair.getPublic(), subject, names);

        List<X509Certificate> chain = replacesCurrent
                ? connectorTlsAcmeService.renew(caInfo, names, currentCertificate, certRequest)
                : connectorTlsAcmeService.enroll(caInfo, names, certRequest);
        if (chain == null || chain.isEmpty()) {
            throw new IllegalStateException("The ACME server returned no certificate");
        }

        X509Certificate[] chainArray = chain.toArray(X509Certificate[]::new);
        Set<String> missing = CertUtils.checkHostNameCoverage(chainArray[0], names).uncovered();
        if (!missing.isEmpty()) {
            throw new IllegalStateException("The ACME server returned a certificate that does not cover the ordered host names "
                    + missing);
        }
        Instant nextRenewalTime = connectorTlsAcmeService.getNextRenewalTime(caInfo, chainArray[0]);
        boolean stored = connectorTlsCertificateService.storeRenewedCertificate(currentCertificate, keyPair.getPrivate(), chainArray,
                nextRenewalTime);
        if (!stored) {
            log.info("The DS TLS certificate was replaced while renewing it via ACME from '{}', the renewed certificate is discarded",
                    caInfo.getName());
            return false;
        }

        hostContext.notifyEnrollmentSuccess(names.iterator().next(), true);
        log.info("DS TLS certificate successfully renewed via ACME from '{}'", caInfo.getName());
        return true;
    }

    /**
     * @return the certificate's first DNS Subject Alternative Name entry, or the product's public hostname when
     *     the certificate carries none
     * @throws IllegalStateException if the certificate has no SAN and no public hostname is configured to fall
     *     back to
     */
    private String resolveSubjectAltName(X509Certificate certificate) {
        String san = firstDnsSan(certificate);
        if (san != null) {
            return san;
        }
        String hostname = hostContext.getPublicHostname();
        if (hostname == null) {
            throw new IllegalStateException(
                    "The DS TLS certificate has no Subject Alternative Name and no public hostname is configured to fall back to");
        }
        return hostname;
    }

    /**
     * A best-effort identifier for a failure notification, never throwing: the certificate's own SAN when it has
     * one, otherwise the raw, possibly-unparseable configured hostname source.
     */
    private String identifierForNotification(X509Certificate certificate) {
        String san = firstDnsSan(certificate);
        return san != null ? san : hostContext.getConfiguredHostnameSource();
    }

    private static String firstDnsSan(X509Certificate certificate) {
        try {
            return CertUtils.getDnsSubjectAlternativeNames(certificate).stream().findFirst().orElse(null);
        } catch (CertificateParsingException e) {
            throw XrdRuntimeException.systemException(e);
        }
    }

    /**
     * Resolves {@code certificate}'s issuing CA among {@code designatedCas} — the same approach the Security
     * Server's own member auth/sign renewal worker uses to find a certificate's approved CA, applied here to the
     * designated DS TLS CAs' chains instead.
     */
    private static ApprovedConnectorTlsCAInfo resolveIssuingCa(X509Certificate certificate,
                                                               List<ApprovedConnectorTlsCAInfo> designatedCas) {
        return designatedCas.stream()
                .filter(ca -> isIssuedByCa(certificate, ca))
                .findFirst()
                .orElse(null);
    }

    private static boolean isIssuedByCa(X509Certificate certificate, ApprovedConnectorTlsCAInfo ca) {
        return Stream.concat(Stream.ofNullable(ca.getTopCaCert()), ca.getIntermediateCaCerts().stream())
                .anyMatch(candidateIssuer -> isIssuedBy(certificate, candidateIssuer));
    }

    /**
     * Whether {@code certificate} was issued by {@code candidateIssuer}, verified by signature wherever possible.
     * A definitive signature mismatch rules the candidate out; any other verification failure (an unusable
     * key/algorithm combination, for instance) falls back to a plain issuer/subject distinguished name
     * comparison rather than ruling the candidate out on a technicality.
     */
    private static boolean isIssuedBy(X509Certificate certificate, X509Certificate candidateIssuer) {
        try {
            certificate.verify(candidateIssuer.getPublicKey());
            return true;
        } catch (SignatureException e) {
            return false;
        } catch (GeneralSecurityException e) {
            return certificate.getIssuerX500Principal().equals(candidateIssuer.getSubjectX500Principal());
        }
    }

    private void finishCycle(CertificateRenewalScheduler scheduler, boolean failed) {
        if (scheduler != null) {
            if (failed) {
                scheduler.failure();
            } else {
                scheduler.success();
            }
        }
    }
}
