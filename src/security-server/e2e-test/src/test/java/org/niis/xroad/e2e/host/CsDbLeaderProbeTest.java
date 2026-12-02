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

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsDbLeaderProbeTest {

    private static final List<String> DB_HOSTS = List.of("xrd-db1", "xrd-db2");

    private final FakeDatabaseHosts hosts = new FakeDatabaseHosts();

    private final CsDbLeaderProbe probe = new CsDbLeaderProbe(hosts, DB_HOSTS);

    @Test
    void sendsToTheHostNotInRecoveryEvenWhenItIsNotTheFirst() {
        hosts.setInRecovery("xrd-db1", true);
        hosts.setInRecovery("xrd-db2", false);

        assertThat(probe.leader()).isEqualTo("xrd-db2");
    }

    @Test
    void asksAgainOnEveryCall() {
        hosts.setInRecovery("xrd-db1", false);
        hosts.setInRecovery("xrd-db2", true);
        assertThat(probe.leader()).isEqualTo("xrd-db1");

        hosts.setInRecovery("xrd-db1", true);
        hosts.setInRecovery("xrd-db2", false);
        assertThat(probe.leader()).isEqualTo("xrd-db2");
    }

    @Test
    void failsNamingEveryHostWhenAllAreInRecovery() {
        hosts.setInRecovery("xrd-db1", true);
        hosts.setInRecovery("xrd-db2", true);

        assertThatThrownBy(probe::leader)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("xrd-db1: in recovery")
                .hasMessageContaining("xrd-db2: in recovery");
    }

    private static final class FakeDatabaseHosts implements HostShell {

        private final Map<String, ShellResult> answers = new HashMap<>();

        void setInRecovery(String host, boolean inRecovery) {
            answers.put(host, new ShellResult(inRecovery ? "t" : "f", "", 0));
        }

        @Override
        public ShellResult exec(String target, String... command) {
            return answers.get(target);
        }

        @Override
        public ShellResult execWithStdin(String target, Path stdin, String... command) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void pull(String target, String remotePath, Path localPath) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void push(String target, Path localPath, String remotePath) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean reachable(String target) {
            throw new UnsupportedOperationException();
        }
    }
}
