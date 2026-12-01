/*
 * The MIT License
 * <p>
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 * <p>
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * <p>
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 * <p>
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.niis.xroad.cs.admin.core.service;

import lombok.RequiredArgsConstructor;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.properties.config.Category;
import org.niis.xroad.common.properties.config.ConfigKey;
import org.niis.xroad.common.properties.config.ConfigKeyProvider;
import org.niis.xroad.common.properties.config.DeploymentMode;
import org.niis.xroad.common.properties.config.keys.CommonRpcConfigKeys;
import org.niis.xroad.common.properties.config.keys.CsAdminServiceConfigKeys;
import org.niis.xroad.common.properties.config.keys.CsManagementServiceConfigKeys;
import org.niis.xroad.common.properties.config.keys.CsRegistrationServiceConfigKeys;
import org.niis.xroad.common.properties.config.keys.DataspaceConfigKeys;
import org.niis.xroad.common.properties.config.keys.GlobalConfConfigKeys;
import org.niis.xroad.common.properties.config.keys.OcspVerifierConfigKeys;
import org.niis.xroad.restapi.service.ConfigurablePropertySource;
import org.niis.xroad.restapi.service.RestartTarget;
import org.niis.xroad.signer.common.config.SignerConfigKeys;
import org.niis.xroad.signer.common.config.SignerKeyConfigKeys;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Central Server's {@link ConfigurablePropertySource}: the providers whose exposed keys make up the
 * Central Server's system-parameters catalogue, their category-to-scope mapping and the restart target of a category.
 */
@Component
@RequiredArgsConstructor
public class CsConfigurablePropertySource implements ConfigurablePropertySource {

    private static final Set<ConfigKey<?>> SECURITY_SERVER_ONLY_KEYS = Set.of(
            CommonRpcConfigKeys.CHANNEL_OP_MONITOR_HOST,
            CommonRpcConfigKeys.CHANNEL_OP_MONITOR_PORT,
            CommonRpcConfigKeys.CHANNEL_OP_MONITOR_DEADLINE_AFTER,
            CommonRpcConfigKeys.CHANNEL_OP_MONITOR_MAX_INBOUND_MESSAGE_SIZE,
            CommonRpcConfigKeys.CHANNEL_ENV_MONITOR_HOST,
            CommonRpcConfigKeys.CHANNEL_ENV_MONITOR_PORT,
            CommonRpcConfigKeys.CHANNEL_ENV_MONITOR_DEADLINE_AFTER,
            CommonRpcConfigKeys.CHANNEL_PROXY_HOST,
            CommonRpcConfigKeys.CHANNEL_PROXY_PORT,
            CommonRpcConfigKeys.CHANNEL_PROXY_DEADLINE_AFTER,
            CommonRpcConfigKeys.CHANNEL_AUXILIARY_SERVICE_HOST,
            CommonRpcConfigKeys.CHANNEL_AUXILIARY_SERVICE_PORT,
            CommonRpcConfigKeys.CHANNEL_AUXILIARY_SERVICE_DEADLINE_AFTER);

    private static final List<ConfigKeyProvider> CS_PROVIDERS = List.of(
            CsAdminServiceConfigKeys.instance(),
            CsManagementServiceConfigKeys.instance(),
            CsRegistrationServiceConfigKeys.instance(),
            GlobalConfConfigKeys.instance(),
            OcspVerifierConfigKeys.instance(),
            without(CommonRpcConfigKeys.instance(), SECURITY_SERVER_ONLY_KEYS),
            DataspaceConfigKeys.instance(),
            SignerConfigKeys.instance(),
            SignerKeyConfigKeys.instance());

    private final DeploymentMode deploymentMode;

    private static ConfigKeyProvider without(ConfigKeyProvider provider, Set<ConfigKey<?>> excluded) {
        var keys = provider.keys().stream()
                .filter(key -> !excluded.contains(key))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new WithoutKeys(provider.rootPath(), Collections.unmodifiableSet(keys));
    }

    @Override
    public DeploymentMode deploymentMode() {
        return deploymentMode;
    }

    @Override
    public List<ConfigKeyProvider> getConfigKeyProviders() {
        return CS_PROVIDERS;
    }

    @Override
    public String categoryToScope(Category category) {
        return switch (category) {
            case ADMIN_SERVICE -> "admin-service";
            case MANAGEMENT_SERVICE -> "management-service";
            case REGISTRATION_SERVICE -> "registration-service";
            case SIGNER -> "signer";
            case COMMON -> null;
            default -> throw XrdRuntimeException.systemInternalError(
                    "Unmapped category for configurable properties catalogue: " + category);
        };
    }

    @Override
    public RestartTarget restartTarget(Category category) {
        return switch (category) {
            case ADMIN_SERVICE -> RestartTarget.of("xroad-center");
            case MANAGEMENT_SERVICE -> RestartTarget.of("xroad-center-management-service");
            case REGISTRATION_SERVICE -> RestartTarget.of("xroad-center-registration-service");
            case SIGNER -> RestartTarget.of("xroad-signer");
            case COMMON -> RestartTarget.allServices();
            default -> throw XrdRuntimeException.systemInternalError(
                    "Unmapped category for configurable properties catalogue: " + category);
        };
    }

    private record WithoutKeys(String rootPath, Set<ConfigKey<?>> keys) implements ConfigKeyProvider {
    }
}
