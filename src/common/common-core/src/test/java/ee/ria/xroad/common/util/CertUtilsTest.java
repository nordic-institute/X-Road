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

import ee.ria.xroad.common.DerSubjectCertUtil;
import ee.ria.xroad.common.TestCertUtil;

import org.apache.commons.io.IOUtils;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x500.style.BCStyle;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.junit.Before;
import org.junit.Test;
import org.niis.xroad.common.core.exception.ErrorCode;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.test.ConnectorTlsCoverageFixture;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for {@link CertUtils}
 */
public class CertUtilsTest {

    /**
     * Setup test
     * @throws IOException when error occurs
     */
    @Before
    public void before() throws IOException {
        final String pkcsPath = "src/test/resources/internal.p12";
        Path path = Paths.get(pkcsPath);
        if (Files.exists(path)) {
            Files.delete(path);
        }
    }

    /**
     * Test generate certificate request
     * @throws NoSuchAlgorithmException when algorithm is not available
     * @throws OperatorCreationException when operator cannot be created
     * @throws IOException when I/O error occurs
     */
    @Test
    public void testGenerateCertRequest() throws NoSuchAlgorithmException, OperatorCreationException, IOException {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair pair = gen.generateKeyPair();
        PrivateKey privateKey = pair.getPrivate();
        PublicKey publicKey = pair.getPublic();
        byte[] certRequest = CertUtils.generateCertRequest(privateKey, publicKey, "C=FI, CN=foo.bar.com");
        assertTrue(certRequest != null && certRequest.length > 0);
    }

    /**
     * Test reading a keypair from file
     * @throws NoSuchAlgorithmException when algorithm is not available
     * @throws IOException when I/O error occurs
     * @throws InvalidKeySpecException when keypair is invalid
     */
    @Test
    public void testReadKeyPair() throws NoSuchAlgorithmException, IOException, InvalidKeySpecException {
        KeyPair keyPair = CertUtils.readKeyPairFromPemFile("src/test/resources/internal.key");
        assertNotNull(keyPair);
        assertNotNull(keyPair.getPrivate());
        assertNotNull(keyPair.getPublic());
    }

    /**
     * Test reading certificate from byte array
     * @throws CertificateException when certificate is invalid
     * @throws IOException when I/O error occurs
     */
    @Test
    public void testReadCertificate() throws CertificateException, IOException {
        File file = new File("src/test/resources/internal.crt");
        byte[] bytes = Files.readAllBytes(file.toPath());
        X509Certificate[] certificate = CertUtils.readCertificateChain(bytes);
        assertNotNull(certificate);
        assertEquals(certificate[0].getSubjectX500Principal().toString(), "CN=ubuntu-xroad-securityserver-dev");
    }

    /**
     * Test creating pkcs12 keystore
     * @throws Exception when error occurs
     */
    @Test
    public void testCreatePkcs12() throws Exception {
        final String pkcsPath = "src/test/resources/internal.p12";
        File file = new File("src/test/resources/internal.crt");
        byte[] bytes = Files.readAllBytes(file.toPath());
        CertUtils.createPkcs12("src/test/resources/internal.key", bytes, pkcsPath);
        Path path = Paths.get(pkcsPath);
        assertTrue(Files.exists(path));
    }

    @Test
    public void testGetSubjectAlternativeNamesEmpty() throws CertificateException, IOException {
        final String certPath = "src/test/resources/cert_empty.pem";
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        try (FileInputStream in = new FileInputStream(certPath)) {
            X509Certificate cert = (X509Certificate) cf.generateCertificate(in);
            assertNull(CertUtils.getSubjectAlternativeNames(cert));
        }
    }

    @Test
    public void testGetSubjectAlternativeNamesSimple() throws CertificateException, IOException {
        final String certPath = "src/test/resources/cert_simple.pem";
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        try (FileInputStream in = new FileInputStream(certPath)) {
            X509Certificate cert = (X509Certificate) cf.generateCertificate(in);
            assertEquals("DNS:*.example.org", CertUtils.getSubjectAlternativeNames(cert));
        }
    }

    @Test
    public void testGetSubjectAlternativeNamesMulti() throws CertificateException, IOException {
        final String certPath = "src/test/resources/cert_multi.pem";
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        try (FileInputStream in = new FileInputStream(certPath)) {
            X509Certificate cert = (X509Certificate) cf.generateCertificate(in);
            assertEquals("email:my@example.org, URI:http://example.org/, "
                            + "DirName:CN=My Name,OU=My Unit,O=My Organization,C=UK, DNS:*.example.org, "
                            + "othername:<unsupported>, Registered ID:1.2.3.4, IP Address:192.168.7.1",
                    CertUtils.getSubjectAlternativeNames(cert));
        }
    }

    @Test
    public void testGetSubjectAlternativeNamesMultiAlternativeOrder() throws CertificateException, IOException {
        final String certPath = "src/test/resources/cert_multi2.pem";
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        try (FileInputStream in = new FileInputStream(certPath)) {
            X509Certificate cert = (X509Certificate) cf.generateCertificate(in);
            assertEquals("DirName:CN=My Name,OU=My Unit,O=My Organization,C=UK, "
                            + "URI:http://example.org/, othername:<unsupported>, Registered ID:1.2.3.4,"
                            + " IP Address:192.168.7.1, email:my@example.org, DNS:*.example.org",
                    CertUtils.getSubjectAlternativeNames(cert));
        }
    }

    @Test
    public void testGetDnsSubjectAlternativeNamesReturnsDnsNamesOnly() throws CertificateException, IOException {
        final String certPath = "src/test/resources/cert_multi.pem";
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        try (FileInputStream in = new FileInputStream(certPath)) {
            X509Certificate cert = (X509Certificate) cf.generateCertificate(in);
            assertEquals(List.of("*.example.org"), CertUtils.getDnsSubjectAlternativeNames(cert));
        }
    }

    @Test
    public void testGetDnsSubjectAlternativeNamesEmptyWithoutSanExtension() throws CertificateException, IOException {
        final String certPath = "src/test/resources/cert_empty.pem";
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        try (FileInputStream in = new FileInputStream(certPath)) {
            X509Certificate cert = (X509Certificate) cf.generateCertificate(in);
            assertEquals(List.of(), CertUtils.getDnsSubjectAlternativeNames(cert));
        }
    }

    @Test(expected = CertificateParsingException.class)
    public void testGetDnsSubjectAlternativeNamesPropagatesParseFailure() throws CertificateParsingException {
        X509Certificate cert = mock(X509Certificate.class);
        doThrow(new CertificateParsingException("bad SAN extension")).when(cert).getSubjectAlternativeNames();

        CertUtils.getDnsSubjectAlternativeNames(cert);
    }

    @Test
    public void testGetDnsSubjectAlternativeNamesKeepsCertificateOrder() throws CertificateParsingException {
        X509Certificate cert = mock(X509Certificate.class);
        doReturn(List.of(
                List.of(7, "1.2.3.4"),
                List.of(2, "zebra.example.org"),
                List.of(1, "someone@example.org"),
                List.of(2, "mango.example.org"),
                List.of(2, "apple.example.org")
        )).when(cert).getSubjectAlternativeNames();

        assertEquals(List.of("zebra.example.org", "mango.example.org", "apple.example.org"),
                CertUtils.getDnsSubjectAlternativeNames(cert));
    }

    @Test
    public void coversHostNameMatchesExactNameAndWildcardIgnoringCase() throws CertificateParsingException {
        assertTrue(CertUtils.coversHostName(certWithDnsNames("issuer.example.org"), "issuer.example.org"));
        assertTrue(CertUtils.coversHostName(certWithDnsNames("*.example.org"), "issuer.example.org"));
        assertTrue(CertUtils.coversHostName(certWithDnsNames("*.Example.ORG"), "ISSUER.example.org"));
        assertFalse(CertUtils.coversHostName(certWithDnsNames("other.example.org"), "issuer.example.org"));
    }

    @Test
    public void coversHostNameRejectsWildcardOverMatches() throws CertificateParsingException {
        String[][] sanAndHost = {
                {"*.example.org", "example.org"},
                {"*.example.org", "a.b.example.org"},
                {"*.example.org", "issuer.example.com"},
                {"*.example.org", ".example.org"},
                {"*.org", "example.org"},
                {"iss*.example.org", "issuer.example.org"}
        };
        for (String[] pair : sanAndHost) {
            assertFalse(pair[0] + " must not cover " + pair[1], CertUtils.coversHostName(certWithDnsNames(pair[0]), pair[1]));
        }
    }

    @Test
    public void coversHostNameTreatsATrailingDotAsCanonicalOnBothSides() throws CertificateParsingException {
        assertTrue(CertUtils.coversHostName(certWithDnsNames("host.example.org"), "host.example.org."));
        assertTrue(CertUtils.coversHostName(certWithDnsNames("host.example.org."), "host.example.org"));
    }

    @Test
    public void coversHostNameCoversNothingWithoutAUsableSubjectAlternativeName() throws CertificateParsingException {
        X509Certificate withoutSan = mock(X509Certificate.class);
        doReturn(null).when(withoutSan).getSubjectAlternativeNames();
        X509Certificate unparseable = mock(X509Certificate.class);
        doThrow(new CertificateParsingException("bad SAN extension")).when(unparseable).getSubjectAlternativeNames();

        assertFalse(CertUtils.coversHostName(withoutSan, "host.example.org"));
        assertFalse(CertUtils.coversHostName(unparseable, "host.example.org"));
    }

    @Test
    public void coversHostNameNeverCoversAWildcardOrIpAddressHost() throws CertificateParsingException {
        assertFalse(CertUtils.coversHostName(certWithDnsNames("*.example.org"), "*.example.org"));
        assertFalse(CertUtils.coversHostName(certWithDnsNames("192.0.2.10"), "192.0.2.10"));
        assertFalse(CertUtils.coversHostName(certWithDnsNames("2001:db8::1"), "2001:db8::1"));
    }

    @Test
    public void checkHostNameCoverageReportsIpLiteralAsUncoveredAndUnsupported() throws CertificateParsingException {
        CertUtils.HostNameCoverage coverage = CertUtils.checkHostNameCoverage(
                certWithDnsNames("host.example.org", "192.0.2.10"), List.of("host.example.org", "192.0.2.10", "2001:db8::1"));

        assertEquals(Set.of("host.example.org"), coverage.covered());
        assertEquals(Set.of("192.0.2.10", "2001:db8::1"), coverage.uncovered());
        assertEquals(Set.of("192.0.2.10", "2001:db8::1"), coverage.unsupported());
    }

    @Test
    public void checkHostNameCoverageReportsAWildcardNameAsUncoveredAndUnsupported() throws CertificateParsingException {
        CertUtils.HostNameCoverage coverage = CertUtils.checkHostNameCoverage(
                certWithDnsNames("*.example.org"), List.of("*.example.org", "a.example.org"));

        assertEquals(Set.of("a.example.org"), coverage.covered());
        assertEquals(Set.of("*.example.org"), coverage.uncovered());
        assertEquals(Set.of("*.example.org"), coverage.unsupported());
    }

    @Test
    public void checkHostNameCoverageSplitsTheFixtureNamesAndReportsThemCanonically() throws CertificateParsingException {
        CertUtils.HostNameCoverage coverage = CertUtils.checkHostNameCoverage(
                certWithDnsNames(ConnectorTlsCoverageFixture.CERTIFICATE_DNS_NAMES.toArray(String[]::new)),
                ConnectorTlsCoverageFixture.requiredNames());

        assertEquals(new LinkedHashSet<>(ConnectorTlsCoverageFixture.COVERED), coverage.covered());
        assertEquals(new LinkedHashSet<>(ConnectorTlsCoverageFixture.uncoveredNames()), coverage.uncovered());
        assertEquals(new LinkedHashSet<>(ConnectorTlsCoverageFixture.UNSUPPORTED), coverage.unsupported());
    }

    @Test
    public void checkHostNameCoverageListsTheSupportedNamesInTheOrderGivenAndTheSupportedUncoveredOnes()
            throws CertificateParsingException {
        CertUtils.HostNameCoverage coverage = CertUtils.checkHostNameCoverage(
                certWithDnsNames("b.example.org", "192.0.2.10"),
                List.of("a.example.org", "192.0.2.10", "B.example.org", "*.example.org", "c.example.org"));

        assertEquals(List.of("a.example.org", "b.example.org", "c.example.org"), List.copyOf(coverage.supported()));
        assertEquals(List.of("a.example.org", "c.example.org"), List.copyOf(coverage.supportedUncovered()));
    }

    private static X509Certificate certWithDnsNames(String... dnsNames) throws CertificateParsingException {
        X509Certificate cert = mock(X509Certificate.class);
        doReturn(Arrays.stream(dnsNames).map(name -> List.of(2, name)).toList()).when(cert).getSubjectAlternativeNames();
        return cert;
    }

    /**
     * Tests that the name extractor returns correct name from certificate.
     */
    @Test
    public void getSubjectCommonName() {
        X509Certificate cert = TestCertUtil.getProducer().certChain[0];
        String commonName = CertUtils.getSubjectCommonName(cert);
        assertEquals("producer", commonName);
    }

    /**
     * Tests getting the subject serial number from the certificate.
     * @throws Exception if an error occurs
     */
    @Test
    public void getSubjectSerialNumber() throws Exception {
        String base64data = IOUtils.toString(new FileInputStream(
                "../common-test/src/test/certs/test-esteid.txt"), StandardCharsets.UTF_8);
        X509Certificate cert = CryptoUtils.readCertificate(base64data);
        String serialNumber = CertUtils.getSubjectSerialNumber(cert);
        assertEquals("47101010033", serialNumber);
    }

    /**
     * Tests that getting serial number from a certificate which does not have
     * one returns null.
     * @throws Exception if an error occurs
     */
    @Test
    public void subjectSerialNumberNotAvailable() throws Exception {
        X509Certificate cert = TestCertUtil.getProducer().certChain[0];
        String serialNumber = CertUtils.getSubjectSerialNumber(cert);
        assertNull(serialNumber);
    }

    @Test
    public void getCommonNamesOfSubjectWithThreeLetterCountry() {
        X509Certificate cert = DerSubjectCertUtil.selfSignedCertificate(
                DerSubjectCertUtil.derName("C", "DEV", "O", "COM", "CN", "222"));

        assertEquals("222", CertUtils.getSubjectCommonName(cert));
        assertEquals("222", CertUtils.getIssuerCommonName(cert));
    }

    @Test
    public void getCommonNamesOfSubjectWithLongCommonName() {
        String longName = "x".repeat(65);
        X509Certificate cert = DerSubjectCertUtil.selfSignedCertificate(
                DerSubjectCertUtil.derName("C", "FI", "O", "COM", "CN", longName));

        assertEquals(longName, CertUtils.getSubjectCommonName(cert));
        assertEquals(longName, CertUtils.getIssuerCommonName(cert));
    }

    @Test
    public void getCommonNamesOfSubjectWithRepeatedCommonNameReturnMostSpecific() {
        X509Certificate cert = DerSubjectCertUtil.selfSignedCertificate(
                DerSubjectCertUtil.derName("C", "FI", "O", "COM", "CN", "outer", "CN", "inner"));

        assertEquals("inner", CertUtils.getSubjectCommonName(cert));
        assertEquals("inner", CertUtils.getIssuerCommonName(cert));
    }

    @Test
    public void getSubjectSerialNumberOfSubjectWithRepeatedSerialNumberReturnsMostSpecific() {
        X509Certificate cert = DerSubjectCertUtil.selfSignedCertificate(
                DerSubjectCertUtil.derName("C", "FI", "serialNumber", "1", "serialNumber", "2", "CN", "x"));

        assertEquals("2", CertUtils.getSubjectSerialNumber(cert));
    }

    @Test
    public void getSubjectSerialNumberOfSubjectWithThreeLetterCountry() {
        X509Certificate cert = DerSubjectCertUtil.selfSignedCertificate(
                DerSubjectCertUtil.derName("C", "DEV", "serialNumber", "47101010033", "CN", "x".repeat(65)));

        assertEquals("47101010033", CertUtils.getSubjectSerialNumber(cert));
    }

    @Test
    public void convertPemCsrToDer() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair pair = gen.generateKeyPair();
        byte[] pemCsr = CertUtils.generateCertRequest(
                pair.getPrivate(), pair.getPublic(), "C=FI, CN=test.example.com");

        byte[] derCsr = CertUtils.convertPemCsrToDer(pemCsr);

        PKCS10CertificationRequest csr = new PKCS10CertificationRequest(derCsr);
        assertNotNull(csr);
        X500Name subject = csr.getSubject();
        assertEquals("test.example.com", CertUtils.getRDNValue(subject, BCStyle.CN));
        assertEquals("FI", CertUtils.getRDNValue(subject, BCStyle.C));
    }

    @Test
    public void convertPemCsrToDerInvalidBase64() {
        String invalidPemCsr = "-----BEGIN CERTIFICATE REQUEST-----\n"
               + "Not@Valid#Base64!\n"
               + "-----END CERTIFICATE REQUEST-----";
        try {
            CertUtils.convertPemCsrToDer(invalidPemCsr.getBytes());
        } catch (XrdRuntimeException e) {
            assertEquals(ErrorCode.INVALID_PEM_CSR.code(), e.getErrorCode());
        }
    }

}
