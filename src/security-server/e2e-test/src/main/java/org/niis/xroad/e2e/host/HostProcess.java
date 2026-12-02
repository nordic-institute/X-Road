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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

/**
 * Runs a local client process and collects its output.
 */
@UtilityClass
class HostProcess {

    /**
     * Starts the process, drains standard output and standard error concurrently (a full pipe buffer on
     * one would otherwise block the process) and waits for it to end. Output redirected by the builder
     * reads as empty. With {@code closeStdin} the process's standard input ends at once.
     */
    static HostShell.ShellResult run(ProcessBuilder builder, boolean closeStdin) {
        try {
            var process = builder.start();
            if (closeStdin) {
                process.getOutputStream().close();
            }
            var stdoutFuture = CompletableFuture.supplyAsync(() -> readAll(process.getInputStream()));
            var stderrFuture = CompletableFuture.supplyAsync(() -> readAll(process.getErrorStream()));
            var stdout = stdoutFuture.get();
            var stderr = stderrFuture.get();
            var exitCode = process.waitFor();
            return new HostShell.ShellResult(stdout, stderr, exitCode);
        } catch (IOException | ExecutionException e) {
            throw new UncheckedIOException(new IOException("running " + builder.command().getFirst() + " failed", e));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new UncheckedIOException(new IOException("interrupted while running " + builder.command().getFirst(), e));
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
