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

package org.niis.xroad.signer.core.tokenmanager.module;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.niis.xroad.signer.core.certmanager.OcspCacheManager;
import org.niis.xroad.signer.core.config.SignerHwTokenAddonProperties;
import org.niis.xroad.signer.core.config.SignerProperties;
import org.niis.xroad.signer.core.mapper.CertRequestInfoProtoMapper;
import org.niis.xroad.signer.core.mapper.CertificateInfoProtoMapper;
import org.niis.xroad.signer.core.mapper.KeyInfoProtoMapper;
import org.niis.xroad.signer.core.mapper.TokenInfoProtoMapper;
import org.niis.xroad.signer.core.model.BasicTokenInfo;
import org.niis.xroad.signer.core.model.SoftwareTokenData;
import org.niis.xroad.signer.core.service.TokenReadService;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenManager;
import org.niis.xroad.signer.core.tokenmanager.TokenRegistry;
import org.niis.xroad.signer.core.tokenmanager.TokenRegistryLoader;
import org.niis.xroad.signer.core.tokenmanager.token.SoftwareTokenDefinition;
import org.niis.xroad.signer.core.tokenmanager.token.SoftwareTokenWorkerFactory;
import org.niis.xroad.signer.core.tokenpinstore.AutoLoginService;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.properties.NodeProperties.NODE_TYPE_ENV_VARIABLE;

@ExtendWith(SystemStubsExtension.class)
class SecondaryTokenRegistryReloadTest {

    private static final String SOFTWARE_TOKEN_ID = SoftwareTokenDefinition.ID;

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    private final TokenReadService tokenReadService = mock(TokenReadService.class);
    private final TokenManager tokenManager = mock(TokenManager.class);
    private final SoftwareTokenWorkerFactory softwareTokenWorkerFactory = mock(SoftwareTokenWorkerFactory.class);
    private final ModuleConf moduleConf = mock(ModuleConf.class);

    private final SoftwareModuleType softwareModuleType = new SoftwareModuleType();

    private ModuleManager moduleManager;

    @BeforeEach
    void setUp() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, "secondary");
        when(tokenReadService.loadAllTokens()).thenReturn(loadedTokens(Set.of()));

        var ocspCacheManager = mock(OcspCacheManager.class);
        var keyInfoProtoMapper = mock(KeyInfoProtoMapper.class);
        var certificateInfoProtoMapper = mock(CertificateInfoProtoMapper.class);
        var registry = new TokenRegistry(new TokenRegistryLoader(tokenReadService, ocspCacheManager));
        registry.init();
        var tokenLookup = new TokenLookup(registry, new TokenInfoProtoMapper(keyInfoProtoMapper), keyInfoProtoMapper,
                certificateInfoProtoMapper, new CertRequestInfoProtoMapper());

        var signerProperties = mock(SignerProperties.class);
        when(signerProperties.softTokenEcSignMechanism()).thenReturn("CKM_ECDSA");
        when(signerProperties.softTokenRsaSignMechanism()).thenReturn("CKM_RSA_PKCS");
        var softwareModuleWorkerFactory = new SoftwareModuleWorkerFactory(
                softwareTokenWorkerFactory, signerProperties, tokenManager, tokenLookup);

        when(moduleConf.hasChanged()).thenReturn(true, false);
        when(moduleConf.getModules()).thenReturn(Set.of(softwareModuleType));

        var hardwareModuleWorkerFactory = mock(HardwareModuleWorkerFactory.class);
        var hwTokenAddonProperties = mock(SignerHwTokenAddonProperties.class);
        var autoLoginService = mock(AutoLoginService.class);
        moduleManager = new ModuleManager(softwareModuleWorkerFactory, hardwareModuleWorkerFactory,
                hwTokenAddonProperties, moduleConf, autoLoginService, registry);
    }

    @Test
    void secondaryPicksUpTokenRowSavedAfterStartOnItsNextRefresh() throws Exception {
        moduleManager.refresh();

        verify(softwareTokenWorkerFactory, never()).create(any(), any());
        assertThatThrownBy(() -> moduleManager.getTokenWorker(SOFTWARE_TOKEN_ID))
                .hasMessageContaining("not found");

        when(tokenReadService.loadAllTokens()).thenReturn(loadedTokens(Set.of(softwareTokenRow())));
        var worker = mock(SoftwareTokenWorkerFactory.SoftwareTokenWorker.class);
        when(softwareTokenWorkerFactory.create(any(), any())).thenReturn(worker);

        moduleManager.refresh();

        assertThat(moduleManager.getTokenWorker(SOFTWARE_TOKEN_ID)).isSameAs(worker);
        verify(tokenManager, never()).createToken(any());
    }

    private static BasicTokenInfo softwareTokenRow() {
        return new SoftwareTokenData(1L, SOFTWARE_TOKEN_ID, "softToken", "serialNumber", "label", "friendlyName",
                new byte[]{1}, Instant.now(), Instant.now());
    }

    private static TokenReadService.LoadedTokens loadedTokens(Set<BasicTokenInfo> rows) {
        return new TokenReadService.LoadedTokens(rows, Map.of(), Map.of(), Map.of());
    }
}
