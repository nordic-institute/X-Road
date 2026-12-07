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
package org.niis.xroad.confproxy.core.api.security;

import io.quarkus.vertx.http.runtime.filters.Filters;
import io.quarkus.vertx.http.runtime.security.SecurityHandlerPriorities;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpVersion;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.api.throttle.IpRateLimiter;
import org.niis.xroad.common.api.throttle.IpThrottlingFilterConfig;

import static org.niis.xroad.common.api.throttle.IpRateLimiter.HTTP_STATUS_TOO_MANY_REQUESTS;
import static org.niis.xroad.common.api.throttle.IpRateLimiter.TOO_MANY_REQUESTS_BODY;
import static org.niis.xroad.common.api.throttle.IpRateLimiter.TOO_MANY_REQUESTS_CONTENT_TYPE;

/**
 * Rate-limits the administration REST API per TCP peer address. The filter runs before
 * authentication on every HTTP listener, because all listeners share one router.
 * Requests outside the API path are not counted.
 */
@Slf4j
@Singleton
public class IpRateLimitRouteFilter {
    static final int FILTER_PRIORITY = SecurityHandlerPriorities.AUTHENTICATION + 50;

    private static final String API_PATH_PREFIX = "/api/";

    private final IpThrottlingFilterConfig config;
    private final IpRateLimiter rateLimiter;

    public IpRateLimitRouteFilter(IpThrottlingFilterConfig config) {
        this.config = config;
        this.rateLimiter = new IpRateLimiter(config);
    }

    void register(@Observes Filters filters) {
        if (isLimiting()) {
            filters.register(this::handle, FILTER_PRIORITY);
        } else {
            log.info("API request rate limiting is disabled");
        }
    }

    void handle(RoutingContext context) {
        if (isAllowed(context)) {
            context.next();
        } else {
            reject(context);
        }
    }

    private boolean isLimiting() {
        boolean anyLimitOn = config.getRateLimitRequestsPerSecond() > 0 || config.getRateLimitRequestsPerMinute() > 0;
        return config.isRateLimitEnabled() && anyLimitOn;
    }

    private boolean isAllowed(RoutingContext context) {
        String path = context.normalizedPath();
        if (path == null || !path.startsWith(API_PATH_PREFIX)) {
            return true;
        }
        SocketAddress remoteAddress = context.request().remoteAddress();
        String host = remoteAddress == null ? null : remoteAddress.hostAddress();
        return host == null || rateLimiter.tryAcquire(host);
    }

    private static void reject(RoutingContext context) {
        var response = context.response();
        response.setStatusCode(HTTP_STATUS_TOO_MANY_REQUESTS);
        response.putHeader(HttpHeaders.CONTENT_TYPE, TOO_MANY_REQUESTS_CONTENT_TYPE);
        if (isHttp1(context.request().version())) {
            response.putHeader(HttpHeaders.CONNECTION, HttpHeaders.CLOSE);
        }
        response.end(TOO_MANY_REQUESTS_BODY);
    }

    private static boolean isHttp1(HttpVersion version) {
        return version == HttpVersion.HTTP_1_0 || version == HttpVersion.HTTP_1_1;
    }
}
