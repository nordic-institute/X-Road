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

package org.niis.xroad.signer.core.tokenmanager.token;

import ee.ria.xroad.common.TestCertUtil;
import ee.ria.xroad.common.crypto.KeyManagers;
import ee.ria.xroad.common.crypto.identifier.KeyAlgorithm;
import ee.ria.xroad.common.crypto.identifier.SignAlgorithm;

import org.apache.commons.io.IOUtils;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.signer.api.dto.CertificateInfo;
import org.niis.xroad.signer.api.dto.KeyInfo;
import org.niis.xroad.signer.api.dto.TokenInfo;
import org.niis.xroad.signer.common.softtoken.SignatureGenerator;
import org.niis.xroad.signer.core.config.SignerProperties;
import org.niis.xroad.signer.core.tokenmanager.CertManager;
import org.niis.xroad.signer.core.tokenmanager.KeyManager;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenManager;
import org.niis.xroad.signer.core.tokenmanager.TokenPinManager;
import org.niis.xroad.signer.core.tokenmanager.TokenRegistry;
import org.niis.xroad.signer.core.tokenpinstore.TokenPinStoreProvider;
import org.niis.xroad.signer.proto.Algorithm;
import org.niis.xroad.signer.proto.GenerateKeyReq;
import org.niis.xroad.signer.protocol.dto.TokenStatusInfo;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ee.ria.xroad.common.crypto.identifier.SignMechanism.CKM_RSA_PKCS;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.ACCESS_DENIED;
import static org.niis.xroad.common.core.exception.ErrorCode.TOKEN_PIN_POLICY_FAILURE;
import static org.niis.xroad.common.properties.NodeProperties.NODE_TYPE_ENV_VARIABLE;

@ExtendWith(SystemStubsExtension.class)
class SoftwareTokenWorkerFactoryTest {

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    private final SignerProperties signerProperties = mock(SignerProperties.class);
    private final TokenManager tokenManager = mock(TokenManager.class);
    private final KeyManager keyManager = mock(KeyManager.class);
    private final CertManager certManager = mock(CertManager.class);
    private final TokenLookup tokenLookup = mock(TokenLookup.class);
    private final TokenPinManager pinManager = mock(TokenPinManager.class);
    private final TokenRegistry tokenRegistry = mock(TokenRegistry.class);
    private final TokenInfo tokenInfo = mock(TokenInfo.class);
    private final KeyManagers keyManagers = new KeyManagers(2048, "secp256r1");
    private final SignatureGenerator signatureGenerator = new SignatureGenerator(keyManagers);
    private final TokenPinStoreProvider tokenPinStoreProvider = mock(TokenPinStoreProvider.class);

    private final SoftwareTokenWorkerFactory factory = new SoftwareTokenWorkerFactory(signerProperties, tokenManager, keyManager,
            certManager, tokenLookup, pinManager, tokenRegistry, keyManagers, signatureGenerator, tokenPinStoreProvider);

    private static final String TOKEN_ID = "token-id";
    private static final String KEY_ID = "key-id";
    private static final String DUMMY_CERT_ID = "dummyCertId";
    private static final String SECONDARY_NODE = "secondary";
    private final TokenDefinition tokenDefinition = new SoftwareTokenDefinition(Map.of(KeyAlgorithm.RSA, CKM_RSA_PKCS));
    private SoftwareTokenWorkerFactory.SoftwareTokenWorker tokenWorker;

    @BeforeEach
    void beforeEach() {
        variables.remove(NODE_TYPE_ENV_VARIABLE);
        when(tokenInfo.getId()).thenReturn(TOKEN_ID);
        tokenWorker = factory.create(tokenInfo, tokenDefinition);
    }

    @Test
    void testRefresh() throws Exception {
        when(pinManager.tokenHasPin(TOKEN_ID)).thenReturn(true);
        when(pinManager.verifyTokenPin(TOKEN_ID, "Secret1234".toCharArray())).thenReturn(true);
        var keyInfoMock = mock(KeyInfo.class);
        when(keyInfoMock.getId()).thenReturn(KEY_ID);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(keyInfoMock));
        when(tokenLookup.getSoftwareTokenKeyStore(KEY_ID)).thenReturn(Optional.of(
                IOUtils.toByteArray(getClass().getResourceAsStream("/keystore.p12"))));

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of("Secret1234".toCharArray()));
        tokenWorker.refresh();

        verify(tokenManager, times(2)).setTokenActive(TOKEN_ID, true);
        verify(tokenManager).setTokenStatus(TOKEN_ID, TokenStatusInfo.OK);
        verify(tokenRegistry).refresh();
        verify(keyManager).setKeyAvailable(KEY_ID, true);
    }

    @Test
    void testRefreshNoPinHashInToken() {
        when(pinManager.tokenHasPin(TOKEN_ID)).thenReturn(false);

        tokenWorker.refresh();

        verify(tokenManager).setTokenStatus(TOKEN_ID, TokenStatusInfo.NOT_INITIALIZED);
        verify(tokenManager).setTokenActive(TOKEN_ID, false);
        verify(tokenRegistry).refresh();
        verifyNoInteractions(keyManager);
    }

    @Test
    void testRefreshNoPinInTokenPinStoreProvider() {
        when(pinManager.tokenHasPin(TOKEN_ID)).thenReturn(true);

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of(new char[0]));
        tokenWorker.refresh();

        verify(tokenManager).setTokenActive(TOKEN_ID, false);
        verify(tokenRegistry).refresh();
        verifyNoInteractions(keyManager);
    }

    @Test
    void testHandleGenerateKey() {
        var genKeyReq = GenerateKeyReq.newBuilder()
                .setTokenId(TOKEN_ID)
                .setKeyLabel("keyLabel")
                .setAlgorithm(Algorithm.RSA)
                .build();

        when(tokenLookup.isTokenActive(TOKEN_ID)).thenReturn(true);

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of("pin".toCharArray()));
        tokenWorker.handleGenerateKey(genKeyReq);

        verify(keyManager).addKey(eq(TOKEN_ID), isA(String.class), any(), any(), eq(CKM_RSA_PKCS), eq("keyLabel"), eq("keyLabel"));
        verify(keyManager).setKeyAvailable(isA(String.class), eq(true));
        verify(tokenLookup).findKeyInfo(isA(String.class));
    }

    @Test
    void testInitializeToken() {
        when(signerProperties.enforceTokenPinPolicy()).thenReturn(false);

        tokenWorker.initializeToken(new char[]{'p', 'i', 'n'});

        verify(pinManager).setTokenPin(TOKEN_ID, new char[]{'p', 'i', 'n'});
        verify(tokenManager).enableToken(tokenDefinition);
        verify(tokenManager).setTokenStatus(TOKEN_ID, TokenStatusInfo.OK);
    }

    @Test
    void testInitializeTokenPolicyFail() {
        when(signerProperties.enforceTokenPinPolicy()).thenReturn(true);

        var thrown = assertThrows(XrdRuntimeException.class, () -> tokenWorker.initializeToken(new char[]{'p', 'i', 'n'}));
        assertEquals("Token PIN does not meet complexity requirements", thrown.getDetails());
        assertEquals(TOKEN_PIN_POLICY_FAILURE.code(), thrown.getErrorCode());

        verifyNoInteractions(pinManager, tokenManager);
    }

    @Test
    void testHandleUpdateTokenPin() {
        char[] oldPIN = "oldPin".toCharArray();
        char[] newPIN = "newPin".toCharArray();

        when(pinManager.verifyTokenPin(TOKEN_ID, oldPIN)).thenReturn(true);

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of(oldPIN));

        tokenWorker.handleUpdateTokenPin("oldPin".toCharArray(), newPIN);

        verify(tokenPinStoreProvider).clearPin(TOKEN_ID);
        verify(tokenManager).setTokenActive(TOKEN_ID, false);
        verify(pinManager).updateTokenPin(TOKEN_ID, oldPIN, newPIN);
    }

    @Test
    void testHandleUpdateTokenPinIncorrectOldPin() {
        char[] oldPIN = "oldPin".toCharArray();

        when(pinManager.verifyTokenPin(TOKEN_ID, oldPIN)).thenReturn(false);

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of(oldPIN));

        var thrown = assertThrows(XrdRuntimeException.class,
                () -> tokenWorker.handleUpdateTokenPin("oldPin".toCharArray(), new char[0]));

        assertEquals("PIN incorrect", thrown.getDetails());

        verify(tokenManager).setTokenStatus(TOKEN_ID, TokenStatusInfo.USER_PIN_INCORRECT);
    }

    @Test
    void testHandleUpdateTokenPinNoLogoutWhenUpdateFails() {
        char[] oldPIN = "oldPin".toCharArray();
        char[] newPIN = "newPin".toCharArray();

        when(pinManager.verifyTokenPin(TOKEN_ID, oldPIN)).thenReturn(true);
        doThrow(XrdRuntimeException.systemInternalError("fail")).when(pinManager).updateTokenPin(TOKEN_ID, oldPIN, newPIN);

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of(oldPIN));

        assertThrows(XrdRuntimeException.class, () -> tokenWorker.handleUpdateTokenPin("oldPin".toCharArray(), newPIN));

        verify(tokenPinStoreProvider, never()).clearPin(TOKEN_ID);
        verify(tokenManager, never()).setTokenActive(TOKEN_ID, false);
    }

    @Test
    void testIsSoftwareToken() {
        boolean isSoftwareToken = tokenWorker.isSoftwareToken();

        assertTrue(isSoftwareToken);
    }

    @Test
    void testDeleteKey() {
        tokenWorker.deleteKey("dummyKey");

        verifyNoInteractions(tokenManager, keyManager, certManager, tokenLookup, pinManager, tokenRegistry);
    }

    @Test
    void testDeleteCert() {
        tokenWorker.deleteCert(DUMMY_CERT_ID);

        verify(certManager).removeCert(DUMMY_CERT_ID);
    }

    @Test
    void testHandleGenerateKeyOnSecondaryNodeIsRefused() {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var genKeyReq = GenerateKeyReq.newBuilder()
                .setTokenId(TOKEN_ID)
                .setKeyLabel("keyLabel")
                .setAlgorithm(Algorithm.RSA)
                .build();

        assertWriteRefused(() -> tokenWorker.handleGenerateKey(genKeyReq));

        verifyNoInteractions(keyManager, certManager, tokenLookup, pinManager, tokenRegistry);
        verify(tokenManager, never()).setTokenActive(any(), anyBoolean());
    }

    @Test
    void testHandleDeleteKeyOnSecondaryNodeIsRefused() {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);

        assertWriteRefused(() -> tokenWorker.handleDeleteKey(KEY_ID));

        verifyNoInteractions(keyManager, certManager, tokenLookup, pinManager, tokenRegistry);
    }

    @Test
    void testHandleDeleteCertOnSecondaryNodeIsRefused() {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);

        assertWriteRefused(() -> tokenWorker.handleDeleteCert(DUMMY_CERT_ID));

        verifyNoInteractions(keyManager, certManager, tokenLookup, pinManager, tokenRegistry);
    }

    @Test
    void testInitializeTokenOnSecondaryNodeIsRefused() {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var pin = "Secret1234".toCharArray();

        assertWriteRefused(() -> tokenWorker.initializeToken(pin));

        verifyNoInteractions(pinManager, tokenManager);
    }

    @Test
    void testHandleUpdateTokenPinOnSecondaryNodeIsRefused() {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var wrongOldPin = "wrongPin".toCharArray();
        var newPin = "newPin".toCharArray();

        assertWriteRefused(() -> tokenWorker.handleUpdateTokenPin(wrongOldPin, newPin));

        verifyNoInteractions(pinManager, tokenManager);
    }

    @Test
    void testHandleDeleteCertOnPrimaryNodeRemovesCert() {
        variables.set(NODE_TYPE_ENV_VARIABLE, "primary");

        tokenWorker.handleDeleteCert(DUMMY_CERT_ID);

        verify(certManager).removeCert(DUMMY_CERT_ID);
    }

    private static void assertWriteRefused(ThrowableAssert.ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isExactlyInstanceOf(XrdRuntimeException.class)
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertEquals(ACCESS_DENIED.code(), e.getCode()));
    }

    @Test
    void testSign() throws Exception {
        when(tokenLookup.isTokenActive(TOKEN_ID)).thenReturn(true);
        when(tokenLookup.isKeyAvailable(KEY_ID)).thenReturn(true);
        when(tokenLookup.getSoftwareTokenKeyStore(KEY_ID)).thenReturn(Optional.of(
                IOUtils.toByteArray(getClass().getResourceAsStream("/keystore.p12"))));

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of("Secret1234".toCharArray()));

        var signature = tokenWorker.sign(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, new byte[]{1, 2, 3});
        assertNotNull(signature);
    }

    @Test
    void testSignTokenNotActive() {
        when(tokenLookup.isTokenActive(TOKEN_ID)).thenReturn(false);

        var thrown = assertThrows(XrdRuntimeException.class,
                () -> tokenWorker.sign(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, new byte[]{1, 2, 3}));
        assertEquals("Token 'token-id' not active", thrown.getDetails());
    }

    @Test
    void testSignKeyNotAvailable() {
        when(tokenLookup.isTokenActive(TOKEN_ID)).thenReturn(true);
        when(tokenLookup.isKeyAvailable(KEY_ID)).thenReturn(false);

        var thrown = assertThrows(XrdRuntimeException.class,
                () -> tokenWorker.sign(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, new byte[]{1, 2, 3}));
        assertEquals("Key 'key-id' not available", thrown.getDetails());
    }

    @Test
    void testSigKeyNotFound() {
        when(tokenLookup.isTokenActive(TOKEN_ID)).thenReturn(true);
        when(tokenLookup.isKeyAvailable(KEY_ID)).thenReturn(true);
        when(tokenLookup.getSoftwareTokenKeyStore(KEY_ID)).thenReturn(Optional.empty());

        var thrown = assertThrows(XrdRuntimeException.class,
                () -> tokenWorker.sign(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, new byte[]{1, 2, 3}));
        assertEquals("Key 'key-id' not found", thrown.getDetails());
    }

    @Test
    void testSignCertificate() throws Exception {
        when(tokenLookup.isTokenActive(TOKEN_ID)).thenReturn(true);
        when(tokenLookup.isKeyAvailable(KEY_ID)).thenReturn(true);

        var keyInfoMock = mock(KeyInfo.class);
        var certInfoMock = mock(CertificateInfo.class);
        when(certInfoMock.getCertificateBytes()).thenReturn(TestCertUtil.getCaCert().getEncoded());
        when(keyInfoMock.getCerts()).thenReturn(List.of(certInfoMock));

        when(tokenLookup.getKeyInfo(KEY_ID)).thenReturn(keyInfoMock);
        when(tokenLookup.getSoftwareTokenKeyStore(KEY_ID)).thenReturn(
                Optional.of(IOUtils.toByteArray(getClass().getResourceAsStream("/keystore.p12"))));

        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of("Secret1234".toCharArray()));

        var result = tokenWorker.signCertificate(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, "CN=Test",
                TestCertUtil.getCaCert().getPublicKey());
        assertNotNull(result);
    }

}
