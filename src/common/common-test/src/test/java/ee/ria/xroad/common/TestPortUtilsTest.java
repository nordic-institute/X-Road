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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class TestPortUtilsTest {

    private static final int BAND_START = 20_000;
    private static final int BAND_END_EXCLUSIVE = 30_000;

    @TempDir
    Path lockDir;

    @Test
    void portsAreDistinctBindableAndInsideTheBand() {
        Set<Integer> ports = new HashSet<>();
        IntStream.range(0, 50).forEach(_ -> ports.add(TestPortUtils.findRandomPort()));

        assertThat(ports)
                .hasSize(50)
                .allSatisfy(port -> assertThat(port).isBetween(BAND_START, BAND_END_EXCLUSIVE - 1))
                .allMatch(TestPortUtilsTest::isFree);
    }

    @Test
    void portHeldByALiveSocketIsSkipped() throws IOException {
        int held = findFreePort();
        assertThat(singlePortAllocator(held, lockDir.resolve("control")).next()).isEqualTo(held);

        try (var _ = new ServerSocket(held)) {
            assertBandIsExhausted(singlePortAllocator(held, lockDir.resolve("held")));
        }
    }

    @Test
    void portWithLockHeldByAnotherChannelIsSkippedEvenWhenBindable() throws IOException {
        int locked = findFreePort();
        assertThat(singlePortAllocator(locked, lockDir.resolve("control")).next()).isEqualTo(locked);

        Path heldLockDir = Files.createDirectories(lockDir.resolve("held"));
        try (var channel = FileChannel.open(heldLockDir.resolve(locked + ".lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var _ = channel.lock()) {
            assertBandIsExhausted(singlePortAllocator(locked, heldLockDir));
        }
    }

    @Test
    void exhaustedBandFailsWithoutHanging() throws IOException {
        int held = findFreePort();
        try (var _ = new ServerSocket(held)) {
            assertBandIsExhausted(singlePortAllocator(held, lockDir));
        }
    }

    private static TestPortAllocator singlePortAllocator(int port, Path allocatorLockDir) {
        return new TestPortAllocator(port, port + 1, allocatorLockDir);
    }

    private static void assertBandIsExhausted(TestPortAllocator allocator) {
        assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertThatThrownBy(allocator::next)
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("exhausted"));
    }

    private static int findFreePort() {
        for (int port = BAND_START; port < BAND_END_EXCLUSIVE; port++) {
            if (isFree(port)) {
                return port;
            }
        }
        throw new IllegalStateException("No free port in the test band");
    }

    private static boolean isFree(int port) {
        try (var _ = new ServerSocket(port)) {
            return true;
        } catch (IOException _) {
            return false;
        }
    }
}
