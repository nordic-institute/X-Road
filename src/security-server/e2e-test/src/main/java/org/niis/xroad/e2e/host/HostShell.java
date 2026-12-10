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

import java.nio.file.Path;

/**
 * Reaches one named host of a test environment from the machine that runs the tests: runs commands,
 * copies files from the host and checks that the host answers. A target is the host's name in the transport,
 * such as an LXD container name or an SSH host name.
 */
public interface HostShell {

    /**
     * Runs a command on the target. A non-zero exit code is part of the result, not an error. Two transport
     * failures throw {@link HostTransportException}: a command that gives no result in time
     * ({@link HostTimeoutException}) and, for the SSH shell only, a lost connection (SSH exit code 255, the
     * client's own failure code). Under LXD a stopped container gives a non-zero result.
     */
    ShellResult exec(String target, String... command);

    /**
     * Runs a command on the target with the content of {@code stdin} as its standard input.
     */
    ShellResult execWithStdin(String target, Path stdin, String... command);

    /**
     * Copies a file from the target to the local machine; fails when the copy fails.
     */
    void pull(String target, String remotePath, Path localPath);

    /**
     * Returns true when the target answers, false when it cannot be reached. A check that gives no result in
     * time throws {@link HostTimeoutException}.
     */
    boolean reachable(String target);

    /**
     * The outcome of a command run on a target.
     *
     * @param stdout   standard output, trimmed
     * @param stderr   standard error, trimmed
     * @param exitCode the exit code of the command
     */
    record ShellResult(String stdout, String stderr, int exitCode) {
    }
}
