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

import ee.ria.xroad.common.crypto.KeyManagers;
import ee.ria.xroad.common.crypto.identifier.KeyAlgorithm;
import ee.ria.xroad.common.crypto.identifier.SignAlgorithm;
import ee.ria.xroad.common.crypto.identifier.SignMechanism;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import iaik.pkcs.pkcs11.Token;
import iaik.pkcs.pkcs11.objects.PrivateKey;
import iaik.pkcs.pkcs11.objects.PublicKey;
import iaik.pkcs.pkcs11.objects.RSAPublicKey;
import iaik.pkcs.pkcs11.objects.X509PublicKeyCertificate;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.signer.api.dto.KeyInfo;
import org.niis.xroad.signer.api.dto.TokenInfo;
import org.niis.xroad.signer.core.config.SignerHwTokenAddonProperties;
import org.niis.xroad.signer.core.tokenmanager.CertManager;
import org.niis.xroad.signer.core.tokenmanager.KeyManager;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenManager;
import org.niis.xroad.signer.core.tokenmanager.module.PrivKeyAttributes;
import org.niis.xroad.signer.core.tokenmanager.module.PubKeyAttributes;
import org.niis.xroad.signer.core.tokenmanager.token.helper.KeyPairHelpers;
import org.niis.xroad.signer.core.tokenmanager.token.helper.RsaKeyPairHelper;
import org.niis.xroad.signer.core.tokenpinstore.TokenPinStoreProvider;
import org.niis.xroad.signer.proto.ActivateTokenReq;
import org.niis.xroad.signer.proto.Algorithm;
import org.niis.xroad.signer.proto.GenerateKeyReq;
import org.niis.xroad.signer.protocol.dto.KeyInfoProto;
import org.slf4j.LoggerFactory;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.ACCESS_DENIED;
import static org.niis.xroad.common.core.exception.ErrorCode.KEY_NOT_FOUND;
import static org.niis.xroad.common.core.exception.ErrorCode.LOGIN_FAILED;
import static org.niis.xroad.common.properties.NodeProperties.NODE_TYPE_ENV_VARIABLE;

@ExtendWith(SystemStubsExtension.class)
class HardwareTokenWorkerFactoryTest {

    private static final String TOKEN_ID = "token-id";
    private static final String KEY_ID = "key-id";
    private static final String SECONDARY_NODE = "secondary";
    private static final String PIN = "1234";
    private static final String UNKNOWN_KEY_ID = "01";
    private static final String KNOWN_KEY_ID = "02";
    private static final String PUBLIC_KEY = "public-key";
    private static final String LABEL_KEY_ID = "03";
    private static final String MATCHING_LABEL_KEY_ID = "04";
    private static final String DB_LABEL = "db-label";
    private static final String DEVICE_LABEL = "device-label";
    private static final Map<KeyAlgorithm, SignMechanism> RSA_SIGN_MECHANISMS = Map.of(KeyAlgorithm.RSA, SignMechanism.CKM_RSA_PKCS);

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    private final TokenManager tokenManager = mock(TokenManager.class);
    private final KeyManager keyManager = mock(KeyManager.class);
    private final CertManager certManager = mock(CertManager.class);
    private final TokenLookup tokenLookup = mock(TokenLookup.class);
    private final TokenInfo tokenInfo = mock(TokenInfo.class);
    private final TokenDefinition tokenDefinition = mock(TokenDefinition.class);
    private final SignerHwTokenAddonProperties addonProperties = mock(SignerHwTokenAddonProperties.class);
    private final KeyManagers keyManagers = mock(KeyManagers.class);
    private final KeyPairHelpers keyPairHelpers = mock(KeyPairHelpers.class);
    private final TokenPinStoreProvider tokenPinStoreProvider = mock(TokenPinStoreProvider.class);

    private final HardwareTokenWorkerFactory factory = new HardwareTokenWorkerFactory(
            addonProperties, certManager, tokenManager, keyManager, tokenLookup, keyManagers, keyPairHelpers);

    private HardwareTokenWorkerFactory.HardwareTokenWorker tokenWorker;

    @BeforeEach
    void beforeEach() {
        variables.remove(NODE_TYPE_ENV_VARIABLE);
        when(tokenInfo.getId()).thenReturn(TOKEN_ID);
        tokenWorker = factory.create(tokenInfo, tokenDefinition, tokenPinStoreProvider);
    }

    @Test
    void generateKeyOnSecondaryNodeIsRefusedBeforeTheDeviceIsUsed() {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var request = generateKeyRequest();

        assertWriteRefused(() -> tokenWorker.handleGenerateKey(request));

        verifyNoInteractions(keyManager, certManager, tokenLookup, tokenDefinition, keyPairHelpers, tokenManager);
    }

    @Test
    void deleteKeyOnSecondaryNodeIsRefusedBeforeTheDeviceIsUsed() {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);

        assertWriteRefused(() -> tokenWorker.handleDeleteKey(KEY_ID));

        verifyNoInteractions(keyManager, certManager, tokenLookup, tokenDefinition, keyPairHelpers, tokenManager);
    }

    @Test
    void generateKeyOnPrimaryNodeReachesTheDevice() {
        variables.set(NODE_TYPE_ENV_VARIABLE, "primary");
        var request = generateKeyRequest();

        assertThatThrownBy(() -> tokenWorker.handleGenerateKey(request))
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.isCausedBy(ACCESS_DENIED)).isFalse();
                    assertThat(e.getMessage()).contains("No active session");
                });

        verify(tokenDefinition).readOnly();
    }

    @Test
    void startOnlyLogsWhenLoadingPrivateKeysFailsAndTheTokenHasASigner() throws Exception {
        var token = mock(Token.class);
        var worker = workerWithFailingPrivateKeySearch(token);

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class)) {
            stubFailingPrivateKeySearch(sessions, tokenUtil, token);

            worker.start();

            tokenUtil.verify(() -> HardwareTokenUtil.findPrivateKeys(any(), any()));
            assertSignReachesTheSigner(worker);
        }

        verify(tokenManager).setTokenActive(TOKEN_ID, true);
    }

    @Test
    void failedActivationDeactivatesTheTokenAndLeavesItWithASigner() throws Exception {
        var token = mock(Token.class);
        var worker = workerWithFailingPrivateKeySearch(token);
        var request = activateRequest();

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class)) {
            stubFailingPrivateKeySearch(sessions, tokenUtil, token);

            assertThatThrownBy(() -> worker.handleActivateToken(request))
                    .isInstanceOfSatisfying(XrdRuntimeException.class,
                            e -> assertThat(e.getCode()).isEqualTo(LOGIN_FAILED.code()));

            tokenUtil.verify(() -> HardwareTokenUtil.findPrivateKeys(any(), any()));
            assertSignReachesTheSigner(worker);
        }

        verify(tokenManager).setTokenActive(TOKEN_ID, false);
    }

    @Test
    void secondLoginClosesThePreviousSigner() throws Exception {
        var token = mock(Token.class);
        var worker = workerWithFailingPrivateKeySearch(token);
        var firstSigner = mock(HardwareTokenSigner.class);
        var secondSigner = mock(HardwareTokenSigner.class);
        var signature = new byte[]{7};
        when(secondSigner.sign(eq(KEY_ID), eq(SignAlgorithm.SHA256_WITH_RSA), any())).thenReturn(signature);
        var request = activateRequest();
        var firstSignerClosed = new AtomicBoolean();
        var firstSignerClosedWhenSecondWasCreated = new AtomicBoolean();
        doAnswer(invocation -> {
            firstSignerClosed.set(true);
            return null;
        }).when(firstSigner).close();

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class);
             MockedStatic<HardwareTokenSigner> signers = mockStatic(HardwareTokenSigner.class)) {
            stubOpenSession(sessions, token);
            signers.when(() -> HardwareTokenSigner.create(any(), any(), any(), any(), any(), any()))
                    .thenReturn(firstSigner)
                    .thenAnswer(invocation -> {
                        firstSignerClosedWhenSecondWasCreated.set(firstSignerClosed.get());
                        return secondSigner;
                    });

            worker.start();
            verify(firstSigner, never()).close();

            worker.handleActivateToken(request);

            assertThat(firstSignerClosedWhenSecondWasCreated).isFalse();
            verify(firstSigner).close();
            verify(secondSigner, never()).close();
            assertThat(worker.sign(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, new byte[]{1})).isEqualTo(signature);
        }
    }

    @Test
    void failedSecondLoginLeavesThePreviousSignerOpenAndInUse() throws Exception {
        var token = mock(Token.class);
        var worker = workerWithFailingPrivateKeySearch(token);
        var firstSigner = mock(HardwareTokenSigner.class);
        var signature = new byte[]{7};
        when(firstSigner.sign(eq(KEY_ID), eq(SignAlgorithm.SHA256_WITH_RSA), any())).thenReturn(signature);
        var request = activateRequest();

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class);
             MockedStatic<HardwareTokenSigner> signers = mockStatic(HardwareTokenSigner.class)) {
            stubOpenSession(sessions, token);
            signers.when(() -> HardwareTokenSigner.create(any(), any(), any(), any(), any(), any()))
                    .thenReturn(firstSigner)
                    .thenThrow(XrdRuntimeException.systemInternalError("Failed to create the signer"));

            worker.start();

            assertThatThrownBy(() -> worker.handleActivateToken(request))
                    .isInstanceOfSatisfying(XrdRuntimeException.class,
                            e -> assertThat(e.getCode()).isEqualTo(LOGIN_FAILED.code()));

            verify(firstSigner, never()).close();
            assertThat(worker.sign(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, new byte[]{1})).isEqualTo(signature);
        }
    }

    @Test
    void secondaryNodeSkipsAddKeyForADeviceKeyWithNoRowAndStillProcessesTheOtherKeys() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var knownKey = keyInfo(KNOWN_KEY_ID, false, PUBLIC_KEY);
        when(tokenLookup.getKeyInfo(KNOWN_KEY_ID)).thenReturn(knownKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(knownKey));
        var certBytes = new byte[]{9};

        refreshWithDeviceKeys(List.of(publicKeyOnToken(UNKNOWN_KEY_ID), publicKeyOnToken(KNOWN_KEY_ID)),
                List.of(certificateOnToken(KNOWN_KEY_ID, certBytes)));

        verify(keyManager, never()).addKey(any(), any(), any(), any(SignMechanism.class), any(), any());
        verify(keyManager).setKeyAvailable(KNOWN_KEY_ID, true);
        verify(certManager).addTransientCert(KNOWN_KEY_ID, certBytes);
    }

    @Test
    void primaryNodeAddsADeviceKeyWithNoRow() throws Exception {
        var createdKey = keyInfo(UNKNOWN_KEY_ID, true, PUBLIC_KEY);
        when(tokenLookup.getKeyInfo(UNKNOWN_KEY_ID)).thenReturn(null, createdKey);

        refreshWithDeviceKeys(List.of(publicKeyOnToken(UNKNOWN_KEY_ID)), List.of());

        verify(keyManager).addKey(TOKEN_ID, UNKNOWN_KEY_ID, null, SignMechanism.CKM_RSA_PKCS, null, null);
        verify(keyManager).setKeyAvailable(UNKNOWN_KEY_ID, true);
    }

    @Test
    void knownUnavailableKeyFoundOnTheTokenBecomesAvailableWithoutOtherWrites() throws Exception {
        var knownKey = keyInfo(KNOWN_KEY_ID, false, PUBLIC_KEY);
        when(tokenLookup.getKeyInfo(KNOWN_KEY_ID)).thenReturn(knownKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(knownKey));

        refreshWithDeviceKeys(List.of(publicKeyOnToken(KNOWN_KEY_ID)), List.of());

        verify(keyManager).setKeyAvailable(KNOWN_KEY_ID, true);
        verify(keyManager, never()).addKey(any(), any(), any(), any(SignMechanism.class), any(), any());
        verify(keyManager, never()).setKeyLabel(any(), any());
        verify(keyManager, never()).setPublicKey(any(), any());
    }

    @Test
    void knownKeyMissingFromTheTokenStaysUnavailable() throws Exception {
        var knownKey = keyInfo(KNOWN_KEY_ID, false, PUBLIC_KEY);
        when(tokenLookup.getKeyInfo(KNOWN_KEY_ID)).thenReturn(knownKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(knownKey));

        refreshWithDeviceKeys(List.of(), List.of());

        verify(keyManager, never()).setKeyAvailable(any(), anyBoolean());
    }

    @Test
    void secondaryNodeDoesNotWriteThePublicKeyOfAKnownKey() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var keyWithoutPublicKey = keyInfo(KNOWN_KEY_ID, true, null);
        when(tokenLookup.getKeyInfo(KNOWN_KEY_ID)).thenReturn(keyWithoutPublicKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(keyWithoutPublicKey));
        var rsaKeyPairHelper = mock(RsaKeyPairHelper.class);
        when(rsaKeyPairHelper.generateX509PublicKey(any())).thenReturn(new byte[]{5});
        when(keyPairHelpers.of(KeyAlgorithm.RSA)).thenReturn(rsaKeyPairHelper);

        refreshWithDeviceKeys(List.of(publicKeyOnToken(KNOWN_KEY_ID)), List.of());

        verify(keyManager, never()).setPublicKey(any(), any());
    }

    @Test
    void secondaryNodeSkipsAddKeyForAPrivateKeyWithNoRowDuringLogin() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var knownKey = keyInfo(KNOWN_KEY_ID, false, PUBLIC_KEY);
        when(tokenLookup.getKeyInfo(KNOWN_KEY_ID)).thenReturn(knownKey);

        loginWithDeviceKeys(List.of(privateKeyOnToken(UNKNOWN_KEY_ID), privateKeyOnToken(KNOWN_KEY_ID)));

        verify(keyManager, never()).addKey(any(), any(), any(), any(SignMechanism.class), any(), any());
        verify(keyManager, never()).setKeyAvailable(eq(UNKNOWN_KEY_ID), anyBoolean());
        verify(keyManager).setKeyAvailable(KNOWN_KEY_ID, true);
    }

    @Test
    void primaryNodeAddsAPrivateKeyWithNoRowDuringLogin() throws Exception {
        loginWithDeviceKeys(List.of(privateKeyOnToken(UNKNOWN_KEY_ID)));

        verify(keyManager).addKey(TOKEN_ID, UNKNOWN_KEY_ID, null, SignMechanism.CKM_RSA_PKCS, null, null);
        verify(keyManager).setKeyAvailable(UNKNOWN_KEY_ID, true);
    }

    @Test
    void primaryNodeDoesNotWriteTheLabelOfAKeyWhenTheDeviceLabelMatches() throws Exception {
        var knownKey = keyInfoWithLabel(LABEL_KEY_ID, DB_LABEL);
        when(tokenLookup.getKeyInfo(LABEL_KEY_ID)).thenReturn(knownKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(knownKey));

        refreshWithDeviceKeys(List.of(publicKeyOnToken(LABEL_KEY_ID, DB_LABEL)), List.of());

        verify(keyManager, never()).setKeyLabel(any(), any());
    }

    @Test
    void primaryNodeWritesTheLabelOfAKeyWhenTheDeviceLabelDiffers() throws Exception {
        var knownKey = keyInfoWithLabel(LABEL_KEY_ID, DB_LABEL);
        when(tokenLookup.getKeyInfo(LABEL_KEY_ID)).thenReturn(knownKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(knownKey));

        refreshWithDeviceKeys(List.of(publicKeyOnToken(LABEL_KEY_ID, DEVICE_LABEL)), List.of());

        verify(keyManager).setKeyLabel(LABEL_KEY_ID, DEVICE_LABEL);
    }

    @Test
    void secondaryNodeDoesNotWarnAboutTheLabelOfAKeyWhenTheDeviceLabelMatches() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var knownKey = keyInfoWithLabel(MATCHING_LABEL_KEY_ID, DB_LABEL);
        when(tokenLookup.getKeyInfo(MATCHING_LABEL_KEY_ID)).thenReturn(knownKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(knownKey));

        var skipWarnings = refreshAndCollectSetKeyLabelSkipWarnings(MATCHING_LABEL_KEY_ID,
                List.of(publicKeyOnToken(MATCHING_LABEL_KEY_ID, DB_LABEL)));

        assertThat(skipWarnings).isEmpty();
        verify(keyManager, never()).setKeyLabel(any(), any());
    }

    @Test
    void secondaryNodeWarnsAndDoesNotWriteTheLabelOfAKeyWhenTheDeviceLabelDiffers() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY_NODE);
        var knownKey = keyInfoWithLabel(LABEL_KEY_ID, DB_LABEL);
        when(tokenLookup.getKeyInfo(LABEL_KEY_ID)).thenReturn(knownKey);
        when(tokenLookup.listKeys(TOKEN_ID)).thenReturn(List.of(knownKey));

        var skipWarnings = refreshAndCollectSetKeyLabelSkipWarnings(LABEL_KEY_ID,
                List.of(publicKeyOnToken(LABEL_KEY_ID, DEVICE_LABEL)));

        assertThat(skipWarnings).hasSize(1);
        verify(keyManager, never()).setKeyLabel(any(), any());
    }

    private List<String> refreshAndCollectSetKeyLabelSkipWarnings(String keyId, List<PublicKey> publicKeys) throws Exception {
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        var logger = (Logger) LoggerFactory.getLogger(AbstractTokenWorker.class);
        var originalLevel = logger.getLevel();
        logger.setLevel(Level.WARN);
        logger.addAppender(appender);
        try {
            refreshWithDeviceKeys(publicKeys, List.of());
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(originalLevel);
        }

        return appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .filter(message -> message.contains("setKeyLabel") && message.contains("'" + keyId + "'"))
                .toList();
    }

    private void refreshWithDeviceKeys(List<PublicKey> publicKeys, List<X509PublicKeyCertificate> certificates) throws Exception {
        var token = mock(Token.class);
        var worker = factory.create(tokenInfo, hardwareTokenDefinition(token, RSA_SIGN_MECHANISMS), tokenPinStoreProvider);
        when(tokenLookup.isTokenAvailable(TOKEN_ID)).thenReturn(true);

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class)) {
            stubOpenSession(sessions, token);
            tokenUtil.when(() -> HardwareTokenUtil.findPublicKeys(any(), any())).thenReturn(publicKeys);
            tokenUtil.when(() -> HardwareTokenUtil.findPublicKeyCertificates(any())).thenReturn(certificates);
            tokenUtil.when(() -> HardwareTokenUtil.findPublicKey(any(), any(), any())).thenReturn(new RSAPublicKey());

            worker.start();
            worker.refresh();
        }
    }

    private void loginWithDeviceKeys(List<PrivateKey> privateKeys) throws Exception {
        var token = mock(Token.class);
        var worker = factory.create(tokenInfo, hardwareTokenDefinition(token, RSA_SIGN_MECHANISMS), tokenPinStoreProvider);
        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of(PIN.toCharArray()));

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class)) {
            stubOpenSession(sessions, token);
            tokenUtil.when(() -> HardwareTokenUtil.findPrivateKeys(any(), any())).thenReturn(privateKeys);

            worker.start();
        }
    }

    private static void stubOpenSession(MockedStatic<ManagedPKCS11Session> sessions, Token token) throws Exception {
        var managedSession = mock(ManagedPKCS11Session.class);
        when(managedSession.login(any())).thenReturn(true);

        sessions.when(() -> ManagedPKCS11Session.openSession(token, TOKEN_ID)).thenReturn(managedSession);
    }

    private static KeyInfo keyInfo(String keyId, boolean available, String publicKey) {
        var keyInfo = mock(KeyInfo.class);
        when(keyInfo.getId()).thenReturn(keyId);
        when(keyInfo.isAvailable()).thenReturn(available);
        when(keyInfo.getPublicKey()).thenReturn(publicKey);

        return keyInfo;
    }

    private static KeyInfo keyInfoWithLabel(String keyId, String label) {
        return new KeyInfo(KeyInfoProto.newBuilder()
                .setId(keyId)
                .setAvailable(true)
                .setPublicKey(PUBLIC_KEY)
                .setLabel(label)
                .build());
    }

    private static PublicKey publicKeyOnToken(String keyId) {
        var key = new PublicKey();
        key.getId().setByteArrayValue(HexFormat.of().parseHex(keyId));

        return key;
    }

    private static PublicKey publicKeyOnToken(String keyId, String label) {
        var key = publicKeyOnToken(keyId);
        key.getLabel().setCharArrayValue(label.toCharArray());

        return key;
    }

    private static PrivateKey privateKeyOnToken(String keyId) {
        var key = new PrivateKey();
        key.getId().setByteArrayValue(HexFormat.of().parseHex(keyId));

        return key;
    }

    private static X509PublicKeyCertificate certificateOnToken(String keyId, byte[] certBytes) {
        var certificate = new X509PublicKeyCertificate();
        certificate.getId().setByteArrayValue(HexFormat.of().parseHex(keyId));
        certificate.getValue().setByteArrayValue(certBytes);

        return certificate;
    }

    private static ActivateTokenReq activateRequest() {
        return ActivateTokenReq.newBuilder().setTokenId(TOKEN_ID).setActivate(true).build();
    }

    private HardwareTokenWorkerFactory.HardwareTokenWorker workerWithFailingPrivateKeySearch(Token token) {
        when(tokenPinStoreProvider.getPin(TOKEN_ID)).thenReturn(Optional.of(PIN.toCharArray()));
        when(tokenLookup.isKeyAvailable(KEY_ID)).thenReturn(true);

        return factory.create(tokenInfo, hardwareTokenDefinition(token), tokenPinStoreProvider);
    }

    private static void stubFailingPrivateKeySearch(MockedStatic<ManagedPKCS11Session> sessions,
                                                    MockedStatic<HardwareTokenUtil> tokenUtil, Token token) throws Exception {
        var managedSession = mock(ManagedPKCS11Session.class);
        when(managedSession.login(any())).thenReturn(true);

        sessions.when(() -> ManagedPKCS11Session.openSession(token, TOKEN_ID)).thenReturn(managedSession);
        tokenUtil.when(() -> HardwareTokenUtil.findPrivateKeys(any(), any()))
                .thenThrow(XrdRuntimeException.systemInternalError("Failed to find objects on token"));
    }

    private static void assertSignReachesTheSigner(HardwareTokenWorkerFactory.HardwareTokenWorker worker) {
        assertThatThrownBy(() -> worker.sign(KEY_ID, SignAlgorithm.SHA256_WITH_RSA, new byte[]{1}))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getCode()).isEqualTo(KEY_NOT_FOUND.code()));
    }

    private static HardwareTokenDefinition hardwareTokenDefinition(Token token) {
        return hardwareTokenDefinition(token, Map.of());
    }

    private static HardwareTokenDefinition hardwareTokenDefinition(Token token, Map<KeyAlgorithm, SignMechanism> signMechanisms) {
        return new HardwareTokenDefinition("module", "format", token, false, 0, "serial", "label",
                false, false, signMechanisms, new PrivKeyAttributes(), new PubKeyAttributes());
    }

    private static void assertWriteRefused(ThrowableAssert.ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isExactlyInstanceOf(XrdRuntimeException.class)
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getCode()).isEqualTo(ACCESS_DENIED.code()));
    }

    private static GenerateKeyReq generateKeyRequest() {
        return GenerateKeyReq.newBuilder()
                .setTokenId(TOKEN_ID)
                .setKeyLabel("keyLabel")
                .setAlgorithm(Algorithm.RSA)
                .build();
    }
}
