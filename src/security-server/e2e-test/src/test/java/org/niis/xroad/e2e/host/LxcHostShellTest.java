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
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.niis.xroad.e2e.host.HostTestSupport.writeExecutable;

class LxcHostShellTest {

    private static final String RECORDING_LXC = """
            #!/bin/sh
            printf '%s\\n' "$@" > "$0.arguments"
            if [ "$1" = exec ]; then cat; fi
            """;

    @TempDir
    private Path dir;

    @Test
    void runsACommandInTheContainerAfterADoubleDashAndEndsItsStandardInput() throws IOException {
        var shell = shellUsing(writeExecutable(dir, "lxc", RECORDING_LXC));

        var result = shell.exec("c1", "echo", "a b");

        assertThat(result.exitCode()).as("a command that reads its standard input ends when the input ends").isZero();
        assertThat(recordedArguments()).containsExactly("exec", "c1", "--", "echo", "a b");
    }

    @Test
    void runsACommandWithTheGivenFileAsItsStandardInput() throws IOException {
        var shell = shellUsing(writeExecutable(dir, "lxc", RECORDING_LXC));
        var stdin = Files.writeString(dir.resolve("stdin.txt"), "from the file");

        var result = shell.execWithStdin("c1", stdin, "sh", "-c", "cat");

        assertThat(result.stdout()).isEqualTo("from the file");
        assertThat(recordedArguments()).containsExactly("exec", "c1", "--", "sh", "-c", "cat");
    }

    @Test
    void pullsAFileFromTheContainerToTheLocalPath() throws IOException {
        var shell = shellUsing(writeExecutable(dir, "lxc", RECORDING_LXC));
        var local = dir.resolve("pulled");

        shell.pull("c1", "/etc/xroad/db.properties", local);

        assertThat(recordedArguments())
                .containsExactly("file", "pull", "c1/etc/xroad/db.properties", local.toString());
    }

    @Test
    void reportsAContainerWhoseInfoFailsAsNotReachable() throws IOException {
        var failing = writeExecutable(dir, "failing-lxc", "#!/bin/sh\nexit 1\n");

        assertThat(shellUsing(failing).reachable("c1")).isFalse();
    }

    @Test
    void failsAReachabilityCheckThatGivesNoResultInTime() throws IOException {
        var hanging = writeExecutable(dir, "hanging-lxc", "#!/bin/sh\nexec sleep 61.202\n");
        var hangingShell = shellUsing(hanging);

        assertThatThrownBy(() -> hangingShell.reachable("c1"))
                .isInstanceOf(HostTimeoutException.class)
                .hasMessageContaining("c1")
                .hasMessageContaining("info");
    }

    private List<String> recordedArguments() throws IOException {
        return Files.readAllLines(dir.resolve("lxc.arguments"));
    }

    private static LxcHostShell shellUsing(Path lxc) {
        return new LxcHostShell(lxc.toString(), Duration.ofSeconds(1));
    }
}
