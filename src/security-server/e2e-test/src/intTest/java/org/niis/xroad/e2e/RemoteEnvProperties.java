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

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import io.smallrye.config.WithName;
import org.niis.xroad.e2e.host.RemoteHostConfig;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Machines reached over SSH in {@code remote} mode. Each value is overridable via the environment variable named
 * in parentheses. The optional values default to unset; the required ones are checked when the environment starts.
 * The SSH agent socket needs no property: with no identity file the client uses the agent.
 */
@ConfigMapping(prefix = "test-framework.remote")
public interface RemoteEnvProperties {

    /** Central Server host, required (TEST_FRAMEWORK_REMOTE_CS_HOST). */
    @WithName("cs-host")
    Optional<String> csHost();

    /** Certificate Authority host, required (TEST_FRAMEWORK_REMOTE_CA_HOST). */
    @WithName("ca-host")
    Optional<String> caHost();

    /** Security Server 0 host, required (TEST_FRAMEWORK_REMOTE_SS0_HOST). */
    @WithName("ss0-host")
    Optional<String> ss0Host();

    /** Security Server 1 host, required (TEST_FRAMEWORK_REMOTE_SS1_HOST). */
    @WithName("ss1-host")
    Optional<String> ss1Host();

    /** Op-monitor host (TEST_FRAMEWORK_REMOTE_OPMON_HOST). */
    @WithName("opmon-host")
    Optional<String> opmonHost();

    /** Information System (IS) mock host (TEST_FRAMEWORK_REMOTE_IS_HOST). */
    @WithName("is-host")
    Optional<String> isHost();

    /** User the SSH client logs in as, required (TEST_FRAMEWORK_REMOTE_SSH_USER). */
    @WithName("ssh-user")
    Optional<String> sshUser();

    /** Private key file to offer (TEST_FRAMEWORK_REMOTE_IDENTITY_FILE). */
    @WithName("identity-file")
    Optional<String> identityFile();

    /** Known-hosts file holding the host keys, required (TEST_FRAMEWORK_REMOTE_KNOWN_HOSTS_FILE). */
    @WithName("known-hosts-file")
    Optional<String> knownHostsFile();

    /** SSH client configuration file; unset reads none (TEST_FRAMEWORK_REMOTE_SSH_CONFIG_FILE). */
    @WithName("ssh-config-file")
    Optional<String> sshConfigFile();

    /** Local {@code ssh} executable (TEST_FRAMEWORK_REMOTE_SSH_COMMAND). */
    @WithName("ssh-command")
    Optional<String> sshCommand();

    /** Proxy port, the same on all Security Server hosts (TEST_FRAMEWORK_REMOTE_PROXY_PORT). */
    @WithDefault("8080")
    @WithName("proxy-port")
    int proxyPort();

    /**
     * Returns the values that are set, keyed by the {@link RemoteHostConfig} property names.
     */
    default Map<String, String> hostConfigValues() {
        var values = new HashMap<String, String>();
        put(values, RemoteHostConfig.CS_HOST, csHost());
        put(values, RemoteHostConfig.CA_HOST, caHost());
        put(values, RemoteHostConfig.SS0_HOST, ss0Host());
        put(values, RemoteHostConfig.SS1_HOST, ss1Host());
        put(values, RemoteHostConfig.OPMON_HOST, opmonHost());
        put(values, RemoteHostConfig.IS_HOST, isHost());
        put(values, RemoteHostConfig.SSH_USER, sshUser());
        put(values, RemoteHostConfig.IDENTITY_FILE, identityFile());
        put(values, RemoteHostConfig.KNOWN_HOSTS_FILE, knownHostsFile());
        put(values, RemoteHostConfig.SSH_CONFIG_FILE, sshConfigFile());
        put(values, RemoteHostConfig.SSH_COMMAND, sshCommand());
        return values;
    }

    private static void put(Map<String, String> values, String name, Optional<String> value) {
        value.ifPresent(present -> values.put(name, present));
    }
}
