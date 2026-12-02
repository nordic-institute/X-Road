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

import org.niis.xroad.e2e.host.RemoteHostConfig;
import org.niis.xroad.test.apitest.core.config.ApiTestCoreProperties;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Remote implementation of the e2e environment. Assumes the machines are already provisioned and bootstrapped.
 * Reaches them over SSH, so it performs the same host operations as the LXD mode.
 */
public class RemoteEnvSetup extends NativeHostEnvSetup {

    private final RemoteHostConfig remoteConfig;

    private final int proxyPort;

    public RemoteEnvSetup(RemoteEnvProperties remoteProperties, NativeHostTopologyProperties topology,
                          ApiTestCoreProperties coreProperties) {
        this(RemoteHostConfig.of(setValues(remoteProperties)), remoteProperties.proxyPort(), topology, coreProperties);
    }

    private RemoteEnvSetup(RemoteHostConfig remoteConfig, int proxyPort, NativeHostTopologyProperties topology,
                           ApiTestCoreProperties coreProperties) {
        super(remoteConfig.hostShell(), remoteConfig.hostTargets(), "remote", topology, coreProperties);
        this.remoteConfig = remoteConfig;
        this.proxyPort = proxyPort;
    }

    @Override
    protected int proxyPort() {
        return proxyPort;
    }

    @Override
    protected String resolveHost(String env) {
        return remoteConfig.address(env);
    }

    private static Map<String, String> setValues(RemoteEnvProperties properties) {
        var values = new HashMap<String, String>();
        put(values, RemoteHostConfig.CS_HOST, properties.csHost());
        put(values, RemoteHostConfig.CA_HOST, properties.caHost());
        put(values, RemoteHostConfig.SS0_HOST, properties.ss0Host());
        put(values, RemoteHostConfig.SS1_HOST, properties.ss1Host());
        put(values, RemoteHostConfig.OPMON_HOST, properties.opmonHost());
        put(values, RemoteHostConfig.IS_HOST, properties.isHost());
        put(values, RemoteHostConfig.SSH_USER, properties.sshUser());
        put(values, RemoteHostConfig.IDENTITY_FILE, properties.identityFile());
        put(values, RemoteHostConfig.KNOWN_HOSTS_FILE, properties.knownHostsFile());
        put(values, RemoteHostConfig.SSH_CONFIG_FILE, properties.sshConfigFile());
        put(values, RemoteHostConfig.SSH_COMMAND, properties.sshCommand());
        return values;
    }

    private static void put(Map<String, String> values, String name, Optional<String> value) {
        value.ifPresent(present -> values.put(name, present));
    }
}
