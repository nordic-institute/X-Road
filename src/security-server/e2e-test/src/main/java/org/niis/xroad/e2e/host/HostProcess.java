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

import lombok.experimental.UtilityClass;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Runs a local client process and collects its output.
 */
@UtilityClass
class HostProcess {

    /**
     * How long a host command may run. It is longer than the slowest command the suite runs, a restart of two
     * services that systemd may take 90 seconds each to stop.
     */
    static final Duration DEFAULT_DEADLINE = Duration.ofMinutes(10);

    static HostShell.ShellResult run(String target, String hostCommand, ProcessBuilder builder, boolean closeStdin) {
        return run(target, hostCommand, builder, closeStdin, DEFAULT_DEADLINE);
    }

    /**
     * Starts the process, drains standard output and standard error concurrently (a full pipe buffer on
     * one would otherwise block the process) and waits for it to end. Output redirected by the builder
     * reads as empty. With {@code closeStdin} the process's standard input ends at once.
     *
     * <p>A process that has not ended within the deadline is stopped together with its child processes, and
     * {@link HostTransportException} names the host command and the target. An interrupted wait stops the
     * process too.
     */
    static HostShell.ShellResult run(String target, String hostCommand, ProcessBuilder builder, boolean closeStdin,
                                     Duration deadline) {
        var expiresAt = System.nanoTime() + deadline.toNanos();
        var client = builder.command().getFirst();
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new UncheckedIOException(new IOException("running " + client + " failed", e));
        }
        try {
            return collect(process, closeStdin, expiresAt);
        } catch (IOException | ExecutionException e) {
            throw new UncheckedIOException(new IOException("running " + client + " failed", e));
        } catch (TimeoutException _) {
            throw new HostTransportException(target,
                    "no result from '%s' within %d seconds, the client process was stopped"
                            .formatted(hostCommand, deadline.toSeconds()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new UncheckedIOException(new IOException("interrupted while running " + client, e));
        } finally {
            stop(process);
        }
    }

    private static HostShell.ShellResult collect(Process process, boolean closeStdin, long expiresAt)
            throws IOException, ExecutionException, TimeoutException, InterruptedException {
        if (closeStdin) {
            process.getOutputStream().close();
        }
        var stdoutFuture = CompletableFuture.supplyAsync(() -> readAll(process.getInputStream()));
        var stderrFuture = CompletableFuture.supplyAsync(() -> readAll(process.getErrorStream()));
        var stdout = stdoutFuture.get(remainingNanos(expiresAt), TimeUnit.NANOSECONDS);
        var stderr = stderrFuture.get(remainingNanos(expiresAt), TimeUnit.NANOSECONDS);
        if (!process.waitFor(remainingNanos(expiresAt), TimeUnit.NANOSECONDS)) {
            throw new TimeoutException();
        }
        return new HostShell.ShellResult(stdout, stderr, process.exitValue());
    }

    private static long remainingNanos(long expiresAt) {
        return Math.max(0, expiresAt - System.nanoTime());
    }

    private static void stop(Process process) {
        if (process.isAlive()) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
        }
    }

    private static String readAll(InputStream inputStream) {
        try {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
