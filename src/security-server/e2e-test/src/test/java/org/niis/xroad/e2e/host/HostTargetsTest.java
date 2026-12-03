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
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class HostTargetsTest {

    @Test
    void reportsNoHostWithoutThrowingWhenTheHostHasNoTarget() {
        var targets = new HostTargets(Map.of("ss0", "ss0.example"));
        var shell = new FakeHostShell(Set.of("ss0.example"));

        assertThat(targets.hasTarget("opmon")).isFalse();
        assertThat(targets.reachable("opmon", shell)).isFalse();
    }

    @Test
    void usesTheShellReachabilityWhenTheHostHasATarget() {
        var targets = new HostTargets(Map.of("opmon", "opmon.example"));

        assertThat(targets.hasTarget("opmon")).isTrue();
        assertThat(targets.reachable("opmon", new FakeHostShell(Set.of("opmon.example")))).isTrue();
        assertThat(targets.reachable("opmon", new FakeHostShell(Set.of()))).isFalse();
    }

    private record FakeHostShell(Set<String> reachableTargets) implements HostShell {

        @Override
        public ShellResult exec(String target, String... command) {
            throw new UnsupportedOperationException();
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
            return reachableTargets.contains(target);
        }
    }
}
