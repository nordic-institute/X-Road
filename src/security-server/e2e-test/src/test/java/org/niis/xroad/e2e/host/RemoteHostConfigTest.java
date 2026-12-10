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
package org.niis.xroad.e2e.host;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.niis.xroad.e2e.host.HostTestSupport.writeExecutable;

class RemoteHostConfigTest {

    private static final String RECORDING_SSH = """
            #!/bin/sh
            printf '%s\\n' "$@" > "$0.arguments"
            """;

    @TempDir
    private Path dir;

    private Path ssh;

    private Map<String, String> properties;

    @BeforeEach
    void setUp() throws IOException {
        ssh = writeExecutable(dir, "ssh", RECORDING_SSH);
        properties = new HashMap<>(Map.of(
                RemoteHostConfig.CS_HOST, "cs.example",
                RemoteHostConfig.CA_HOST, "ca.example",
                RemoteHostConfig.SS0_HOST, "ss0.example",
                RemoteHostConfig.SS1_HOST, "ss1.example",
                RemoteHostConfig.SSH_USER, "tester",
                RemoteHostConfig.KNOWN_HOSTS_FILE, "/known/hosts",
                RemoteHostConfig.SSH_COMMAND, ssh.toString()));
    }

    @Test
    void buildsTargetsAndAddressesFromProperties() {
        properties.put(RemoteHostConfig.OPMON_HOST, "opmon.example");

        var config = RemoteHostConfig.of(properties);

        assertThat(config.hostTargets().targets()).containsExactlyInAnyOrderEntriesOf(Map.of(
                "ss0", "ss0.example", "ss1", "ss1.example", "aux", "cs.example", "opmon", "opmon.example"));
        assertThat(config.address("ca")).isEqualTo("ca.example");
        assertThat(config.address("aux")).isEqualTo("cs.example");
    }

    @Test
    void leavesOptionalHostsUnmapped() {
        var config = RemoteHostConfig.of(properties);

        assertThat(config.hostTargets().targets()).doesNotContainKey("opmon");
        assertThatThrownBy(() -> config.address("opmon")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buildsShellWithGivenUserKeyAndKnownHosts() throws IOException {
        properties.put(RemoteHostConfig.IDENTITY_FILE, "/keys/id");

        RemoteHostConfig.of(properties).hostShell().exec("ss0.example", "true");

        var arguments = recordedArguments();
        assertThat(arguments)
                .containsSubsequence("-i", "/keys/id")
                .contains("UserKnownHostsFile=/known/hosts", "tester@ss0.example");
    }

    @Test
    void runsEveryRemoteCommandThroughSudo() throws IOException {
        RemoteHostConfig.of(properties).hostShell().exec("ss0.example", "true");

        assertThat(recordedArguments()).last().isEqualTo("'sudo' '-n' '--' 'true'");
    }

    @Test
    void passesNoIdentityOptionWithoutKey() throws IOException {
        RemoteHostConfig.of(properties).hostShell().exec("ss0.example", "true");

        assertThat(recordedArguments()).doesNotContain("-i");
    }

    @Test
    void readsNoClientConfigurationUnlessGiven() throws IOException {
        RemoteHostConfig.of(properties).hostShell().exec("ss0.example", "true");

        assertThat(recordedArguments()).containsSubsequence("-F", "/dev/null");

        properties.put(RemoteHostConfig.SSH_CONFIG_FILE, "/etc/e2e/ssh_config");
        RemoteHostConfig.of(properties).hostShell().exec("ss0.example", "true");

        assertThat(recordedArguments()).containsSubsequence("-F", "/etc/e2e/ssh_config");
    }

    @Test
    void failsWithEveryMissingRequiredProperty() {
        properties.remove(RemoteHostConfig.CS_HOST);
        properties.remove(RemoteHostConfig.SSH_USER);
        properties.put(RemoteHostConfig.KNOWN_HOSTS_FILE, " ");

        assertThatThrownBy(() -> RemoteHostConfig.of(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("test-framework.remote.cs-host")
                .hasMessageContaining("test-framework.remote.ssh-user")
                .hasMessageContaining("test-framework.remote.known-hosts-file")
                .hasMessageNotContaining("test-framework.remote.ca-host");
    }

    private List<String> recordedArguments() throws IOException {
        return Files.readAllLines(dir.resolve("ssh.arguments"));
    }
}
