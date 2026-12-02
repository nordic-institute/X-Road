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

import lombok.RequiredArgsConstructor;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reaches LXD containers through the local {@code lxc} client.
 */
@RequiredArgsConstructor
public final class LxcHostShell implements HostShell {

    /** The {@code lxc} executable looked up on the local path. */
    public static final String DEFAULT_COMMAND = "lxc";

    private final String lxcCommand;

    @Override
    public ShellResult exec(String target, String... command) {
        return HostProcess.run(new ProcessBuilder(execArguments(target, command)), false);
    }

    @Override
    public ShellResult execWithStdin(String target, Path stdin, String... command) {
        return HostProcess.run(new ProcessBuilder(execArguments(target, command)).redirectInput(stdin.toFile()), false);
    }

    @Override
    public void pull(String target, String remotePath, Path localPath) {
        runChecked(lxcCommand, "file", "pull", "%s%s".formatted(target, remotePath), localPath.toString());
    }

    @Override
    public void push(String target, Path localPath, String remotePath) {
        runChecked(lxcCommand, "file", "push", localPath.toString(), "%s%s".formatted(target, remotePath));
    }

    @Override
    public boolean reachable(String target) {
        return HostProcess.run(new ProcessBuilder(lxcCommand, "info", target), false).exitCode() == 0;
    }

    private List<String> execArguments(String target, String... command) {
        var arguments = new ArrayList<>(List.of(lxcCommand, "exec", target, "--"));
        arguments.addAll(List.of(command));
        return arguments;
    }

    private static void runChecked(String... command) {
        var result = HostProcess.run(new ProcessBuilder(command), false);
        if (result.exitCode() != 0) {
            throw new IllegalStateException("%s failed (exit %d): %s%s"
                    .formatted(List.of(command), result.exitCode(), result.stdout(), result.stderr()));
        }
    }
}
