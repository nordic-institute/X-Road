/*
 * The MIT License
 *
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

package org.niis.xroad.common.api.throttle;

import io.github.bucket4j.TimeMeter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class IpRateLimiterTest {

    private static final int LIMIT = 2;
    private static final String IP_A = "10.0.0.1";
    private static final String IP_B = "10.0.0.2";

    private final FakeTimeMeter timeMeter = new FakeTimeMeter();

    @Mock
    private IpThrottlingFilterConfig config;

    @Test
    void exhaustedBucketOfOneIpDoesNotBlockAnotherIp() {
        var limiter = limiter(-1, LIMIT);

        var results = Stream.of(IP_A, IP_A, IP_A, IP_B).map(limiter::tryAcquire).toList();

        assertThat(results).containsExactly(true, true, false, true);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0})
    void disabledPerSecondLimitDoesNotThrowAndPerMinuteLimitStillApplies(int perSecond) {
        var limiter = limiter(perSecond, LIMIT);

        assertThat(acquire(limiter, IP_A, LIMIT + 1)).containsExactly(true, true, false);
    }

    @Test
    void perSecondLimitAppliesAndRefillsAfterOneSecond() {
        var limiter = limiter(LIMIT, -1);

        var withinSecond = acquire(limiter, IP_A, LIMIT + 1);
        timeMeter.advance(1, TimeUnit.SECONDS);
        var afterSecond = acquire(limiter, IP_A, LIMIT + 1);

        assertThat(withinSecond).containsExactly(true, true, false);
        assertThat(afterSecond).containsExactly(true, true, false);
    }

    @ParameterizedTest
    @CsvSource({"-1,-1,false", "0,0,false", "-1,0,false", "1,-1,true", "-1,1,true", "1,1,true"})
    void hasLimitsIsTrueWhenEitherLimitIsAboveZero(int perSecond, int perMinute, boolean expected) {
        var limiter = limiter(perSecond, perMinute);

        assertThat(limiter.hasLimits()).isEqualTo(expected);
    }

    private IpRateLimiter limiter(int perSecond, int perMinute) {
        lenient().when(config.getRateLimitRequestsPerSecond()).thenReturn(perSecond);
        lenient().when(config.getRateLimitRequestsPerMinute()).thenReturn(perMinute);
        lenient().when(config.getRateLimitCacheSize()).thenReturn(100);
        lenient().when(config.getRateLimitExpireAfterAccessMinutes()).thenReturn(5);
        return new IpRateLimiter(config, timeMeter);
    }

    private static List<Boolean> acquire(IpRateLimiter limiter, String ip, int times) {
        return Stream.generate(() -> limiter.tryAcquire(ip)).limit(times).toList();
    }

    private static final class FakeTimeMeter implements TimeMeter {
        private long nanos;

        void advance(long amount, TimeUnit unit) {
            nanos += unit.toNanos(amount);
        }

        @Override
        public long currentTimeNanos() {
            return nanos;
        }

        @Override
        public boolean isWallClockBased() {
            return false;
        }
    }
}
