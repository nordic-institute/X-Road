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
package org.niis.xroad.common.properties.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.niis.xroad.common.properties.config.keys.ConfigKeyProviders;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(SystemStubsExtension.class)
class FrameworkPublishedConfigTest {

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    /**
     * Every key the framework itself resolves — a packaged {@code application.yaml} interpolating it into
     * a framework setting, a {@code @Scheduled} expression, or a {@code @LookupIfProperty} /
     * {@code @ConfigProperty} read — and nothing else. Flagging a key copies its
     * stored value into the Spring {@code Environment} / SmallRye config, so the list is deliberately hard
     * to grow by accident.
     */
    private static final List<String> FRAMEWORK_VISIBLE_KEYS = List.of(
            "xroad.proxy.health-check-interface",
            "xroad.proxy.health-check-enabled",
            "xroad.proxy.health-check-port",
            "xroad.proxy-ui-api.request-size-limit-binary-upload",
            "xroad.admin-service.request-size-limit-binary-upload",
            // every key of the DSP registry is published: the control-plane extensions and the identity hub
            // configuration read it from the framework configuration
            "xroad.dsp.did-port",
            "xroad.dsp.dsp-port",
            "xroad.dsp.catalog.cache.enabled",
            "xroad.dsp.catalog.cache.ttl-seconds",
            "xroad.dsp.catalog.cache.find-by-id-max-size",
            "xroad.dsp.builtin-services.proxyMonitor.enabled",
            "xroad.dsp.builtin-services.opMonitor.enabled",
            "xroad.dsp.builtin-services.metaservices.enabled",
            "xroad.dsp.builtin-services.server-proxy-url",
            "xroad.dsp.issuer-trust.refresh-interval-seconds",
            "xroad.dsp.did-resolution.fetch-timeout-ms",
            // the Issuer Service's application.yaml interpolates this into the did/issuance/statuslist
            // contexts' bind host
            "xroad.dataspace.issuer.listen-address",
            // the Issuer Service's application.yaml binds the Quarkus health listener to these
            "xroad.dataspace.issuer.health-check-listen-address",
            "xroad.dataspace.issuer.health-check-port",
            "xroad.dsp.task-poll.workers",
            "xroad.dsp.outbound-http.max-requests",
            "xroad.dsp.outbound-http.max-requests-per-host",
            "xroad.dsp.outbound-http.connect-timeout-ms",
            "xroad.dsp.outbound-http.read-timeout-ms",
            "xroad.dsp.control-plane.pool.max-total",
            "xroad.dsp.control-plane.pool.max-idle",
            "xroad.dsp.issuer-data.download-wait",
            "xroad.dsp.issuer-data.download-retry-seconds",
            "xroad.dsp.issuer-data.download-expire-after",
            "xroad.dsp.issuer-data.download-timeout",
            "xroad.dsp.issuer-data.cache.statuslist.size",
            "xroad.dsp.issuer-data.cache.statuslist-download.size",
            "xroad.dsp.issuer-data.cache.did-download.size",
            "xroad.dsp.issuer-data.cleanup.interval",
            "xroad.dsp.issuer-data.cleanup.enabled",
            // Quarkus @LookupIfProperty bean gates (proxy messagelog beans + readiness check) and the
            // auxiliary-service @ConfigProperty reader resolve this from framework config
            "xroad.proxy.message-log.enabled",
            // Spring @Scheduled(fixedRateString) / Quarkus @Scheduled(every) — the scheduler resolves
            // these itself, so a stored override has to reach the framework config
            "xroad.admin-service.global-configuration-generation-rate-in-seconds",
            "xroad.configuration-proxy.update-interval",
            "xroad.proxy-ui-api.dataspace.provisioning-tick-ms");

    @Test
    void onlyTheDeclaredFrameworkSettingsAreFlagged() {
        var flagged = ConfigKeyProviders.allProviders().stream()
                .flatMap(provider -> provider.keys().stream())
                .filter(ConfigKey::publishedToFramework)
                .map(ConfigKey::key)
                .toList();

        assertThat(flagged).containsExactlyInAnyOrderElementsOf(FRAMEWORK_VISIBLE_KEYS);
    }

    @Test
    void keysAreNotFrameworkVisibleByDefault() {
        var prefix = Prefix.of(Category.PROXY, "xroad.framework-flag-test");
        var key = prefix.integer("plain").withDefaultValue(1).build();

        assertThat(key.publishedToFramework()).isFalse();
    }

    @Test
    void flaggedKeyReportsItself() {
        var prefix = Prefix.of(Category.PROXY, "xroad.framework-flag-test-published");
        var key = prefix.integer("published").withDefaultValue(1).publishedToFramework().build();

        assertThat(key.publishedToFramework()).isTrue();
    }

    @Test
    void nothingIsPublishedWhenNoDatabaseIsConfigured() {
        assertThat(FrameworkPublishedConfig.storedOverrides("proxy", ConfigKeyProviders.allProviders())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "?currentSchema=serverconf"})
    void blankConfigurationDatabaseUrlFailsInsteadOfPublishingNothing(String url) {
        var prefix = Prefix.of(Category.PROXY, "xroad.framework-blank-url-test");
        prefix.integer("published").withDefaultValue(1).publishedToFramework().build();
        var provider = ConfigKeyProvider.forPrefix(prefix);
        variables.set("DB_CONFIG_SOURCE_URL", url);
        var providers = List.of(provider);

        assertThatThrownBy(() -> FrameworkPublishedConfig.storedOverrides("proxy", providers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Configuration database source")
                .hasMessageContaining("DB_CONFIG_SOURCE_URL")
                .hasMessageContaining("is set but has no base URL")
                .hasMessageNotContaining("connection pool");
    }
}
