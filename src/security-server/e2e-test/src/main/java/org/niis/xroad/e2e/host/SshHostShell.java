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

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Reaches hosts through the OpenSSH client. Every command word is quoted for a POSIX shell, so the
 * remote shell receives each word unchanged. The connection is non-interactive and checks the host key
 * against the given known-hosts file alone; the client's own configuration files and the system known-hosts
 * file are not read. Exit code 255 is the client's own failure code and raises
 * {@link HostTransportException}.
 *
 * <p>Files are copied from the host through {@code cat} over the same connection, as the remote user,
 * or as root when {@code sudo} is set.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class SshHostShell implements HostShell {

    /** The {@code ssh} executable looked up on the local path. */
    public static final String DEFAULT_COMMAND = "ssh";

    private static final int SSH_FAILURE_EXIT_CODE = 255;
    private static final int CONNECT_TIMEOUT_SECONDS = 10;
    private static final int SERVER_ALIVE_INTERVAL_SECONDS = 15;
    private static final int SERVER_ALIVE_COUNT_MAX = 3;
    private static final String NO_FILE = "/dev/null";
    private static final List<String> SUDO_PREFIX = List.of("sudo", "-n", "--");

    private final String sshCommand;
    private final String user;
    /** The private key to offer, or {@code null} for the client's own choice. */
    private final Path identityFile;
    private final Path knownHostsFile;
    /** The client configuration file to read, or {@code null} to read none. */
    private final Path configFile;
    /** Runs every remote command through {@code sudo -n --}. */
    private final boolean sudo;
    private final Duration deadline;

    public SshHostShell(String sshCommand, String user, Path identityFile, Path knownHostsFile, Path configFile,
                        boolean sudo) {
        this(sshCommand, user, identityFile, knownHostsFile, configFile, sudo, HostProcess.DEFAULT_DEADLINE);
    }

    @Override
    public ShellResult exec(String target, String... command) {
        return checkTransport(target, HostProcess.run(target, String.join(" ", command),
                new ProcessBuilder(sshArguments(target, remoteCommand(command))), true, deadline));
    }

    @Override
    public ShellResult execWithStdin(String target, Path stdin, String... command) {
        var builder = new ProcessBuilder(sshArguments(target, remoteCommand(command))).redirectInput(stdin.toFile());
        return checkTransport(target, HostProcess.run(target, String.join(" ", command), builder, false, deadline));
    }

    @Override
    public void pull(String target, String remotePath, Path localPath) {
        var builder = new ProcessBuilder(sshArguments(target, remoteCommand("cat", "--", remotePath)))
                .redirectOutput(localPath.toFile());
        var action = "pull " + remotePath;
        requireSuccess(action, target, checkTransport(target, HostProcess.run(target, action, builder, true, deadline)));
    }

    @Override
    public boolean reachable(String target) {
        try {
            return exec(target, "true").exitCode() == 0;
        } catch (HostTimeoutException e) {
            throw e;
        } catch (HostTransportException _) {
            return false;
        }
    }

    static String quote(String word) {
        return "'" + word.replace("'", "'\\''") + "'";
    }

    private String remoteCommand(String... words) {
        var all = new ArrayList<String>();
        if (sudo) {
            all.addAll(SUDO_PREFIX);
        }
        all.addAll(Arrays.asList(words));
        return all.stream().map(SshHostShell::quote).collect(Collectors.joining(" "));
    }

    private List<String> sshArguments(String target, String remoteCommand) {
        var arguments = new ArrayList<>(List.of(sshCommand,
                "-F", configFile == null ? NO_FILE : configFile.toString(),
                "-o", "BatchMode=yes",
                "-o", "StrictHostKeyChecking=yes",
                "-o", "UserKnownHostsFile=" + knownHostsFile,
                "-o", "GlobalKnownHostsFile=" + NO_FILE,
                "-o", "ConnectTimeout=" + CONNECT_TIMEOUT_SECONDS,
                "-o", "ServerAliveInterval=" + SERVER_ALIVE_INTERVAL_SECONDS,
                "-o", "ServerAliveCountMax=" + SERVER_ALIVE_COUNT_MAX));
        if (identityFile != null) {
            arguments.addAll(List.of("-i", identityFile.toString()));
        }
        arguments.add(user + "@" + target);
        arguments.add(remoteCommand);
        return arguments;
    }

    private static ShellResult checkTransport(String target, ShellResult result) {
        if (result.exitCode() == SSH_FAILURE_EXIT_CODE) {
            throw new HostTransportException(target, result.stderr());
        }
        return result;
    }

    private static void requireSuccess(String action, String target, ShellResult result) {
        if (result.exitCode() != 0) {
            throw new IllegalStateException("%s on %s failed (exit %d): %s"
                    .formatted(action, target, result.exitCode(), result.stderr()));
        }
    }
}
