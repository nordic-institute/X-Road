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
import ee.ria.xroad.common.crypto.identifier.SignAlgorithm;

import iaik.pkcs.pkcs11.Token;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.signer.api.dto.TokenInfo;
import org.niis.xroad.signer.core.config.SignerHwTokenAddonProperties;
import org.niis.xroad.signer.core.tokenmanager.CertManager;
import org.niis.xroad.signer.core.tokenmanager.KeyManager;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenManager;
import org.niis.xroad.signer.core.tokenmanager.module.PrivKeyAttributes;
import org.niis.xroad.signer.core.tokenmanager.module.PubKeyAttributes;
import org.niis.xroad.signer.core.tokenmanager.token.helper.KeyPairHelpers;
import org.niis.xroad.signer.core.tokenpinstore.TokenPinStoreProvider;
import org.niis.xroad.signer.proto.ActivateTokenReq;
import org.niis.xroad.signer.proto.Algorithm;
import org.niis.xroad.signer.proto.GenerateKeyReq;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.ACCESS_DENIED;
import static org.niis.xroad.common.properties.NodeProperties.NODE_TYPE_ENV_VARIABLE;

@ExtendWith(SystemStubsExtension.class)
class HardwareTokenWorkerFactoryTest {

    private static final String TOKEN_ID = "token-id";
    private static final String KEY_ID = "key-id";
    private static final String SECONDARY_NODE = "secondary";
    private static final String PIN = "1234";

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

            assertSignReachesTheSigner(worker);
        }

        verify(tokenManager).setTokenActive(TOKEN_ID, true);
    }

    @Test
    void activationFailsAndDeactivatesTheTokenWhenLoadingPrivateKeysFails() throws Exception {
        var token = mock(Token.class);
        var worker = workerWithFailingPrivateKeySearch(token);
        var request = activateRequest();

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class)) {
            stubFailingPrivateKeySearch(sessions, tokenUtil, token);

            assertThatThrownBy(() -> worker.handleActivateToken(request))
                    .isInstanceOf(XrdRuntimeException.class);
        }

        verify(tokenManager).setTokenActive(TOKEN_ID, false);
    }

    @Test
    void failedActivationLeavesTheTokenWithASigner() throws Exception {
        var token = mock(Token.class);
        var worker = workerWithFailingPrivateKeySearch(token);
        var request = activateRequest();

        try (MockedStatic<ManagedPKCS11Session> sessions = mockStatic(ManagedPKCS11Session.class);
             MockedStatic<HardwareTokenUtil> tokenUtil = mockStatic(HardwareTokenUtil.class)) {
            stubFailingPrivateKeySearch(sessions, tokenUtil, token);

            assertThatThrownBy(() -> worker.handleActivateToken(request))
                    .isInstanceOf(XrdRuntimeException.class);

            assertSignReachesTheSigner(worker);
        }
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
                        e -> assertThat(e.getMessage()).contains("not found on token"));
    }

    private static HardwareTokenDefinition hardwareTokenDefinition(Token token) {
        return new HardwareTokenDefinition("module", "format", token, false, 0, "serial", "label",
                false, false, Map.of(), new PrivKeyAttributes(), new PubKeyAttributes());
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
