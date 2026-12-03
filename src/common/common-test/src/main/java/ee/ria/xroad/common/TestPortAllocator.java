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
package ee.ria.xroad.common;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Hands out ports from a fixed band. A port is handed out only after this JVM has not used it before, a file lock
 * in the lock directory is held for it, and a bind on it succeeded. The locks stay held until the JVM exits, so
 * test JVMs on the same host that share the lock directory never get the same port.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
final class TestPortAllocator {

    private final int bandStart;
    private final int bandEndExclusive;
    private final Path lockDir;
    private final Map<Integer, FileChannel> heldLocks = new HashMap<>();

    /**
     * Fails when the band overlaps the Linux ephemeral port range. Does nothing where the range file is absent.
     */
    static void requireOutsideEphemeralRange(int bandStart, int bandEndExclusive, Path rangeFile) {
        if (!Files.isReadable(rangeFile)) {
            return;
        }
        try {
            String[] bounds = Files.readString(rangeFile).trim().split("\\s+");
            int low = Integer.parseInt(bounds[0]);
            int high = Integer.parseInt(bounds[1]);
            if (bandStart <= high && bandEndExclusive - 1 >= low) {
                throw new IllegalStateException("Test port band " + bandStart + "-" + (bandEndExclusive - 1)
                        + " overlaps the ephemeral port range " + low + "-" + high);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    synchronized int next() {
        try {
            Files.createDirectories(lockDir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int size = bandEndExclusive - bandStart;
        int offset = ThreadLocalRandom.current().nextInt(size);
        for (int i = 0; i < size; i++) {
            int port = bandStart + (offset + i) % size;
            if (!heldLocks.containsKey(port) && tryReserve(port)) {
                return port;
            }
        }
        throw new IllegalStateException("Test port band " + bandStart + "-" + (bandEndExclusive - 1)
                + " is exhausted: no port is free, unlocked and bindable");
    }

    private boolean tryReserve(int port) {
        try {
            FileChannel channel = FileChannel.open(lockDir.resolve(port + ".lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            try {
                if (tryLock(channel) != null && isBindable(port)) {
                    heldLocks.put(port, channel);
                    return true;
                }
            } catch (IOException e) {
                closeQuietly(channel, e);
                throw e;
            }
            channel.close();
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void closeQuietly(FileChannel channel, IOException cause) {
        try {
            channel.close();
        } catch (IOException suppressed) {
            cause.addSuppressed(suppressed);
        }
    }

    private static FileLock tryLock(FileChannel channel) throws IOException {
        try {
            return channel.tryLock();
        } catch (OverlappingFileLockException _) {
            return null;
        }
    }

    static boolean isBindable(int port) {
        try (var _ = new ServerSocket(port)) {
            return true;
        } catch (IOException _) {
            return false;
        }
    }
}
