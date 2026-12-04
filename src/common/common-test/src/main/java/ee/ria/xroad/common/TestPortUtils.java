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

import lombok.experimental.UtilityClass;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Hands out ports from a fixed band, starting at a random offset. A port is handed out only when this JVM has not
 * handed it out before and a bind on it succeeds.
 */
@UtilityClass
public class TestPortUtils {

    static final int BAND_START = 20_000;
    static final int BAND_END_EXCLUSIVE = 30_000;
    private static final Path EPHEMERAL_RANGE_FILE = Path.of("/proc/sys/net/ipv4/ip_local_port_range");
    private static final Set<Integer> HANDED_OUT = new HashSet<>();

    static {
        requireOutsideEphemeralRange(BAND_START, BAND_END_EXCLUSIVE, EPHEMERAL_RANGE_FILE);
    }

    /**
     * Get an available port that this JVM has not handed out before. The port is not bound when returned.
     */
    public static Integer findRandomPort() {
        return findPort(BAND_START, BAND_END_EXCLUSIVE);
    }

    static synchronized int findPort(int bandStart, int bandEndExclusive) {
        int size = bandEndExclusive - bandStart;
        int offset = ThreadLocalRandom.current().nextInt(size);
        for (int i = 0; i < size; i++) {
            int port = bandStart + (offset + i) % size;
            if (!HANDED_OUT.contains(port) && isBindable(port)) {
                HANDED_OUT.add(port);
                return port;
            }
        }
        throw new IllegalStateException("Test port band " + bandStart + "-" + (bandEndExclusive - 1)
                + " is exhausted: no port is unused and bindable");
    }

    static boolean isBindable(int port) {
        try (var _ = new ServerSocket(port)) {
            return true;
        } catch (IOException _) {
            return false;
        }
    }

    /**
     * Fails when the band overlaps the Linux ephemeral port range. Does nothing where the range file is absent.
     */
    private static void requireOutsideEphemeralRange(int bandStart, int bandEndExclusive, Path rangeFile) {
        if (!Files.isReadable(rangeFile)) {
            return;
        }
        try {
            String line = Files.readAllLines(rangeFile).stream().findFirst().orElse("").trim();
            String[] bounds = line.split("\\s+");
            if (bounds.length != 2) {
                throw new IllegalStateException("Unexpected content in " + rangeFile + ": '" + line + "'");
            }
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
}
