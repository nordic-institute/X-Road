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
package org.niis.xroad.globalconf.impl.ocsp;

import ee.ria.xroad.common.OcspTestUtils;
import ee.ria.xroad.common.TestCertUtil;
import ee.ria.xroad.common.TestSecurityUtil;
import ee.ria.xroad.common.util.TimeUtils;

import com.google.common.cache.Cache;
import org.bouncycastle.asn1.x509.CRLReason;
import org.bouncycastle.cert.ocsp.CertificateStatus;
import org.bouncycastle.cert.ocsp.OCSPException;
import org.bouncycastle.cert.ocsp.OCSPResp;
import org.bouncycastle.cert.ocsp.RevokedStatus;
import org.bouncycastle.cert.ocsp.SingleResp;
import org.bouncycastle.cert.ocsp.UnknownStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.test.globalconf.EmptyGlobalConf;

import java.io.IOException;
import java.lang.reflect.Field;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.niis.xroad.common.core.exception.ErrorCode.CERT_VALIDATION;
import static org.niis.xroad.common.core.exception.ErrorCode.INCORRECT_VALIDATION_INFO;

/**
 * Tests the OCSP verifier.
 */
public class OcspVerifierTest {

    OcspVerifierFactory ocspVerifierFactory = new OcspVerifierFactory();

    static {
        TestSecurityUtil.initSecurity();
    }

    GlobalConfProvider globalConfProvider;
    X509Certificate subject;
    X509Certificate anotherSubject;
    X509Certificate issuer;
    X509Certificate signer;
    PrivateKey signerKey;
    X509Certificate unauthorizedSigner;
    PrivateKey unauthorizedSignerKey;

    /**
     * Test that verifying OCSP response against an invalid certificate fails.
     *
     * @throws Exception if an error occurs
     */
    @Test
    void errorCertMismatch() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD, thisUpdate, null);
        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, subject, subject))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * Test that verifying OCSP response against an invalid response signature
     * fails.
     */
    @Test
    void errorInvalidResponseSignature() {
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, issuer, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * Tests that verifying fails if signer info mismatches.
     */
    @Test
    void errorSignerIdentityMismatch() {
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                issuer, signerKey, CertificateStatus.GOOD);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, issuer, signer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * Tests that verifying fails if signer is unauthorized.
     */
    @Test
    void errorSignerUnauthorized() {
        // we now sign the response with a cert that has been
        // issued by another CA
        X509Certificate anotherSignerCert = TestCertUtil.getCa2TestOrg().certChain[0];
        assertNotNull(anotherSignerCert);
        PrivateKey anotherSignerKey = TestCertUtil.getCa2TestOrg().key;
        assertNotNull(anotherSignerKey);

        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                anotherSignerCert, anotherSignerKey, CertificateStatus.GOOD);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * Tests that verifying fails if OCSP response thisUpdate is newer than now
     *
     * @throws Exception if an error occurs
     */
    @Test
    void errorThisUpdateAfterNow() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plusMillis(12345L));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD,
                thisUpdate, new Date());

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * Tests that verifying fails if OCSP response nextUpdate is older than now
     *
     * @throws Exception if an error occurs
     */
    @Test
    void errorNextUpdateBeforeNow() throws Exception {
        Date nextUpdate = Date.from(TimeUtils.now().minusMillis(12345L));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD,
                new Date(), nextUpdate);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * Tests that verifying does not fail if OCSP response nextUpdate is before now and nextUpdate
     * verification is turned off.
     *
     * @throws Exception if an error occurs
     */
    @Test
    void nextUpdateBeforeNow() throws Exception {
        Date nextUpdate = Date.from(TimeUtils.now().minusMillis(12345L));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD,
                new Date(), nextUpdate);
        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(false));
        verifier.verifyValidityAndStatus(ocsp, subject, issuer);
    }

    /**
     * Tests that verifying succeeds if certificate status is good.
     *
     * @throws Exception if an error occurs
     */
    @Test
    void certStatusGood() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD,
                thisUpdate, null);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        verifier.verifyValidityAndStatus(ocsp, subject, issuer);
    }

    /**
     * Tests that verifying succeeds if certificate status is revoked.
     *
     * @throws Exception if an error occurs
     */
    @Test
    void certStatusRevoked() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey,
                new RevokedStatus(new Date(), CRLReason.unspecified),
                thisUpdate, null);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(CERT_VALIDATION.code()));
    }

    /**
     * Tests that verifying succeeds if certificate status is unknown.
     *
     * @throws Exception if an error occurs
     */
    @Test
    void certStatusUnknown() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, new UnknownStatus(),
                thisUpdate, null);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(CERT_VALIDATION.code()));
    }

    @Test
    void responseValidityCache() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD,
                thisUpdate, null);

        OcspVerifier verifier =
                ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        Field field = OcspVerifierFactory.class.getDeclaredField("responseValidityCache");
        field.setAccessible(true);
        Cache<String, SingleResp> cache = (Cache<String, SingleResp>) field.get(ocspVerifierFactory);

        verifier.verifyValidity(ocsp, subject, issuer);
        SingleResp first = cache.asMap().values().iterator().next();
        verifier.verifyValidity(ocsp, subject, issuer);

        assertThat(cache.size()).isEqualTo(1);
        assertThat(cache.asMap().values().iterator().next()).isSameAs(first);
    }

    /**
     * A response cached for one subject certificate is rejected when the same response is then checked
     * for a different subject certificate under the same issuer, on the same verifier.
     */
    @Test
    void cachedResponseRejectedForDifferentSubject() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer,
                signer, signerKey, CertificateStatus.GOOD, thisUpdate, null);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        verifier.verifyValidityAndStatus(ocsp, subject, issuer);

        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, anotherSubject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * {@code verifyValidity} accepts a fresh REVOKED response, because it does not check the status.
     * {@code verifyValidityAndStatus} on the same verifier then rejects the same response on its status.
     */
    @Test
    void verifyValidityAcceptsRevokedResponseThatVerifyValidityAndStatusRejects() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp ocsp = OcspTestUtils.createOCSPResponse(subject, issuer, signer, signerKey,
                new RevokedStatus(new Date(), CRLReason.unspecified), thisUpdate, null);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        verifier.verifyValidity(ocsp, subject, issuer);

        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(ocsp, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(CERT_VALIDATION.code()));
    }

    /**
     * A response with the same {@code hashCode()} as a genuine REVOKED response that already filled the
     * cache must still be rejected, because its own signer is not authorized.
     */
    @Test
    void lookAlikeResponseAfterRevokedIsRejected() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp genuineRevoked = OcspTestUtils.createOCSPResponse(subject, issuer, signer, signerKey,
                new RevokedStatus(new Date(), CRLReason.unspecified), thisUpdate, null);
        OCSPResp lookAlike = lookAlikeOf(genuineRevoked, thisUpdate);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(genuineRevoked, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(CERT_VALIDATION.code()));

        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(lookAlike, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * The same as {@link #lookAlikeResponseAfterRevokedIsRejected()}, but a genuine GOOD response fills
     * the cache first.
     */
    @Test
    void lookAlikeResponseAfterGoodIsRejected() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp genuineGood = OcspTestUtils.createOCSPResponse(subject, issuer, signer, signerKey,
                CertificateStatus.GOOD, thisUpdate, null);
        OCSPResp lookAlike = lookAlikeOf(genuineGood, thisUpdate);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        verifier.verifyValidityAndStatus(genuineGood, subject, issuer);

        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(lookAlike, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(INCORRECT_VALIDATION_INFO.code()));
    }

    /**
     * A response with the same encoded bytes as a genuine REVOKED response that already filled the cache,
     * but whose parsed object reports GOOD, is rejected on the cached REVOKED status.
     */
    @Test
    void cachedStatusNotOverriddenByLaterResponseObject() throws Exception {
        Date thisUpdate = Date.from(TimeUtils.now().plus(1, ChronoUnit.DAYS));
        OCSPResp genuineRevoked = OcspTestUtils.createOCSPResponse(subject, issuer, signer, signerKey,
                new RevokedStatus(new Date(), CRLReason.unspecified), thisUpdate, null);
        OCSPResp goodParse = OcspTestUtils.createOCSPResponse(subject, issuer, signer, signerKey,
                CertificateStatus.GOOD, thisUpdate, null);
        OCSPResp sameBytesDifferentParse = withResponseObjectFrom(genuineRevoked, goodParse);

        var verifier = ocspVerifierFactory.create(globalConfProvider, new OcspVerifierOptions(true));
        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(genuineRevoked, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(CERT_VALIDATION.code()));

        assertThatThrownBy(() -> verifier.verifyValidityAndStatus(sameBytesDifferentParse, subject, issuer))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(CERT_VALIDATION.code()));
    }

    private OCSPResp lookAlikeOf(OCSPResp genuineResponse, Date thisUpdate) throws Exception {
        OCSPResp lookAlike = withSameHashCode(
                OcspTestUtils.createOCSPResponse(subject, issuer, unauthorizedSigner, unauthorizedSignerKey,
                        CertificateStatus.GOOD, thisUpdate, null),
                genuineResponse.hashCode());
        assertThat(lookAlike.hashCode()).isEqualTo(genuineResponse.hashCode());
        return lookAlike;
    }

    private static OCSPResp withSameHashCode(OCSPResp response, int sameHashCode) throws IOException {
        return new SameHashCodeOcspResp(response, sameHashCode);
    }

    private static OCSPResp withResponseObjectFrom(OCSPResp encodedSource, OCSPResp responseObjectSource)
            throws IOException {
        return new SameEncodingDifferentParseOcspResp(encodedSource, responseObjectSource);
    }

    private static final class SameHashCodeOcspResp extends OCSPResp {
        private final int sameHashCode;

        private SameHashCodeOcspResp(OCSPResp delegate, int sameHashCode) throws IOException {
            super(delegate.getEncoded());
            this.sameHashCode = sameHashCode;
        }

        @Override
        public int hashCode() {
            return sameHashCode;
        }

        @Override
        public boolean equals(Object obj) {
            return super.equals(obj);
        }
    }

    private static final class SameEncodingDifferentParseOcspResp extends OCSPResp {
        private final OCSPResp responseObjectSource;

        private SameEncodingDifferentParseOcspResp(OCSPResp encodedSource, OCSPResp responseObjectSource)
                throws IOException {
            super(encodedSource.getEncoded());
            this.responseObjectSource = responseObjectSource;
        }

        @Override
        public Object getResponseObject() throws OCSPException {
            return responseObjectSource.getResponseObject();
        }
    }

    /**
     * Loads the test certificates.
     *
     * @throws Exception if an error occurs
     */
    @BeforeEach
    public void loadCerts() {
        globalConfProvider = new TestGlobalConf();

        if (issuer == null) {
            issuer = TestCertUtil.getCertChainCert("root_ca.p12");
            assertNotNull(issuer);

            signer = issuer;
            signerKey = TestCertUtil.getCertChainKey("root_ca.p12");
            assertNotNull(signerKey);
        }

        if (subject == null) {
            subject = TestCertUtil.getCertChainCert("user_0.p12");
            assertNotNull(subject);
        }

        if (anotherSubject == null) {
            anotherSubject = TestCertUtil.getCertChainCert("user_4.p12");
            assertNotNull(anotherSubject);
        }

        if (unauthorizedSigner == null) {
            unauthorizedSigner = TestCertUtil.getCa2TestOrg().certChain[0];
            assertNotNull(unauthorizedSigner);
            unauthorizedSignerKey = TestCertUtil.getCa2TestOrg().key;
            assertNotNull(unauthorizedSignerKey);
        }
    }

    private final class TestGlobalConf extends EmptyGlobalConf {

        @Override
        public boolean isOcspResponderCert(X509Certificate ca, X509Certificate ocspCert) {
            return false;
        }

        @Override
        public List<X509Certificate> getOcspResponderCertificates() {
            return Collections.singletonList(signer);
        }

        @Override
        public X509Certificate getCaCert(String instanceIdentifier, X509Certificate orgCert) {
            return TestCertUtil.getCaCert();
        }
    }
}
