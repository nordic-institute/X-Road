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
package org.niis.xroad.e2e;

import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.e2e.container.E2eEnvSetup;
import org.niis.xroad.test.apitest.core.config.AbstractApiStackSessionListener;
import org.niis.xroad.test.apitest.core.config.ApiTestConfigSource;
import org.niis.xroad.test.apitest.core.container.BaseComposeSetup;

/**
 * Provides the e2e environment once per JVM, via the {@code LauncherSessionListener} SPI. In
 * {@code compose} mode (the default) it boots the three-stack topology (aux, ss0, ss1); in
 * {@code lxd} mode it attaches to a pre-provisioned LXD environment; in {@code remote} mode it
 * attaches to pre-provisioned machines reached over SSH; in {@code k8s} mode it attaches to a
 * pre-provisioned kind cluster.
 */
@Slf4j
public class E2eStackSessionListener extends AbstractApiStackSessionListener {

    @Override
    protected BaseComposeSetup buildAndStartSetup() {
        var configSource = ApiTestConfigSource.getInstance();
        var properties = configSource.getCoreProperties();
        var mode = properties.envMode();
        log.info("e2e environment mode: {}", mode);
        var setup = switch (mode) {
            case "compose" -> new E2eEnvSetup(properties);
            case "lxd" -> new LxdEnvSetup(configSource.buildConfigMapping(LxdEnvProperties.class),
                    configSource.buildConfigMapping(NativeHostTopologyProperties.class), properties);
            case "remote" -> new RemoteEnvSetup(configSource.buildConfigMapping(RemoteEnvProperties.class),
                    configSource.buildConfigMapping(NativeHostTopologyProperties.class), properties);
            case "k8s" -> new K8sEnvSetup(configSource.buildConfigMapping(K8sEnvProperties.class), properties);
            default -> throw new IllegalArgumentException(
                    "Unknown env-mode: " + mode + " — expected 'compose', 'lxd', 'remote', or 'k8s'");
        };
        setup.start();
        return setup;
    }

    @Override
    protected Object buildAndEnsureBaseline(BaseComposeSetup setup) {
        return setup;
    }
}
