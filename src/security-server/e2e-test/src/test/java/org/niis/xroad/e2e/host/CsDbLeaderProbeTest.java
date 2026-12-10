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
import org.niis.xroad.e2e.host.HostTestSupport.StubHostShell;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    @Test
    void findsTheLeaderOnTheNextHostWhenTheFirstHostIsUnreachable() {
        hosts.setUnreachable("xrd-db1");
        hosts.setInRecovery("xrd-db2", false);

        assertThat(probe.leader()).isEqualTo("xrd-db2");
    }

    @Test
    void findsTheLeaderOnTheNextHostWhenTheFirstHostGivesNoResultInTime() {
        hosts.setTimedOut("xrd-db1");
        hosts.setInRecovery("xrd-db2", false);
        assertThat(probe.leader()).isEqualTo("xrd-db2");
    }

    @Test
    void failsNamingTheTimedOutHostWhenNoOtherHostIsWritable() {
        hosts.setTimedOut("xrd-db1");
        hosts.setInRecovery("xrd-db2", true);
        assertThatThrownBy(probe::leader)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("xrd-db1: transport failed")
                .hasMessageContaining("gave no result")
                .hasMessageContaining("xrd-db2: in recovery");
    }

    @Test
    void failsNamingTheUnreachableHostWhenNoOtherHostIsWritable() {
        hosts.setUnreachable("xrd-db1");
        hosts.setInRecovery("xrd-db2", true);

        assertThatThrownBy(probe::leader)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("xrd-db1: transport failed")
                .hasMessageContaining("xrd-db2: in recovery");
    }

    private static final class FakeDatabaseHosts extends StubHostShell {

        private final Map<String, ShellResult> answers = new HashMap<>();
        private final Set<String> unreachableHosts = new HashSet<>();
        private final Set<String> timedOutHosts = new HashSet<>();

        void setInRecovery(String host, boolean inRecovery) {
            answers.put(host, new ShellResult(inRecovery ? "t" : "f", "", 0));
        }

        void setUnreachable(String host) {
            unreachableHosts.add(host);
        }

        void setTimedOut(String host) {
            timedOutHosts.add(host);
        }

        @Override
        public ShellResult exec(String target, String... command) {
            if (unreachableHosts.contains(target)) {
                throw new HostTransportException(target, "connection refused");
            }
            if (timedOutHosts.contains(target)) {
                throw new HostTimeoutException(target, String.join(" ", command), Duration.ofMinutes(10));
            }
            return answers.get(target);
        }
    }
}
