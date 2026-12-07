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
package org.niis.xroad.common.vault;

import ee.ria.xroad.common.conf.InternalSSLKey;
import ee.ria.xroad.common.util.CryptoUtils;

import org.bouncycastle.util.io.pem.PemObject;
import org.bouncycastle.util.io.pem.PemReader;
import org.bouncycastle.util.io.pem.PemWriter;
import org.niis.xroad.common.core.exception.ErrorCode;
import org.niis.xroad.common.core.exception.XrdRuntimeException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.CertificateEncodingException;
import java.security.cert.X509Certificate;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.bouncycastle.openssl.PEMParser.TYPE_CERTIFICATE;
import static org.bouncycastle.openssl.PEMParser.TYPE_PRIVATE_KEY;
import static org.bouncycastle.openssl.PEMParser.TYPE_PUBLIC_KEY;

public interface VaultClient {
    String PAYLOAD_KEY = "payload";
    String PRIVATEKEY_KEY = "privateKey";
    String PUBLICKEY_KEY = "publicKey";
    String EXPIRES_AT_KEY = "expiresAt";
    String CERTIFICATE_KEY = "certificate";
    String PIN_KEY = "pin";
    String METHOD_KEY = "method";
    String NEXT_RENEWAL_TIME_KEY = "nextRenewalTime";
    String LAST_ERROR_KEY = "lastError";
    String CERTIFICATE_FINGERPRINT_KEY = "certificateFingerprint";
    String MANUAL_NOTICE_KEY = "manualNotice";

    String INTERNAL_TLS_CREDENTIALS_PATH = "tls/internal";
    String OPMONITOR_CA_PATH = "tls/opmonitor-ca";
    String ADMIN_SERVICE_TLS_CREDENTIALS_PATH = "tls/admin-service";
    String MANAGEMENT_SERVICE_TLS_CREDENTIALS_PATH = "tls/management-service";
    String CONFIGURATION_PROXY_TLS_CREDENTIALS_PATH = "tls/configuration-proxy";
    String DS_HTTPS_TLS_CREDENTIALS_PATH = "tls/ds-https";
    String DS_HTTPS_ENROLLMENT_STATUS_PATH = "tls/ds-https-enrollment-status";

    String MLOG_ARCHIVAL_PGP_SECRET_KEY_PATH = "message-log/archival/pgp/secret-key";
    String MLOG_ARCHIVAL_PGP_PUBLIC_KEYS_PATH = "message-log/archival/pgp/public-keys";

    String MLOG_DB_ENCRYPTION_SECRET_KEYS_BASE_PATH = "message-log/database-encryption/keys";

    String ACME_ACCOUNT_KEYS_BASE_PATH = "acme/account-keys";

    String AGREEMENT_TOKEN_SIGNING_KEYS_BASE_PATH = "agreement-token/signing-keys";

    String DS_ISSUER_SERVICE_SECRET_MOUNT = "xrd-ds-secret";
    String DS_ISSUER_SERVICE_KEYPAIR_SECRET_FOLDER = "ds";

    InternalSSLKey getInternalTlsCredentials() throws IOException, NoSuchAlgorithmException, InvalidKeySpecException;

    InternalSSLKey getAdminServiceTlsCredentials() throws IOException, NoSuchAlgorithmException, InvalidKeySpecException;

    InternalSSLKey getManagementServicesTlsCredentials() throws IOException, NoSuchAlgorithmException, InvalidKeySpecException;

    void createInternalTlsCredentials(InternalSSLKey internalSSLKey) throws IOException, CertificateEncodingException;

    void createAdminServiceTlsCredentials(InternalSSLKey internalSSLKey) throws IOException, CertificateEncodingException;

    void createManagementServiceTlsCredentials(InternalSSLKey internalSSLKey) throws IOException, CertificateEncodingException;

    InternalSSLKey getConfigurationProxyTlsCredentials() throws IOException, NoSuchAlgorithmException, InvalidKeySpecException;

    void createConfigurationProxyTlsCredentials(InternalSSLKey internalSSLKey) throws IOException, CertificateEncodingException;

    InternalSSLKey getDsHttpsTlsCredentials() throws IOException, NoSuchAlgorithmException, InvalidKeySpecException;

    void createDsHttpsTlsCredentials(InternalSSLKey internalSSLKey) throws IOException, CertificateEncodingException;

    /**
     * Retrieves the DS TLS certificate's enrollment bookkeeping record, stored at a path sibling to the credential
     * material itself so that a bookkeeping write can never corrupt the certificate currently being served.
     *
     * @return the stored enrollment status, or empty if no enrollment attempt has ever been recorded
     */
    Optional<DsTlsEnrollmentStatus> getDsTlsEnrollmentStatus();

    /**
     * Stores the DS TLS certificate's enrollment bookkeeping record, replacing whatever was recorded before.
     *
     * @param status the enrollment status to store
     */
    void createDsTlsEnrollmentStatus(DsTlsEnrollmentStatus status);

    /**
     * Retrieves the CA certificate of an operational monitoring daemon (op-monitor) running on another host.
     *
     * @return the stored CA certificate, or empty if none is stored or the stored record holds no certificate
     */
    Optional<X509Certificate> getOpMonitorCa();

    /**
     * Stores the op-monitor CA certificate, replacing whatever was stored before.
     *
     * @param certificate the CA certificate to store
     */
    void createOpMonitorCa(X509Certificate certificate);

    /**
     * Clears the stored op-monitor CA certificate by writing a record whose {@code certificate} field is blank,
     * never by deleting the secret.
     */
    void clearOpMonitorCa();

    void setMLogArchivalSigningSecretKey(String armoredPrivateKey);

    Optional<String> getMLogArchivalSigningSecretKey();

    void setMLogArchivalEncryptionPublicKeys(String armoredRecipientPublicKeys);

    Optional<String> getMLogArchivalEncryptionPublicKeys();

    /**
     * Stores message log database encryption secret key for a specific key ID.
     *
     * @param keyId The key identifier (e.g., "key1", "key2")
     * @param base64SecretKey Base64-encoded secret key bytes
     */
    void setMLogDBEncryptionSecretKey(String keyId, String base64SecretKey);

    /**
     * Retrieves all message log database encryption secret keys.
     * Returns a map where key is keyId and value is base64-encoded secret key.
     * This supports key rotation by allowing multiple keys to be stored.
     *
     * @return Map of keyId to base64-encoded secret keys
     */
    Map<String, String> getMLogDBEncryptionSecretKeys();

    /**
     * Stores a token PIN in OpenBao.
     *
     * @param tokenId The token identifier
     * @param pin Base64-encoded PIN bytes
     */
    void setTokenPin(String tokenId, char[] pin);

    /**
     * Retrieves a token PIN from OpenBao.
     *
     * @param tokenId The token identifier
     * @return Optional containing Base64-encoded PIN bytes, or empty if not found
     */
    Optional<char[]> getTokenPin(String tokenId);

    /**
     * Deletes a token PIN from OpenBao.
     *
     * @param tokenId The token identifier
     */
    void deleteTokenPin(String tokenId);

    /**
     * Stores an ACME account key pair and its rotation-expiry timestamp for the given alias.
     * Aliases are dynamic, derived from an X-Road member ID, so each alias is stored under its own path.
     *
     * @param alias alias identifying the account key pair, distinct per member and key purpose
     * @param acmeAccountKey the key pair and its rotation-expiry timestamp to store
     */
    void createAcmeAccountKey(String alias, AcmeAccountKey acmeAccountKey);

    /**
     * Retrieves the ACME account key pair and its rotation-expiry timestamp for the given alias.
     *
     * @param alias alias identifying the account key pair, distinct per member and key purpose
     * @return the stored key pair and its rotation-expiry timestamp, or empty if none exists yet for this alias
     */
    Optional<AcmeAccountKey> getAcmeAccountKey(String alias);

    /**
     * Stores an agreement-token signing key pair, serialised as a JWK including its private part, under its
     * key id. Key ids are versioned ("1", "2", ...) rather than reused, so rotation never overwrites a key
     * a still-outstanding token might have been signed with.
     *
     * @param keyId the key's id, as later carried in a minted token's header
     * @param keyPairJwk the key pair as JWK JSON, private part included
     */
    void createAgreementTokenSigningKey(String keyId, String keyPairJwk);

    /**
     * Retrieves every agreement-token signing key currently stored, keyed by key id. Includes keys
     * superseded by rotation, so a verifier can still resolve the key a not-yet-expired token names.
     *
     * @return map of key id to key pair JWK JSON
     */
    Map<String, String> getAgreementTokenSigningKeys();

    /**
     * Deletes one agreement-token signing key. Only a key that has stopped signing, and is kept for the
     * retention period after that so every token it signed has expired, may be deleted; the caller decides which.
     *
     * @param keyId the id of the key to delete
     */
    void deleteAgreementTokenSigningKey(String keyId);

    /**
     * Checks whether a secret exists for the given alias in the Data Space secret store, the KV v2
     * {@value #DS_ISSUER_SERVICE_SECRET_MOUNT} mount's {@value #DS_ISSUER_SERVICE_KEYPAIR_SECRET_FOLDER} folder
     * where the Issuer Service keeps its key-pair secrets. Returns only whether the secret exists, never its
     * content.
     *
     * @param alias the Issuer Service key's private key alias, used verbatim as the secret name
     * @return {@code true} if a secret exists at that alias with a live current version, {@code false} otherwise
     */
    boolean dsIssuerServiceKeypairSecretExists(String alias);

    /**
     * Returns a view of this client whose secret store calls are retried for the given time instead of the
     * configured one. A zero budget makes a single attempt per call.
     *
     * @param budget the total elapsed time a failing call may be retried for
     * @return a client sharing this client's connection and settings, with the given retry budget
     */
    VaultClient withRetryBudget(Duration budget);

    default String toPem(PrivateKey privateKey) throws IOException {
        StringWriter stringWriter = new StringWriter();
        try (PemWriter pemWriter = new PemWriter(stringWriter)) {
            PemObject pemObject = new PemObject(TYPE_PRIVATE_KEY, privateKey.getEncoded());
            pemWriter.writeObject(pemObject);
        }
        return stringWriter.toString();
    }

    default String toPem(PublicKey publicKey) {
        StringWriter stringWriter = new StringWriter();
        try (PemWriter pemWriter = new PemWriter(stringWriter)) {
            PemObject pemObject = new PemObject(TYPE_PUBLIC_KEY, publicKey.getEncoded());
            pemWriter.writeObject(pemObject);
        } catch (IOException e) {
            throw XrdRuntimeException.systemException(e);
        }
        return stringWriter.toString();
    }

    default String toPem(X509Certificate certificate) throws IOException, CertificateEncodingException {
        StringWriter stringWriter = new StringWriter();
        try (PemWriter pemWriter = new PemWriter(stringWriter)) {
            PemObject pemObject = new PemObject(TYPE_CERTIFICATE, certificate.getEncoded());
            pemWriter.writeObject(pemObject);
        }
        return stringWriter.toString();
    }

    default PublicKey toPublicKey(String pem) {
        byte[] derBytes;
        try (PemReader pemReader = new PemReader(new StringReader(pem))) {
            PemObject pemObject = pemReader.readPemObject();
            if (pemObject == null) {
                throw XrdRuntimeException.systemException(ErrorCode.CRYPTO_ERROR)
                        .details("Failed to parse PEM-encoded public key")
                        .build();
            }
            derBytes = pemObject.getContent();
        } catch (IOException e) {
            throw XrdRuntimeException.systemException(e);
        }

        var keySpec = new X509EncodedKeySpec(derBytes);
        try {
            return KeyFactory.getInstance("RSA").generatePublic(keySpec);
        } catch (GeneralSecurityException rsaFailure) {
            try {
                return KeyFactory.getInstance("EC").generatePublic(keySpec);
            } catch (GeneralSecurityException ecFailure) {
                throw XrdRuntimeException.systemException(ErrorCode.CRYPTO_ERROR)
                        .details("Neither RSA nor EC worked for PEM-encoded public key")
                        .build();
            }
        }
    }

    /**
     * Builds the KV path for an alias's ACME account key pair, sanitizing the alias into a single,
     * unambiguous path segment so that no two aliases can collide.
     *
     * @param alias alias identifying the account key pair
     * @return the KV path for the alias
     */
    default String getAcmeAccountKeyPath(String alias) {
        return ACME_ACCOUNT_KEYS_BASE_PATH + "/" + encodeAliasAsPathSegment(alias);
    }

    private String encodeAliasAsPathSegment(String alias) {
        if (alias == null || alias.isBlank()) {
            throw XrdRuntimeException.systemException(ErrorCode.INVALID_CHARACTERS)
                    .details("ACME account key pair alias must not be blank")
                    .build();
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(alias.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Parses a raw Vault secret map into a {@link DsTlsEnrollmentStatus}. Shared by every {@link VaultClient}
     * implementation regardless of whether its underlying client returns {@code Map<String, Object>} or
     * {@code Map<String, String>} values. A missing or blank value means the field is absent, so records written
     * by {@link #toDsTlsEnrollmentStatusSecret(DsTlsEnrollmentStatus)} and older records that omitted optional
     * keys both parse.
     */
    default DsTlsEnrollmentStatus toDsTlsEnrollmentStatus(Map<String, ?> secret) {
        var method = presentValue(secret, METHOD_KEY);
        var nextRenewalTime = presentValue(secret, NEXT_RENEWAL_TIME_KEY);
        return new DsTlsEnrollmentStatus(
                method == null ? null : DsTlsEnrollmentMethod.valueOf(method),
                nextRenewalTime == null ? null : Instant.parse(nextRenewalTime),
                presentValue(secret, LAST_ERROR_KEY),
                presentValue(secret, CERTIFICATE_FINGERPRINT_KEY),
                presentValue(secret, MANUAL_NOTICE_KEY));
    }

    /**
     * Builds the raw Vault secret map for a {@link DsTlsEnrollmentStatus}, the inverse of
     * {@link #toDsTlsEnrollmentStatus(Map)}. Every key is always written, blank when the field is absent: the
     * OpenBao policy for this path grants no delete, so clearing the record is an ordinary write, and a KV v1 mount
     * rejects a secret without data fields.
     */
    default Map<String, String> toDsTlsEnrollmentStatusSecret(DsTlsEnrollmentStatus status) {
        var secret = new HashMap<String, String>();
        secret.put(METHOD_KEY, status.method() == null ? "" : status.method().name());
        secret.put(NEXT_RENEWAL_TIME_KEY, status.nextRenewalTime() == null ? "" : status.nextRenewalTime().toString());
        secret.put(LAST_ERROR_KEY, status.lastError() == null ? "" : status.lastError());
        secret.put(CERTIFICATE_FINGERPRINT_KEY, status.certificateFingerprint() == null ? "" : status.certificateFingerprint());
        secret.put(MANUAL_NOTICE_KEY, status.manualNotice() == null ? "" : status.manualNotice());
        return secret;
    }

    /**
     * Parses a raw Vault secret map into the op-monitor CA certificate. Shared by every {@link VaultClient}
     * implementation regardless of whether its underlying client returns {@code Map<String, Object>} or
     * {@code Map<String, String>} values. A missing or blank {@code certificate} field means no CA is stored.
     */
    default Optional<X509Certificate> toOpMonitorCa(Map<String, ?> secret) {
        var pem = presentValue(secret, CERTIFICATE_KEY);
        if (pem == null) {
            return Optional.empty();
        }
        return Optional.of(CryptoUtils.readCertificate(new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8))));
    }

    /**
     * Builds the raw Vault secret map for the op-monitor CA certificate, the inverse of
     * {@link #toOpMonitorCa(Map)}. The record holds exactly the {@code certificate} field.
     */
    default Map<String, String> toOpMonitorCaSecret(X509Certificate certificate) {
        try {
            return Map.of(CERTIFICATE_KEY, toPem(certificate));
        } catch (IOException | CertificateEncodingException e) {
            throw XrdRuntimeException.systemException(e);
        }
    }

    /**
     * Builds the raw Vault secret map that marks the op-monitor CA as absent: the {@code certificate} field is kept,
     * blank. The OpenBao policy for this path grants no delete, so clearing is an ordinary write, and a KV v1 mount
     * rejects a secret without data fields.
     */
    default Map<String, String> toClearedOpMonitorCaSecret() {
        return Map.of(CERTIFICATE_KEY, "");
    }

    private static String presentValue(Map<String, ?> secret, String key) {
        var value = secret.get(key);
        if (value == null) {
            return null;
        }
        var text = value.toString();
        return text.isBlank() ? null : text;
    }
}
