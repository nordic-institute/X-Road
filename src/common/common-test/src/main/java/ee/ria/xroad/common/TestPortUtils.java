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

import java.nio.file.Path;

@UtilityClass
public class TestPortUtils {

    private static final int BAND_START = 20_000;
    private static final int BAND_END_EXCLUSIVE = 30_000;
    private static final Path LOCK_DIR = Path.of("/tmp/xroad-test-ports");
    private static final Path EPHEMERAL_RANGE_FILE = Path.of("/proc/sys/net/ipv4/ip_local_port_range");

    private static final TestPortAllocator ALLOCATOR = createAllocator();

    /**
     * Get an available port that no other test JVM on this host gets. The port is not bound when returned.
     */
    public static Integer findRandomPort() {
        return ALLOCATOR.next();
    }

    private static TestPortAllocator createAllocator() {
        TestPortAllocator.requireOutsideEphemeralRange(BAND_START, BAND_END_EXCLUSIVE, EPHEMERAL_RANGE_FILE);
        return new TestPortAllocator(BAND_START, BAND_END_EXCLUSIVE, LOCK_DIR);
    }
}
