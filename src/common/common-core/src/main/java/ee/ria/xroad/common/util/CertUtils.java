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
package ee.ria.xroad.common.util;

import ee.ria.xroad.common.conf.InternalSSLKey;
import ee.ria.xroad.common.crypto.identifier.Providers;
import ee.ria.xroad.common.crypto.identifier.SignAlgorithm;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.ASN1Encodable;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.asn1.DEROctetString;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.asn1.pkcs.RSAPrivateKey;
import org.bouncycastle.asn1.x500.RDN;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x500.style.BCStyle;
import org.bouncycastle.asn1.x500.style.IETFUtils;
import org.bouncycastle.asn1.x509.AccessDescription;
import org.bouncycastle.asn1.x509.AuthorityInformationAccess;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.GeneralName;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.CertIOException;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.bouncycastle.pkcs.PKCS10CertificationRequestBuilder;
import org.bouncycastle.pkcs.jcajce.JcaPKCS10CertificationRequestBuilder;
import org.niis.xroad.common.core.exception.ErrorCode;
import org.niis.xroad.common.core.exception.XrdRuntimeException;

import javax.security.auth.x500.X500Principal;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateException;
import java.security.cert.CertificateExpiredException;
import java.security.cert.CertificateNotYetValidException;
import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import static ee.ria.xroad.common.crypto.identifier.SignAlgorithm.SHA256_WITH_RSA;
import static ee.ria.xroad.common.util.CryptoUtils.CERT_FACTORY;
import static ee.ria.xroad.common.util.CryptoUtils.calculateCertHexHash;
import static ee.ria.xroad.common.util.CryptoUtils.toDERObject;
import static org.niis.xroad.common.core.exception.ErrorCode.INCORRECT_CERTIFICATE;

/**
 * Contains utility methods for working with certificates.
 */
@Slf4j
public final class CertUtils {

    static {
        Providers.init();
    }

    private static final int DIGITAL_SIGNATURE_IDX = 0;
    private static final int KEY_ENCIPHERMENT_IDX = 2;
    private static final int DATA_ENCIPHERMENT_IDX = 3;

    /** {@code GeneralName} tag for a DNS subject alternative name entry (RFC 5280). */
    private static final int GENERAL_NAME_DNS = 2;

    /** Fewest labels a wildcard name may have: {@code *} plus at least two more, so {@code *.org} never matches. */
    private static final int MIN_WILDCARD_LABELS = 3;

    private static final Pattern IPV4_LITERAL = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}");

    private static final List<String> FIELD_NAMES = List.of(
            "othername", "email", "DNS", "x400", "DirName", "ediPartyName",
            "URI", "IP Address", "Registered ID");

    private static final int OTHER_NAME_IDX = 0;
    private static final int X400_IDX = 3;
    private static final int EDI_PARTY_NAME_IDX = 5;
    private static final int MAX_IDX = 8;

    private static final List<Integer> UNSUPPORTED_FIELDS = List.of(
            OTHER_NAME_IDX, X400_IDX,
            EDI_PARTY_NAME_IDX);

    private CertUtils() {
    }

    public static String getCommonName(String subjectName) {
        X500Name x500Name = X500Names.fromString(subjectName);
        RDN[] rdns = x500Name.getRDNs(BCStyle.CN);
        ASN1Encodable commonName = rdns[0].getFirst().getValue();
        return IETFUtils.valueToString(commonName);
    }

    /**
     * @param cert certificate for which to get the subject common name
     * @return short name of the certificate subject.
     * Short name is used in messages and access checking.
     */
    public static String getSubjectCommonName(X509Certificate cert) {
        return getPrincipalCommonName(cert.getSubjectX500Principal());
    }

    /**
     * @param cert certificate for which to get the issuer common name
     * @return short name of the certificate issuer.
     */
    public static String getIssuerCommonName(X509Certificate cert) {
        return getPrincipalCommonName(cert.getIssuerX500Principal());
    }

    /**
     * return common name for a certificate principal
     *
     * @param principal principal for which to get the issuer common name
     * @return short name of the certificate principal.
     */
    private static String getPrincipalCommonName(X500Principal principal) {
        X500Name x500name = X500Names.fromPrincipal(principal);

        String cn = getRDNValue(x500name, BCStyle.CN);

        if (cn == null) {
            throw XrdRuntimeException.systemException(INCORRECT_CERTIFICATE,
                    "Certificate subject name does not contain common name");
        }

        return cn;
    }

    /**
     * Reads subject alternative names from certificate and returns its string representation
     *
     * @param cert certificate for which to get the subject alternative names
     * @return string representation of the subject alternative names
     */
    public static String getSubjectAlternativeNames(X509Certificate cert) {
        StringBuilder builder = new StringBuilder();
        Collection<List<?>> subjectAlternativeNames;
        try {
            subjectAlternativeNames = cert.getSubjectAlternativeNames();
        } catch (CertificateParsingException e) {
            throw XrdRuntimeException.systemException(INCORRECT_CERTIFICATE,
                    "Failed parsing the certificate information");
        }
        if (subjectAlternativeNames != null) {
            for (final List<?> sanItem : subjectAlternativeNames) {
                final Integer itemType = (Integer) sanItem.get(0);
                if (itemType >= 0 && itemType <= MAX_IDX) {
                    if (!builder.isEmpty()) builder.append(", ");
                    builder.append(FIELD_NAMES.get(itemType));
                    builder.append(':');
                    builder.append(UNSUPPORTED_FIELDS.contains(itemType) ? "<unsupported>" : (String) sanItem.get(1));
                }
            }
        }
        return builder.isEmpty() ? null : builder.toString();
    }

    /**
     * Reads the DNS-type subject alternative names from a certificate, in certificate order.
     *
     * @param cert certificate for which to get the DNS subject alternative names
     * @return the DNS subject alternative name values, or an empty list when the certificate has none
     * @throws CertificateParsingException if the certificate's subject alternative names cannot be parsed
     */
    public static List<String> getDnsSubjectAlternativeNames(X509Certificate cert) throws CertificateParsingException {
        Collection<List<?>> subjectAlternativeNames = cert.getSubjectAlternativeNames();
        if (subjectAlternativeNames == null) {
            return List.of();
        }
        return subjectAlternativeNames.stream()
                .filter(san -> san.size() > 1 && Integer.valueOf(GENERAL_NAME_DNS).equals(san.get(0)))
                .map(san -> san.get(1))
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .toList();
    }

    /**
     * Whether a DNS subject alternative name of the certificate covers the given host. Both sides are compared in
     * canonical form (lower case, no trailing dot). A name covers the host on an exact match, or as a wildcard per
     * RFC 6125, section 6.4.3, restricted to the common safe form: the whole leftmost label is {@code *}, and at
     * least two labels follow it. The wildcard covers a host with a non-empty leftmost label only. A host that is
     * {@link #isUnsupportedHostName(String) unsupported} is never covered.
     *
     * @param cert certificate whose DNS subject alternative names are checked
     * @param host host name that must be covered
     * @return {@code true} if a name covers the host; {@code false} if none does or the names cannot be parsed
     */
    public static boolean coversHostName(X509Certificate cert, String host) {
        String canonicalHost = canonicalHostName(host);
        if (isUnsupportedHostName(canonicalHost)) {
            return false;
        }
        try {
            return getDnsSubjectAlternativeNames(cert).stream()
                    .anyMatch(san -> nameMatchesHost(canonicalHostName(san), canonicalHost));
        } catch (CertificateParsingException _) {
            return false;
        }
    }

    /**
     * Which of the required host names a certificate covers, as {@link #coversHostName} decides. Every name is
     * reported in canonical form, in the order given. Each unsupported name is also in {@code uncovered}.
     *
     * @param covered names the certificate covers
     * @param uncovered names the certificate does not cover
     * @param unsupported names that are wildcard or IP address names, which a certificate is never ordered for
     * @param supported all other names, covered or not, in the order given
     */
    public record HostNameCoverage(Set<String> covered, Set<String> uncovered, Set<String> unsupported,
                                   Set<String> supported) {

        /**
         * @return the supported names the certificate does not cover, in the order given
         */
        public Set<String> supportedUncovered() {
            Set<String> names = new LinkedHashSet<>(supported);
            names.retainAll(uncovered);
            return names;
        }
    }

    /**
     * @param cert certificate whose DNS subject alternative names are checked
     * @param requiredNames host names that must be covered
     * @return the covered, uncovered and unsupported names among {@code requiredNames}
     */
    public static HostNameCoverage checkHostNameCoverage(X509Certificate cert, Collection<String> requiredNames) {
        Set<String> covered = new LinkedHashSet<>();
        Set<String> uncovered = new LinkedHashSet<>();
        Set<String> unsupported = new LinkedHashSet<>();
        Set<String> supported = new LinkedHashSet<>();
        for (String name : requiredNames) {
            String canonicalName = canonicalHostName(name);
            if (isUnsupportedHostName(canonicalName)) {
                unsupported.add(canonicalName);
            } else {
                supported.add(canonicalName);
            }
            if (coversHostName(cert, canonicalName)) {
                covered.add(canonicalName);
            } else {
                uncovered.add(canonicalName);
            }
        }
        return new HostNameCoverage(covered, uncovered, unsupported, supported);
    }

    /**
     * @param host host name
     * @return {@code true} if the host is a wildcard name or an IP address literal, which no certificate is ordered
     *     for and which {@link #coversHostName} never reports as covered
     */
    public static boolean isUnsupportedHostName(String host) {
        return host.indexOf('*') >= 0 || host.indexOf(':') >= 0 || IPV4_LITERAL.matcher(host).matches();
    }

    /**
     * @param name host name
     * @return {@code name} in canonical form: lower case, no trailing dot
     */
    public static String canonicalHostName(String name) {
        return StringUtils.removeEnd(name.toLowerCase(Locale.ROOT), ".");
    }

    private static boolean nameMatchesHost(String name, String host) {
        if (name.equals(host)) {
            return true;
        }
        String[] nameLabels = name.split("\\.", -1);
        if (nameLabels.length < MIN_WILDCARD_LABELS || !"*".equals(nameLabels[0])) {
            return false;
        }
        String[] hostLabels = host.split("\\.", -1);
        if (hostLabels.length != nameLabels.length || hostLabels[0].isEmpty()) {
            return false;
        }
        for (int i = 1; i < nameLabels.length; i++) {
            if (!nameLabels[i].equals(hostLabels[i])) {
                return false;
            }
        }
        return true;
    }

    public static String getSubjectAlternativeNameFromCsr(byte[] certRequest) throws IOException {
        PKCS10CertificationRequest csr = new PKCS10CertificationRequest(certRequest);
        return Optional.ofNullable(csr.getRequestedExtensions())
                .map(extensions -> extensions.getExtension(Extension.subjectAlternativeName))
                .map(sanExtension -> GeneralNames.getInstance(sanExtension.getExtnValue().getOctets()))
                .map(GeneralNames::getNames)
                .filter(ArrayUtils::isNotEmpty)
                .map(names -> names[0].getName().toString())
                .orElse(null);
    }

    /**
     * @param cert certificate from which to get the subject serial number
     * @return the SerialNumber component of the Subject field.
     */
    public static String getSubjectSerialNumber(X509Certificate cert) {
        X500Principal principal = cert.getSubjectX500Principal();
        X500Name x500name = X500Names.fromPrincipal(principal);

        return getRDNValue(x500name, BCStyle.SERIALNUMBER);
    }

    /**
     * Checks if this certificate is an authentication certificate.
     * The certificate is an authentication certificate, if it has ExtendedKeyUsage extension which contains
     * <pre>ClientAuthentication</pre> or if it has keyUsage extension which has <pre>digitalSignature</pre>,
     * <pre>keyEncipherment</pre> or <pre>dataEncipherment</pre> bit set.
     *
     * @param cert certificate to check
     * @return boolean
     * @throws XrdRuntimeException with {@code CertificateParsingException} if the cert has no keyUsage extension
     */
    public static boolean isAuthCertOrThrow(X509Certificate cert) {
        try {
            return isAuthCert(cert);
        } catch (CertificateParsingException e) {
            throw XrdRuntimeException.systemException(e);
        }
    }

    /**
     * Checks if this certificate is an authentication certificate.
     * The certificate is an authentication certificate, if it has ExtendedKeyUsage extension which contains
     * <pre>ClientAuthentication</pre> or if it has keyUsage extension which has <pre>digitalSignature</pre>,
     * <pre>keyEncipherment</pre> or <pre>dataEncipherment</pre> bit set.
     *
     * @param cert certificate to check
     * @return boolean
     * @throws CertificateParsingException if the cert has no keyUsage extension
     */
    public static boolean isAuthCert(X509Certificate cert) throws CertificateParsingException {
        List<String> extendedKeyUsage = cert.getExtendedKeyUsage();

        if (extendedKeyUsage != null && extendedKeyUsage.contains("1.3.6.1.5.5.7.3.2")) {
            return true;
        }

        boolean[] keyUsage = cert.getKeyUsage();

        if (keyUsage == null) {
            throw new CertificateParsingException("Certificate does not contain keyUsage extension");
        }

        return keyUsage[DIGITAL_SIGNATURE_IDX]
                || keyUsage[KEY_ENCIPHERMENT_IDX]
                || keyUsage[DATA_ENCIPHERMENT_IDX];
    }

    /**
     * Checks if this certificate is a signing certificate.
     * The certificate is a signing certificate, if it has keyUsage extension which has <pre>nonRepudiation</pre>
     * bit set.
     *
     * @param cert certificate to check
     * @return boolean
     */
    public static boolean isSigningCert(X509Certificate cert) {
        boolean[] keyUsage = cert.getKeyUsage();

        if (keyUsage == null) {
            throw XrdRuntimeException.systemException(ErrorCode.INTERNAL_ERROR)
                    .details("Certificate does not contain keyUsage extension")
                    .build();
        }

        return keyUsage[1]; // nonRepudiation
    }

    /**
     * Checks if the certificate is valid at the current time.
     *
     * @param cert certificate to check
     * @return boolean
     */
    public static boolean isValid(X509Certificate cert) {
        try {
            cert.checkValidity();

            return true;
        } catch (CertificateExpiredException | CertificateNotYetValidException ex) {
            log.info("Certificate not valid: {}", ex.getMessage(), ex);

            return false;
        }
    }

    /**
     * Checks if the certificate is self-signed.
     *
     * @param cert certificate to check
     * @return boolean
     */
    public static boolean isSelfSigned(X509Certificate cert) {
        return cert.getIssuerX500Principal().equals(cert.getSubjectX500Principal());
    }

    public static X509Certificate[] createSelfSignedCertificate(String commonName, KeyPair keyPair, long expirationInDays)
            throws CertIOException, OperatorCreationException, CertificateException {
        X500Name subject = X500Names.fromString("CN=" + commonName);
        JcaX509v3CertificateBuilder certificateBuilder =
                new JcaX509v3CertificateBuilder(
                        subject,
                        BigInteger.ONE,
                        Date.from(TimeUtils.now()),
                        Date.from(TimeUtils.now().plus(expirationInDays, ChronoUnit.DAYS)),
                        subject,
                        keyPair.getPublic());
        KeyUsage keyUsage = new KeyUsage(KeyUsage.digitalSignature);
        certificateBuilder.addExtension(Extension.keyUsage, true, keyUsage);
        ContentSigner signer = new JcaContentSignerBuilder(SignAlgorithm.SHA512_WITH_RSA.name()).build(keyPair.getPrivate());
        X509CertificateHolder holder = certificateBuilder.build(signer);
        X509Certificate certificate = new JcaX509CertificateConverter().getCertificate(holder);
        X509Certificate[] certificateChain = new X509Certificate[1];
        certificateChain[0] = certificate;
        return certificateChain;
    }

    /**
     * @param subject certificate from which to get the OCSP responder URI
     * @return OCSP responder URI from given certificate.
     * @throws IOException if an I/O error occurred
     */
    public static String getOcspResponderUriFromCert(X509Certificate subject) throws IOException {
        final byte[] extensionValue = subject.getExtensionValue(Extension.authorityInfoAccess.toString());

        if (extensionValue != null) {
            ASN1Primitive derObject = toDERObject(extensionValue);

            if (derObject instanceof DEROctetString derOctetString) {
                derObject = toDERObject(derOctetString.getOctets());

                AuthorityInformationAccess authorityInformationAccess =
                        AuthorityInformationAccess.getInstance(derObject);
                AccessDescription[] descriptions = authorityInformationAccess.getAccessDescriptions();

                for (AccessDescription desc : descriptions) {
                    if (desc.getAccessMethod().equals(AccessDescription.id_ad_ocsp)) {
                        GeneralName generalName = desc.getAccessLocation();

                        return generalName.getName().toString();
                    }
                }
            }
        }

        return null;
    }

    /**
     * @param certs list of certificates
     * @return array of certificate SHA-256 hashes for given list of certificates.
     * @throws CertificateEncodingException if a certificate encoding error occurs
     * @throws IOException                  if an I/O error occurred
     */
    public static String[] getHashes(List<X509Certificate> certs)
            throws CertificateEncodingException, IOException {
        String[] certHashes = new String[certs.size()];

        for (int i = 0; i < certs.size(); i++) {
            certHashes[i] = calculateCertHexHash(certs.get(i));
        }

        return certHashes;
    }

    /**
     * @param name the name
     * @param id   the identifier of the value
     * @return the RDN value from the X500Name.
     */
    public static String getRDNValue(X500Name name, ASN1ObjectIdentifier id) {
        RDN[] cnList = name.getRDNs(id);

        if (cnList.length == 0) {
            return null;
        }

        return IETFUtils.valueToString(cnList[0].getFirst().getValue());
    }

    /**
     * Generates certificate request
     *
     * @return byte content of the certificate request
     */
    public static byte[] generateCertRequest(PrivateKey privateKey, PublicKey publicKey, String principal)
            throws OperatorCreationException, IOException {
        X500Principal subject = new X500Principal(principal);

        ContentSigner signGen = new JcaContentSignerBuilder(SHA256_WITH_RSA.name()).build(privateKey);

        PKCS10CertificationRequestBuilder builder = new JcaPKCS10CertificationRequestBuilder(subject, publicKey);
        PKCS10CertificationRequest csr = builder.build(signGen);

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            try (Writer destination = new OutputStreamWriter(output)) {
                try (JcaPEMWriter pemWriter = new JcaPEMWriter(destination)) {
                    pemWriter.writeObject(csr);
                }
                return output.toByteArray();
            }
        }
    }

    /**
     * Read private and public keys from PEM file
     *
     * @param filename file containing the keypair
     * @return KeyPair
     * @throws NoSuchAlgorithmException when algorithm for decoding is not available
     * @throws InvalidKeySpecException  when key file is invalid
     * @throws IOException              when I/O error occurs
     */
    public static KeyPair readKeyPairFromPemFile(String filename)
            throws NoSuchAlgorithmException, InvalidKeySpecException, IOException {
        File pkFile = new File(filename);
        try (PEMParser pemParser = new PEMParser(new FileReader(pkFile))) {
            Object o = pemParser.readObject();
            if (!(o instanceof PrivateKeyInfo pki)) {
                throw XrdRuntimeException.systemInternalError("Could not read key from '%s'".formatted(filename));
            }
            KeyFactory kf = KeyFactory.getInstance("RSA");
            final PKCS8EncodedKeySpec ks = new PKCS8EncodedKeySpec(pki.getEncoded());
            final PrivateKey privateKey = kf.generatePrivate(ks);
            final RSAPrivateKey rpk = RSAPrivateKey.getInstance(pki.parsePrivateKey());
            final PublicKey publicKey = kf.generatePublic(new RSAPublicKeySpec(rpk.getModulus(),
                    rpk.getPublicExponent()));
            return new KeyPair(publicKey, privateKey);
        }
    }

    /**
     * Write certificate to file
     *
     * @param certBytes raw bytes of the certificate
     * @param filename  output file
     * @throws IOException when I/O error occurs
     */
    public static void writePemToFile(byte[] certBytes, String filename) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(filename)) {
            fos.write(certBytes);
        }
    }

    /**
     * Read X509 certificate chain from byte array
     *
     * @param certBytes certificates byte array
     * @return X509Certificate
     * @throws XrdRuntimeException when certificate is invalid
     */
    public static X509Certificate[] readCertificateChain(byte[] certBytes) {
        try (InputStream is = new ByteArrayInputStream(certBytes)) {
            return CERT_FACTORY.generateCertificates(is).stream()
                    .map(X509Certificate.class::cast)
                    .toArray(X509Certificate[]::new);
        } catch (CertificateException | IOException e) {
            throw XrdRuntimeException.systemException(ErrorCode.INVALID_CERTIFICATE)
                    .cause(e)
                    .build();
        }
    }

    /**
     * Create and write pkcs12 keystore to file
     *
     * @param filenameKey pem file containing private key
     * @param certBytes   certificates byte array
     * @param filenameP12 output filename of the .p12 keystore
     * @throws Exception when error occurs
     */
    public static void createPkcs12(String filenameKey, byte[] certBytes, String filenameP12)
            throws NoSuchAlgorithmException, InvalidKeySpecException, IOException, KeyStoreException, CertificateException {
        KeyPair keyPair = readKeyPairFromPemFile(filenameKey);
        PrivateKey privateKey = keyPair.getPrivate();

        Certificate[] outChain = readCertificateChain(certBytes);

        KeyStore outStore = KeyStore.getInstance("PKCS12");
        outStore.load(null, InternalSSLKey.getKEY_PASSWORD());
        outStore.setKeyEntry(InternalSSLKey.KEY_ALIAS, privateKey, InternalSSLKey.getKEY_PASSWORD(), outChain);
        try (OutputStream outputStream = new FileOutputStream(filenameP12)) {
            outStore.store(outputStream, InternalSSLKey.getKEY_PASSWORD());
            outputStream.flush();
        }
    }

    /**
     * Returns string identifying the certificate. The string consists of the issuer DN and serial number.
     * This method is used for logging purposes.
     *
     * @param certificate the certificate
     * @return the string identifying the certificate
     */
    public static String identify(X509Certificate certificate) {
        return certificate.getIssuerX500Principal() + " " + certificate.getSerialNumber();
    }

    public static byte[] convertPemCsrToDer(byte[] pemCsr) {
        try (PEMParser pemParser = new PEMParser(
                new InputStreamReader(new ByteArrayInputStream(pemCsr), StandardCharsets.UTF_8))) {
            Object object = pemParser.readObject();
            if (!(object instanceof PKCS10CertificationRequest csr)) {
                throw XrdRuntimeException.systemException(ErrorCode.INVALID_PEM_CSR)
                        .details("Invalid PEM object type, expected PKCS10CertificationRequest")
                        .build();
            }
            return csr.getEncoded();
        } catch (Exception e) {
            throw XrdRuntimeException.systemException(ErrorCode.INVALID_PEM_CSR)
                    .details("Failed to parse PEM CSR")
                    .cause(e)
                    .build();
        }
    }
}
