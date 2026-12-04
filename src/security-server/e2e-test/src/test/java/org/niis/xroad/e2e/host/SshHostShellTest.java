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
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.niis.xroad.e2e.host.HostTestSupport.writeExecutable;

class SshHostShellTest {

    private static final String STAND_IN_SSH = """
            #!/bin/sh
            printf '%s\\n' "$@" > "$0.arguments"
            PATH="${0%/*}:$PATH"
            while [ "$1" = "-o" ] || [ "$1" = "-i" ] || [ "$1" = "-F" ]; do shift 2; done
            shift
            exec sh -c "$*"
            """;

    private static final String STAND_IN_SUDO = """
            #!/bin/sh
            [ "$1" = "-n" ] || exit 98
            shift
            if [ "$1" = "--" ]; then shift; else echo "option:$1"; exit 99; fi
            printf '[%s]' "$@"
            """;

    private static final List<String> HOSTILE_WORDS =
            List.of("'", "\"", "$(id)", ";", "`id`", "*", "", "a\nb", "it's \"$HOME\" | >> sh -c");

    @TempDir
    private Path dir;

    private SshHostShell shell;

    private SshHostShell sudoShell;

    @BeforeEach
    void setUp() throws IOException {
        var ssh = writeExecutable(dir, "ssh", STAND_IN_SSH);
        writeExecutable(dir, "sudo", STAND_IN_SUDO);
        shell = new SshHostShell(ssh.toString(), "tester", null, dir.resolve("known_hosts"), null, false);
        sudoShell = new SshHostShell(ssh.toString(), "tester", null, dir.resolve("known_hosts"), null, true);
    }

    @Test
    void deliversEveryWordUnchanged() {
        for (var word : HOSTILE_WORDS) {
            var result = shell.exec("host", "printf", "[%s]", word);

            assertThat(result.exitCode()).isZero();
            assertThat(result.stdout()).isEqualTo("[" + word + "]");
        }
    }

    @Test
    void doesNotRunAnInjectedCommand() {
        var marker = dir.resolve("marker");

        var exitCodes = List.of(
                shell.exec("host", "echo", "ok; touch " + marker).exitCode(),
                shell.exec("host", "echo", "; touch " + marker).exitCode(),
                shell.exec("host", "echo", "$(touch " + marker + ")").exitCode(),
                shell.exec("host", "echo", "`touch " + marker + "`").exitCode());

        assertThat(exitCodes).containsOnly(0);
        assertThat(marker).doesNotExist();
    }

    @Test
    void passesWordsAfterDoubleDashToSudoNeverAsOptions() {
        var words = new ArrayList<String>();
        words.add("-u");
        words.addAll(HOSTILE_WORDS);

        var result = sudoShell.exec("host", words.toArray(String[]::new));

        assertThat(result.exitCode()).isZero();
        assertThat(result.stdout()).isEqualTo(words.stream().map(word -> "[" + word + "]").collect(Collectors.joining()));
    }

    @Test
    void reportsExitCode255AsTransportError() {
        assertThatThrownBy(() -> shell.exec("host", "sh", "-c", "exit 255"))
                .isInstanceOf(HostTransportException.class);
    }

    @Test
    void reportsAHostItCannotConnectToAsNotReachable() throws IOException {
        var refusing = writeExecutable(dir, "refusing-ssh", "#!/bin/sh\necho 'connection refused' >&2\nexit 255\n");
        assertThat(shellUsing(refusing).reachable("host")).isFalse();
        assertThat(shell.reachable("host")).isTrue();
    }

    @Test
    void failsAReachabilityCheckThatGivesNoResultInTime() throws IOException {
        var hanging = writeExecutable(dir, "hanging-ssh", "#!/bin/sh\nexec sleep 61.201\n");
        var hangingShell = shellUsing(hanging);
        assertThatThrownBy(() -> hangingShell.reachable("host"))
                .isInstanceOf(HostTimeoutException.class)
                .hasMessageContaining("host")
                .hasMessageContaining("true");
    }

    @Test
    void returnsAnyOtherNonZeroExitCodeAsAResult() {
        var result = shell.exec("host", "sh", "-c", "echo out; echo err >&2; exit 3");

        assertThat(result.exitCode()).isEqualTo(3);
        assertThat(result.stdout()).isEqualTo("out");
        assertThat(result.stderr()).isEqualTo("err");
    }

    @Test
    void connectsNonInteractivelyAgainstTheGivenHostKeysAndDetectsADeadPeer() throws IOException {
        shell.exec("host", "true");

        var arguments = Files.readAllLines(dir.resolve("ssh.arguments"));
        assertThat(arguments).contains("BatchMode=yes", "StrictHostKeyChecking=yes", "tester@host");
        assertThat(arguments).anyMatch(argument -> argument.startsWith("ConnectTimeout="));
        assertThat(arguments).anyMatch(argument -> argument.startsWith("ServerAliveInterval="));
        assertThat(arguments).anyMatch(argument -> argument.startsWith("ServerAliveCountMax="));
    }

    @Test
    void runsTheCommandThroughSudoOnlyWhenAsked() throws IOException {
        sudoShell.exec("host", "true");
        assertThat(Files.readAllLines(dir.resolve("ssh.arguments"))).last().isEqualTo("'sudo' '-n' '--' 'true'");

        shell.exec("host", "true");
        assertThat(Files.readAllLines(dir.resolve("ssh.arguments"))).last().isEqualTo("'true'");
    }

    private SshHostShell shellUsing(Path ssh) {
        return new SshHostShell(ssh.toString(), "tester", null, dir.resolve("known_hosts"), null, false,
                Duration.ofSeconds(1));
    }
}
