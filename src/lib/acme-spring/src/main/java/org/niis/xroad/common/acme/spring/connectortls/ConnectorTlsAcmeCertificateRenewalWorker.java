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
import org.niis.xroad.common.vault.DsTlsEnrollmentMethod;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.apache.commons.lang3.StringUtils.isBlank;

/**
 * Renews a product's own DS TLS certificate via ACME, following the same rule the Security Server's own member
 * auth/sign renewal worker applies to member certificates: never enroll a first certificate, resolve the issuing
 * CA from the stored certificate itself, and renew only once that CA turns out to be both a designated DS TLS CA
 * and ACME-capable.
 * <p>
 * Entirely parallel to the member auth/sign {@code AcmeCertificateRenewalWorker}: signer-free, in-process key
 * generation, no {@code KeyUsageInfo}, no member id. Runs on its own {@link CertificateRenewalScheduler}
 * instance, wired by {@link ConnectorTlsAcmeCertificateRenewalSchedulingConfig}.
 * <p>
 * Each cycle: read the stored certificate (none stored — skip, nothing to renew); when its recorded enrolment
 * method is manual, never order anything, and when the host context opts in, report the required names the
 * certificate misses (see below); resolve its issuing CA among
 * {@link ConnectorTlsAcmeHostContext#getConnectorTlsCertificationAuthorities()} by matching the certificate against each
 * candidate's chain (no match, or a match with no ACME server — skip); when the host context opts in, the
 * certificate's recorded enrolment method is ACME and it does not cover every required host name, order a new
 * certificate at once for the required names, without ARI {@code replaces}; otherwise, when due (ARI-aware),
 * renew from that CA with a fresh key pair, the certificate's own subject and every required host name
 * (falling back to its first DNS Subject Alternative Name, then to the product's public hostname, when the
 * product defines no required names). A certificate recorded as manual is never replaced, neither for coverage nor
 * when due. When it misses required names, the missing names are recorded as the last error and reported once
 * through {@link ConnectorTlsAcmeHostContext#notifyManualCertificateNotCovering}; the notice repeats only when the
 * recorded error, and so the set of missing names, changes. A required
 * wildcard or IP address name is unsupported: it is left out of every order and never triggers a reissue, and the
 * last error names it, also after a successful order of the other names. A skip never writes
 * bookkeeping, so a last error recorded by a failed administrator-triggered order (see the shared DS TLS
 * certificate service) survives untouched until a real renewal outcome overwrites it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConnectorTlsAcmeCertificateRenewalWorker implements AcmeRenewalWorker {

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

        X509Certificate currentCertificate = connectorTlsCertificateService.getStatus().certificate();
        if (currentCertificate == null) {
            log.debug("No DS TLS certificate is stored, DS TLS ACME renewal skipped");
            finishCycle(scheduler, false);
            return;
        }

        boolean failed = !runCycle(currentCertificate);
        finishCycle(scheduler, failed);
    }

    /**
     * @return {@code true} on success (including a skipped or not-yet-due cycle), {@code false} on a real failure
     */
    private boolean runCycle(X509Certificate currentCertificate) {
        if (connectorTlsCertificateService.getEnrollmentStatus().method() == DsTlsEnrollmentMethod.MANUAL) {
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

        try {
            Set<String> requiredNames = hostContext.getRequiredHostnames();
            CertUtils.HostNameCoverage coverage = CertUtils.checkHostNameCoverage(currentCertificate, requiredNames);
            Set<String> orderableNames = orderableNames(requiredNames);
            orderIfNeeded(issuingCa, currentCertificate, coverage, requiredNames, orderableNames);
            recordUnsupportedNames(currentCertificate, coverage);
            return true;
        } catch (Exception ex) {
            log.error("DS TLS ACME renewal failed", ex);
            notifyAndRecord(currentCertificate, describeError(ex));
            return false;
        }
    }

    private boolean runManualCycle(X509Certificate currentCertificate) {
        if (!hostContext.isCoverageReissueEnabled()) {
            log.debug("The DS TLS certificate is recorded as manual, it is never renewed");
            return true;
        }
        try {
            CertUtils.HostNameCoverage coverage = CertUtils.checkHostNameCoverage(currentCertificate, hostContext.getRequiredHostnames());
            Set<String> missingNames = new LinkedHashSet<>(coverage.uncovered());
            missingNames.removeAll(coverage.unsupported());
            if (!missingNames.isEmpty()
                    && connectorTlsCertificateService.recordManualCertificateNotice(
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

    private void orderIfNeeded(ApprovedConnectorTlsCAInfo issuingCa, X509Certificate currentCertificate,
                               CertUtils.HostNameCoverage coverage, Set<String> requiredNames, Set<String> orderableNames) {
        if (requiresReissue(coverage)) {
            reissue(issuingCa, currentCertificate, orderableNames);
            return;
        }
        if (Instant.now().isBefore(connectorTlsAcmeService.getNextRenewalTime(issuingCa, currentCertificate))) {
            log.debug("DS TLS certificate is not yet due for renewal");
            return;
        }
        if (!requiredNames.isEmpty() && orderableNames.isEmpty()) {
            log.debug("No required host name is supported, DS TLS ACME renewal skipped");
            return;
        }
        renew(issuingCa, currentCertificate, orderableNames);
    }

    private static Set<String> orderableNames(Set<String> requiredNames) {
        Set<String> names = new LinkedHashSet<>();
        for (String name : requiredNames) {
            if (!CertUtils.isUnsupportedHostName(CertUtils.canonicalHostName(name))) {
                names.add(name);
            }
        }
        return names;
    }

    private boolean requiresReissue(CertUtils.HostNameCoverage coverage) {
        return hostContext.isCoverageReissueEnabled()
                && coverage.uncovered().stream().anyMatch(name -> !coverage.unsupported().contains(name))
                && connectorTlsCertificateService.getEnrollmentStatus().method() == DsTlsEnrollmentMethod.ACME;
    }

    private void recordUnsupportedNames(X509Certificate currentCertificate, CertUtils.HostNameCoverage coverage) {
        if (!coverage.unsupported().isEmpty()) {
            notifyAndRecord(currentCertificate, "No DS TLS certificate is ordered for the required host names "
                    + coverage.unsupported() + ": wildcard and IP address names are unsupported");
        }
    }

    private void notifyAndRecord(X509Certificate currentCertificate, String error) {
        if (connectorTlsCertificateService.recordAcmeOutcome(error)) {
            hostContext.notifyEnrollmentFailure(identifierForNotification(currentCertificate), error);
        }
    }

    private void renew(ApprovedConnectorTlsCAInfo caInfo, X509Certificate currentCertificate, Set<String> orderableNames) {
        Set<String> names = orderableNames.isEmpty() ? Set.of(resolveSubjectAltName(currentCertificate)) : orderableNames;
        orderAndStore(caInfo, currentCertificate, currentCertificate.getSubjectX500Principal().getName(), names, true);
    }

    private void reissue(ApprovedConnectorTlsCAInfo caInfo, X509Certificate currentCertificate, Set<String> orderableNames) {
        orderAndStore(caInfo, currentCertificate, "CN=" + orderableNames.iterator().next(), orderableNames, false);
    }

    private void orderAndStore(ApprovedConnectorTlsCAInfo caInfo, X509Certificate currentCertificate, String subject,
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
        Instant nextRenewalTime = connectorTlsAcmeService.getNextRenewalTime(caInfo, chainArray[0]);
        boolean stored = connectorTlsCertificateService.storeRenewedCertificate(currentCertificate, keyPair.getPrivate(), chainArray,
                nextRenewalTime);
        if (!stored) {
            log.info("The DS TLS certificate was replaced while renewing it via ACME from '{}', the renewed certificate is discarded",
                    caInfo.getName());
            return;
        }

        hostContext.notifyEnrollmentSuccess(names.iterator().next(), true);
        log.info("DS TLS certificate successfully renewed via ACME from '{}'", caInfo.getName());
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

    private static String describeError(Exception ex) {
        return ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
    }
}
