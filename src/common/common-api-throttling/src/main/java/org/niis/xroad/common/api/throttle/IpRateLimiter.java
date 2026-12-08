/*
 *  The MIT License
 *  Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 *  Copyright (c) 2018 Estonian Information System Authority (RIA),
 *  Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 *  Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in
 *  all copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 *  THE SOFTWARE.
 */
package org.niis.xroad.common.api.throttle;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.TimeMeter;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Framework-neutral per-IP request rate limiter. Keeps one token bucket per client address.
 * A requests-per-second or requests-per-minute limit of 0 or less switches that bandwidth off.
 */
@Slf4j
public class IpRateLimiter {
    public static final int HTTP_STATUS_TOO_MANY_REQUESTS = 429;
    public static final String TOO_MANY_REQUESTS_CONTENT_TYPE = "application/json";
    public static final String TOO_MANY_REQUESTS_BODY = "{\"status\":429}";

    private final IpThrottlingFilterConfig config;
    private final TimeMeter timeMeter;
    private final LoadingCache<String, Bucket> bucketCache;

    public IpRateLimiter(IpThrottlingFilterConfig config) {
        this(config, TimeMeter.SYSTEM_MILLISECONDS);
    }

    IpRateLimiter(IpThrottlingFilterConfig config, TimeMeter timeMeter) {
        this.config = config;
        this.timeMeter = timeMeter;
        bucketCache = CacheBuilder.newBuilder()
                .maximumSize(config.getRateLimitCacheSize())
                .expireAfterAccess(config.getRateLimitExpireAfterAccessMinutes(), TimeUnit.MINUTES)
                .build(CacheLoader.from(this::createStandardBucket));
    }

    /**
     * @return {@code true} if at least one of the requests-per-second and requests-per-minute limits is above 0
     */
    public boolean hasLimits() {
        return config.getRateLimitRequestsPerSecond() > 0 || config.getRateLimitRequestsPerMinute() > 0;
    }

    /**
     * Takes one token from the bucket of the given address.
     *
     * @param ip client address the bucket is keyed on
     * @return {@code true} if the request is within the limits, {@code false} if it must be rejected
     */
    public boolean tryAcquire(String ip) {
        if (bucketCache.getUnchecked(ip).tryConsume(1)) {
            return true;
        }
        log.warn("Request rate limit exceeded for ip {}, responding with 429 TOO_MANY_REQUESTS", ip);
        return false;
    }

    private Bucket createStandardBucket() {
        var builder = Bucket.builder().withCustomTimePrecision(timeMeter);
        if (config.getRateLimitRequestsPerSecond() > 0) {
            builder.addLimit(createBandwidth(config.getRateLimitRequestsPerSecond(), Duration.ofSeconds(1)));
        }
        if (config.getRateLimitRequestsPerMinute() > 0) {
            builder.addLimit(createBandwidth(config.getRateLimitRequestsPerMinute(), Duration.ofMinutes(1)));
        }

        log.info("API access rate limiting initialized with {} req/sec and {} req/min",
                config.getRateLimitRequestsPerSecond(),
                config.getRateLimitRequestsPerMinute());
        return builder.build();
    }

    private static Bandwidth createBandwidth(long capacity, Duration period) {
        return Bandwidth.builder()
                .capacity(capacity)
                .refillGreedy(capacity, period)
                .build();
    }
}
