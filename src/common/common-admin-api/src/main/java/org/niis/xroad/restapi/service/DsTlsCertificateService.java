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
package org.niis.xroad.restapi.service;

import ee.ria.xroad.common.conf.InternalSSLKey;
import ee.ria.xroad.common.crypto.RsaKeyManager;
import ee.ria.xroad.common.util.CertUtils;
import ee.ria.xroad.common.util.CryptoUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.exception.BadRequestException;
import org.niis.xroad.common.exception.ConflictException;
import org.niis.xroad.common.exception.InternalServerErrorException;
import org.niis.xroad.common.exception.NotFoundException;
import org.niis.xroad.common.vault.DsTlsEnrollmentMethod;
import org.niis.xroad.common.vault.DsTlsEnrollmentStatus;
import org.niis.xroad.common.vault.VaultClient;
import org.niis.xroad.restapi.dstls.DsTlsAcmeAvailability;
import org.niis.xroad.restapi.dstls.DsTlsAcmeOrderResult;
import org.niis.xroad.restapi.dstls.DsTlsCertificateAcmeProvider;
import org.niis.xroad.restapi.dstls.DsTlsCertificateStatus;
import org.niis.xroad.restapi.dstls.DsTlsCertificateStoredEvent;
import org.niis.xroad.restapi.dstls.DsTlsCertificateValidator;
import org.niis.xroad.restapi.dstls.DsTlsCsrBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.RSAPublicKeySpec;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.niis.xroad.common.core.exception.ErrorCode.CSR_FAILED;
import static org.niis.xroad.common.core.exception.ErrorCode.DS_TLS_ACME_ORDER_FAILED;
import static org.niis.xroad.common.core.exception.ErrorCode.DS_TLS_CA_NOT_FOUND;
import static org.niis.xroad.common.core.exception.ErrorCode.DS_TLS_CERTIFICATE_NOT_CONFIGURED;
import static org.niis.xroad.common.core.exception.ErrorCode.DS_TLS_INVALID_SUBJECT_ALT_NAME;
import static org.niis.xroad.common.core.exception.ErrorCode.DS_TLS_KEY_NOT_GENERATED;
import static org.niis.xroad.common.core.exception.ErrorCode.INTERNAL_ERROR;
import static org.niis.xroad.common.core.exception.ErrorCode.INVALID_DISTINGUISHED_NAME;
import static org.niis.xroad.common.core.exception.ErrorCode.MISSING_SECRET;

/**
 * Manages the DataSpace TLS certificate slot at OpenBao {@code tls/ds-https}, shared between Security Server and
 * Central Server admin services. The private key never crosses the admin API: it is generated and kept
 * server-side, an operator downloads a CSR built from it, and only a cert-only certificate chain is ever
 * uploaded or downloaded.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DsTlsCertificateService {

    private static final int RSA_KEY_LENGTH = 2048;
    private static final String CERT_PEM_FILENAME = "./ds-https.pem";
    private static final String CERT_CER_FILENAME = "./ds-https.cer";
    private static final DsTlsAcmeAvailability ACME_NOT_AVAILABLE = new DsTlsAcmeAvailability(false, List.of(), null,
            List.of(), null);
    private static final Pattern WHITESPACE = Pattern.compile("\\s");

    private final VaultClient vaultClient;
    private final DsTlsCertificateValidator dsTlsCertificateValidator;
    private final ObjectProvider<DsTlsCertificateAcmeProvider> dsTlsCertificateAcmeProvider;
    private final ApplicationEventPublisher eventPublisher;

    private final ReentrantLock slotLock = new ReentrantLock();

    public DsTlsCertificateStatus getStatus() {
        return readCredentials()
                .map(credentials -> new DsTlsCertificateStatus(true, leafOrNull(credentials)))
                .orElseGet(() -> new DsTlsCertificateStatus(false, null));
    }

    public void generateKey() {
        KeyPair keyPair = new RsaKeyManager(RSA_KEY_LENGTH).generateKeyPair();
        slotLock.lock();
        try {
            writeCredentials(new InternalSSLKey(keyPair.getPrivate(), new X509Certificate[0]), "Failed to store DataSpace TLS key");
            log.info("Successfully generated DataSpace TLS key");
            writeEnrollmentStatus(new DsTlsEnrollmentStatus(null, null, null));
        } finally {
            slotLock.unlock();
        }
    }

    /**
     * @param subjectAltName the DNS name the operator typed, or {@code null} for a distinguished-name-only CSR;
     *     the CSR also names the additional host names of the ACME provider, when one is wired
     */
    public byte[] generateCsr(String distinguishedName, String subjectAltName) {
        InternalSSLKey credentials = readCredentials()
                .orElseThrow(() -> new NotFoundException(DS_TLS_KEY_NOT_GENERATED.build()));
        if (subjectAltName != null) {
            validateSubjectAltName(subjectAltName);
        }
        Collection<String> subjectAltNames = subjectAltName == null ? List.of()
                : DsTlsCsrBuilder.withRequiredNames(subjectAltName, additionalSubjectAltNames());
        try {
            return DsTlsCsrBuilder.buildPem(credentials.getKey(), publicKeyOf(credentials.getKey()), distinguishedName,
                    subjectAltNames);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e, INVALID_DISTINGUISHED_NAME.build());
        } catch (Exception e) {
            throw new InternalServerErrorException(e, CSR_FAILED.build());
        }
    }

    /**
     * @param requiredHostnames host names the stored certificate must cover
     * @return the canonical names among {@code requiredHostnames} the stored certificate does not cover; empty
     *     when no certificate is stored
     */
    public List<String> getUncoveredHostnames(Collection<String> requiredHostnames) {
        return readCredentials().flatMap(this::leafOptional)
                .map(leaf -> List.copyOf(CertUtils.checkHostNameCoverage(leaf, requiredHostnames).uncovered()))
                .orElse(List.of());
    }

    /**
     * @return whether ACME ordering is currently available, and if so, from which designated certification
     *     authorities, under which public hostname and for which required host names
     */
    public DsTlsAcmeAvailability getAcmeAvailability() {
        DsTlsCertificateAcmeProvider provider = dsTlsCertificateAcmeProvider.getIfAvailable();
        return provider != null ? provider.getAvailability() : ACME_NOT_AVAILABLE;
    }

    /**
     * Orders a DataSpace TLS certificate via ACME from {@code caName} for {@code distinguishedName} and
     * {@code subjectAltName}, reusing the stored DS TLS key, and stores the issued chain through the existing
     * ACME store path. Ordering while a certificate already exists is allowed and replaces it. The issued chain is
     * discarded if the key was replaced while the order was in progress.
     *
     * @return the issued leaf certificate
     */
    public X509Certificate orderCertificate(String caName, String distinguishedName, String subjectAltName) {
        InternalSSLKey credentials = readCredentials()
                .orElseThrow(() -> new NotFoundException(DS_TLS_KEY_NOT_GENERATED.build()));
        validateSubjectAltName(subjectAltName);

        DsTlsCertificateAcmeProvider provider = dsTlsCertificateAcmeProvider.getIfAvailable();
        if (provider == null) {
            throw new BadRequestException(DS_TLS_CA_NOT_FOUND.build(caName));
        }

        PrivateKey privateKey = credentials.getKey();
        PublicKey publicKey = publicKeyOf(privateKey);
        X509Certificate currentCertificate = leafOrNull(credentials);

        DsTlsAcmeOrderResult result;
        try {
            result = provider.order(caName, distinguishedName, subjectAltName, privateKey, publicKey, currentCertificate);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e, INVALID_DISTINGUISHED_NAME.build());
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            String error = describeError(e.getCause() != null ? e.getCause() : e);
            recordAcmeOutcome(error);
            throw new InternalServerErrorException(e, DS_TLS_ACME_ORDER_FAILED.build(error));
        }

        X509Certificate[] chainArray = result.certificateChain().toArray(X509Certificate[]::new);
        storeOrderedCertificate(privateKey, chainArray, result.nextRenewalTime());
        eventPublisher.publishEvent(new DsTlsCertificateStoredEvent());
        return chainArray[0];
    }

    private Set<String> additionalSubjectAltNames() {
        DsTlsCertificateAcmeProvider provider = dsTlsCertificateAcmeProvider.getIfAvailable();
        return provider != null ? provider.getAdditionalSubjectAltNames() : Set.of();
    }

    private void validateSubjectAltName(String subjectAltName) {
        if (isBlank(subjectAltName) || WHITESPACE.matcher(subjectAltName).find()) {
            throw new BadRequestException(DS_TLS_INVALID_SUBJECT_ALT_NAME.build());
        }
    }

    /**
     * @return the message of {@code error}, or its simple class name when it carries none
     */
    public static String describeError(Throwable error) {
        return Objects.requireNonNullElse(error.getMessage(), error.getClass().getSimpleName());
    }

    public X509Certificate uploadCertificate(byte[] certificateChainBytes) {
        X509Certificate stored;
        slotLock.lock();
        try {
            InternalSSLKey credentials = readCredentials()
                    .orElseThrow(() -> new NotFoundException(DS_TLS_KEY_NOT_GENERATED.build()));

            X509Certificate[] chain = dsTlsCertificateValidator.validate(publicKeyOf(credentials.getKey()), certificateChainBytes);
            writeStatusThenCredentials(
                    new DsTlsEnrollmentStatus(DsTlsEnrollmentMethod.MANUAL, null, null, fingerprintOf(chain[0]), null),
                    new InternalSSLKey(credentials.getKey(), chain), "Failed to store DataSpace TLS certificate");
            log.info("Successfully stored DataSpace TLS certificate");
            stored = chain[0];
        } finally {
            slotLock.unlock();
        }
        eventPublisher.publishEvent(new DsTlsCertificateStoredEvent());
        return stored;
    }

    /**
     * Stores a renewed DS TLS key and certificate chain in place of {@code replacedCertificate}, tagging the
     * enrollment method {@link DsTlsEnrollmentMethod#ACME}, recording the next renewal time and clearing any prior
     * error. Nothing is written when the slot no longer holds {@code replacedCertificate}: an administrator has
     * regenerated the key or stored another certificate since the renewal started, and that newer state wins over
     * the renewal result. The chain's public key is validated against {@code privateKey} first as a self-check on
     * the enrollment pipeline, not as a trust check on the issuing CA.
     *
     * @param replacedCertificate the certificate the renewal started from
     * @param privateKey          the newly generated DS TLS private key
     * @param certificateChain    the certificate chain the ACME order returned, leaf certificate first
     * @param nextRenewalTime     when this credential is next due for ACME renewal
     * @return {@code true} if the renewed credential was stored, {@code false} if the slot had changed and the
     *     renewal result was discarded
     */
    public boolean storeRenewedCertificate(X509Certificate replacedCertificate, PrivateKey privateKey,
                                           X509Certificate[] certificateChain, Instant nextRenewalTime) {
        dsTlsCertificateValidator.validate(publicKeyOf(privateKey), certificateChain);
        slotLock.lock();
        try {
            boolean unchanged = readCredentials().flatMap(this::leafOptional)
                    .map(replacedCertificate::equals)
                    .orElse(false);
            if (!unchanged) {
                log.warn("The DataSpace TLS certificate changed while it was being renewed, discarding the renewed certificate");
                return false;
            }
            writeAcmeCredentials(privateKey, certificateChain, nextRenewalTime);
        } finally {
            slotLock.unlock();
        }
        eventPublisher.publishEvent(new DsTlsCertificateStoredEvent());
        return true;
    }

    private void storeOrderedCertificate(PrivateKey orderedKey, X509Certificate[] certificateChain, Instant nextRenewalTime) {
        dsTlsCertificateValidator.validate(publicKeyOf(orderedKey), certificateChain);
        slotLock.lock();
        try {
            boolean unchanged = readCredentials()
                    .map(credentials -> sameKey(credentials.getKey(), orderedKey))
                    .orElse(false);
            if (!unchanged) {
                throw new ConflictException(DS_TLS_ACME_ORDER_FAILED.build(
                        "the DataSpace TLS key was replaced while the order was in progress"));
            }
            writeAcmeCredentials(orderedKey, certificateChain, nextRenewalTime);
        } finally {
            slotLock.unlock();
        }
    }

    private void writeAcmeCredentials(PrivateKey privateKey, X509Certificate[] certificateChain, Instant nextRenewalTime) {
        writeStatusThenCredentials(new DsTlsEnrollmentStatus(DsTlsEnrollmentMethod.ACME, nextRenewalTime, null),
                new InternalSSLKey(privateKey, certificateChain), "Failed to store ACME-enrolled DataSpace TLS certificate");
        log.info("Successfully stored ACME-enrolled DataSpace TLS certificate");
    }

    private static boolean sameKey(PrivateKey stored, PrivateKey expected) {
        if (stored instanceof RSAPrivateKey storedRsa && expected instanceof RSAPrivateKey expectedRsa) {
            return storedRsa.getModulus().equals(expectedRsa.getModulus())
                    && storedRsa.getPrivateExponent().equals(expectedRsa.getPrivateExponent());
        }
        return Arrays.equals(stored.getEncoded(), expected.getEncoded());
    }

    /**
     * Records or clears the last enrollment/renewal error, without touching the served credential or the recorded
     * method/next-renewal-time. A no-op when {@code errorDescription} equals what is already recorded, so a caller
     * can call this every cycle without re-triggering anything downstream for an unchanged, still-failing state.
     *
     * @param errorDescription the enrollment/renewal error to record, or {@code null} to clear it
     * @return {@code true} if the recorded error changed, {@code false} if it was already exactly this value
     */
    public boolean recordAcmeOutcome(String errorDescription) {
        return recordOutcome(errorDescription, DsTlsEnrollmentMethod.ACME, false);
    }

    /**
     * Records {@code errorDescription} like {@link #recordAcmeOutcome}, but only when no error is recorded yet, so
     * an error that is already there (an administrator-triggered order that failed, for instance) is never
     * overwritten.
     *
     * @return {@code true} if the error was written, {@code false} if an error was already recorded
     */
    public boolean recordAcmeOutcomeIfNoError(String errorDescription) {
        return recordOutcome(errorDescription, DsTlsEnrollmentMethod.ACME, true);
    }

    /**
     * Records the notice for a manually uploaded certificate that misses required host names as the last error,
     * and remembers it as sent. A no-op when the same notice was already sent, also when a later error replaced
     * it as the last error, so the notice is not repeated.
     *
     * @return {@code true} if the notice is new and was recorded, {@code false} if it was already sent
     */
    public boolean recordManualCertificateNotice(String notice) {
        slotLock.lock();
        try {
            Optional<DsTlsEnrollmentStatus> existing = readEnrollmentStatus();
            if (existing.map(DsTlsEnrollmentStatus::manualNotice).filter(notice::equals).isPresent()) {
                return false;
            }
            writeEnrollmentStatus(withError(existing, null, notice, notice));
            return true;
        } finally {
            slotLock.unlock();
        }
    }

    /**
     * Forgets the notice sent for a manually uploaded certificate, so a later uncovered set is reported again. The
     * last error is cleared only when it is that notice; any other error stays.
     */
    public void clearManualCertificateNotice() {
        slotLock.lock();
        try {
            Optional<DsTlsEnrollmentStatus> existing = readEnrollmentStatus();
            String notice = existing.map(DsTlsEnrollmentStatus::manualNotice).orElse(null);
            if (notice == null) {
                return;
            }
            DsTlsEnrollmentStatus current = existing.orElseThrow();
            String lastError = notice.equals(current.lastError()) ? null : current.lastError();
            writeEnrollmentStatus(new DsTlsEnrollmentStatus(current.method(), current.nextRenewalTime(), lastError,
                    current.certificateFingerprint(), null));
        } finally {
            slotLock.unlock();
        }
    }

    private boolean recordOutcome(String errorDescription, DsTlsEnrollmentMethod defaultMethod, boolean onlyWhenNoError) {
        slotLock.lock();
        try {
            Optional<DsTlsEnrollmentStatus> existing = readEnrollmentStatus();
            String currentError = existing.map(DsTlsEnrollmentStatus::lastError).orElse(null);
            if (Objects.equals(currentError, errorDescription) || (onlyWhenNoError && !isBlank(currentError))) {
                return false;
            }
            writeEnrollmentStatus(withError(existing, defaultMethod, errorDescription,
                    existing.map(DsTlsEnrollmentStatus::manualNotice).orElse(null)));
            return true;
        } finally {
            slotLock.unlock();
        }
    }

    private static DsTlsEnrollmentStatus withError(Optional<DsTlsEnrollmentStatus> existing, DsTlsEnrollmentMethod defaultMethod,
                                                   String errorDescription, String manualNotice) {
        DsTlsEnrollmentMethod method = existing.map(DsTlsEnrollmentStatus::method).orElse(defaultMethod);
        Instant nextRenewalTime = existing.map(DsTlsEnrollmentStatus::nextRenewalTime).orElse(null);
        String fingerprint = existing.map(DsTlsEnrollmentStatus::certificateFingerprint).orElse(null);
        return new DsTlsEnrollmentStatus(method, nextRenewalTime, errorDescription, fingerprint, manualNotice);
    }

    /**
     * Whether the stored certificate {@code certificate} was uploaded by hand and so is never renewed
     * automatically. True only for a manual record bound to this exact certificate, or for a manual record
     * written before records were bound to a certificate. A missing record, an ACME record and a manual record
     * of another certificate are not manual: the renewal then resolves the issuing CA from the certificate.
     */
    public boolean isManualCertificate(X509Certificate certificate) {
        return readEnrollmentStatus()
                .filter(status -> status.method() == DsTlsEnrollmentMethod.MANUAL)
                .filter(status -> status.certificateFingerprint() == null
                        || status.certificateFingerprint().equalsIgnoreCase(fingerprintOf(certificate)))
                .isPresent();
    }

    /**
     * Reads back the current DS TLS enrollment status.
     * <p>
     * When a certificate is stored, the reported method falls back to {@link DsTlsEnrollmentMethod#MANUAL} if no
     * enrollment status has ever been recorded for it - credentials written before this feature shipped default
     * safely to manual. When no certificate is stored yet, {@link DsTlsEnrollmentStatus#method()} is {@code null}
     * ("none configured"), but a recorded last error is still carried along so a stuck first enrollment attempt
     * stays visible.
     *
     * @return the current enrollment status
     */
    public DsTlsEnrollmentStatus getEnrollmentStatus() {
        boolean certificateAcquired = readCredentials().flatMap(this::leafOptional).isPresent();
        Optional<DsTlsEnrollmentStatus> stored = readEnrollmentStatus();
        String lastError = stored.map(DsTlsEnrollmentStatus::lastError).orElse(null);

        if (!certificateAcquired) {
            return new DsTlsEnrollmentStatus(null, null, lastError);
        }

        DsTlsEnrollmentMethod method = stored.map(DsTlsEnrollmentStatus::method).orElse(DsTlsEnrollmentMethod.MANUAL);
        Instant nextRenewalTime = stored.map(DsTlsEnrollmentStatus::nextRenewalTime).orElse(null);
        return new DsTlsEnrollmentStatus(method, nextRenewalTime, lastError);
    }

    public byte[] downloadCertificateTar() {
        X509Certificate certificate = readCredentials()
                .flatMap(this::leafOptional)
                .orElseThrow(() -> new NotFoundException(DS_TLS_CERTIFICATE_NOT_CONFIGURED.build()));

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (
                GzipCompressorOutputStream gzipCompressorOutputStream = new GzipCompressorOutputStream(byteArrayOutputStream);
                BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(gzipCompressorOutputStream);
                TarArchiveOutputStream tarOutputStream = new TarArchiveOutputStream(bufferedOutputStream)
        ) {
            ByteArrayOutputStream pemStream = new ByteArrayOutputStream();
            CryptoUtils.writeCertificatePem(certificate.getEncoded(), pemStream);
            writeFileToArchive(tarOutputStream, pemStream.toByteArray(), CERT_PEM_FILENAME);
            writeFileToArchive(tarOutputStream, certificate.getEncoded(), CERT_CER_FILENAME);
        } catch (Exception e) {
            log.error("Writing DataSpace TLS certificate to file failed", e);
            throw new InternalServerErrorException(e, INTERNAL_ERROR.build());
        }
        return byteArrayOutputStream.toByteArray();
    }

    private Optional<InternalSSLKey> readCredentials() {
        try {
            InternalSSLKey credentials = vaultClient.getDsHttpsTlsCredentials();
            if (credentials.getKey() == null) {
                return Optional.empty();
            }
            return Optional.of(credentials);
        } catch (XrdRuntimeException e) {
            if (e.isCausedBy(MISSING_SECRET)) {
                log.debug("DataSpace TLS key not yet generated", e);
                return Optional.empty();
            }
            log.error("Failed to read DataSpace TLS credentials from vault", e);
            throw new InternalServerErrorException(e, INTERNAL_ERROR.build());
        } catch (Exception e) {
            log.error("Failed to read DataSpace TLS credentials from vault", e);
            throw new InternalServerErrorException(e, INTERNAL_ERROR.build());
        }
    }

    private Optional<DsTlsEnrollmentStatus> readEnrollmentStatus() {
        try {
            return vaultClient.getDsTlsEnrollmentStatus();
        } catch (Exception e) {
            log.error("Failed to read DataSpace TLS enrollment status from vault", e);
            throw new InternalServerErrorException(e, INTERNAL_ERROR.build());
        }
    }

    private void writeCredentials(InternalSSLKey credentials, String failureDescription) {
        try {
            vaultClient.createDsHttpsTlsCredentials(credentials);
        } catch (Exception e) {
            log.error(failureDescription, e);
            throw new InternalServerErrorException(e, INTERNAL_ERROR.build());
        }
    }

    /**
     * Writes the enrollment record before the credential, so a stored certificate never lacks the record that
     * labels it. A failed record write fails the operation with nothing changed. When the credential write then
     * fails, the previous record is restored on a best-effort basis.
     */
    private void writeStatusThenCredentials(DsTlsEnrollmentStatus status, InternalSSLKey credentials, String failureDescription) {
        DsTlsEnrollmentStatus previous = readEnrollmentStatus().orElse(new DsTlsEnrollmentStatus(null, null, null));
        try {
            vaultClient.createDsTlsEnrollmentStatus(status);
        } catch (Exception e) {
            log.error("Failed to store DataSpace TLS enrollment status in vault, the certificate is not stored", e);
            throw new InternalServerErrorException(e, INTERNAL_ERROR.build());
        }
        try {
            writeCredentials(credentials, failureDescription);
        } catch (RuntimeException e) {
            writeEnrollmentStatus(previous);
            throw e;
        }
    }

    /**
     * Best-effort write of the enrollment bookkeeping record, for writes that follow a credential write or that
     * only record an outcome: a failure is logged but never fails the operation. The served credential is intact,
     * and the recorded error may lag behind until the next successful write.
     */
    private void writeEnrollmentStatus(DsTlsEnrollmentStatus status) {
        try {
            vaultClient.createDsTlsEnrollmentStatus(status);
        } catch (Exception e) {
            log.warn("Failed to store DataSpace TLS enrollment status in vault, the stored credential is unaffected", e);
        }
    }

    private static String fingerprintOf(X509Certificate certificate) {
        return CryptoUtils.calculateCertHexHashOrThrow(certificate);
    }

    private X509Certificate leafOrNull(InternalSSLKey credentials) {
        return leafOptional(credentials).orElse(null);
    }

    private Optional<X509Certificate> leafOptional(InternalSSLKey credentials) {
        X509Certificate[] chain = credentials.getCertChain();
        return chain.length == 0 ? Optional.empty() : Optional.of(chain[0]);
    }

    /**
     * Derives the public key from an RSA private key. The DataSpace TLS key is always generated locally as a
     * plain RSA key pair (see {@link #generateKey()}), so the public key can be reconstructed from the stored
     * private key's CRT parameters without ever storing or transmitting it separately.
     */
    private PublicKey publicKeyOf(PrivateKey privateKey) {
        if (privateKey instanceof RSAPrivateCrtKey rsaPrivateKey) {
            try {
                var spec = new RSAPublicKeySpec(rsaPrivateKey.getModulus(), rsaPrivateKey.getPublicExponent());
                return KeyFactory.getInstance("RSA").generatePublic(spec);
            } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
                throw new InternalServerErrorException(e, INTERNAL_ERROR.build());
            }
        }
        throw new InternalServerErrorException(INTERNAL_ERROR.build());
    }

    private void writeFileToArchive(TarArchiveOutputStream tarOutputStream, byte[] fileBytes, String fileName) throws IOException {
        TarArchiveEntry archiveEntry = new TarArchiveEntry(fileName);
        archiveEntry.setSize(fileBytes.length);
        tarOutputStream.putArchiveEntry(archiveEntry);
        tarOutputStream.write(fileBytes);
        tarOutputStream.closeArchiveEntry();
    }
}
