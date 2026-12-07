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
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.http.HttpVersion;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.RoutingContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.api.throttle.IpThrottlingFilterConfig;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class IpRateLimitRouteFilterTest {

    private static final String API_PATH = "/api/v1/instances";
    private static final String HEALTH_PATH = "/q/health/ready";
    private static final String HOST_A = "10.0.0.1";
    private static final String HOST_B = "10.0.0.2";
    private static final String BODY = "{\"status\":429}";

    @Mock
    private IpThrottlingFilterConfig config;

    @Mock
    private RoutingContext context;

    @Mock
    private HttpServerRequest request;

    @Mock(answer = Answers.RETURNS_SELF)
    private HttpServerResponse response;

    @Mock
    private Filters filters;

    @BeforeEach
    void setUp() {
        lenient().when(config.isRateLimitEnabled()).thenReturn(true);
        lenient().when(config.getRateLimitRequestsPerSecond()).thenReturn(-1);
        lenient().when(config.getRateLimitRequestsPerMinute()).thenReturn(2);
        lenient().when(config.getRateLimitCacheSize()).thenReturn(100);
        lenient().when(config.getRateLimitExpireAfterAccessMinutes()).thenReturn(5);
        lenient().when(context.request()).thenReturn(request);
        lenient().when(context.response()).thenReturn(response);
        lenient().when(request.version()).thenReturn(HttpVersion.HTTP_1_1);
    }

    @Test
    void callsNextWhenUnderLimit() {
        var filter = new IpRateLimitRouteFilter(config);
        request(API_PATH, HOST_A, 1000);

        filter.handle(context);

        verify(context).next();
        verify(response, never()).setStatusCode(anyInt());
    }

    @Test
    void answers429AndStopsWhenOverLimit() {
        var filter = new IpRateLimitRouteFilter(config);
        exhaust(filter, HOST_A, 1000);
        request(API_PATH, HOST_A, 1000);

        filter.handle(context);

        verify(context, times(2)).next();
        verify(response).setStatusCode(429);
        verify(response).putHeader(HttpHeaders.CONTENT_TYPE, "application/json");
        verify(response).end(BODY);
    }

    @Test
    void sameHostWithDifferentPortsSharesOneBucket() {
        var filter = new IpRateLimitRouteFilter(config);
        request(API_PATH, HOST_A, 1000);
        filter.handle(context);
        request(API_PATH, HOST_A, 2000);
        filter.handle(context);
        request(API_PATH, HOST_A, 3000);

        filter.handle(context);

        verify(context, times(2)).next();
        verify(response).setStatusCode(429);
    }

    @Test
    void differentHostsAreIsolated() {
        var filter = new IpRateLimitRouteFilter(config);
        exhaust(filter, HOST_A, 1000);
        request(API_PATH, HOST_B, 1000);

        filter.handle(context);

        verify(context, times(3)).next();
        verify(response, never()).setStatusCode(anyInt());
    }

    @Test
    void countsApiPathsAndIgnoresOtherPaths() {
        var filter = new IpRateLimitRouteFilter(config);
        request(HEALTH_PATH, HOST_A, 1000);
        for (int i = 0; i < 5; i++) {
            filter.handle(context);
        }
        exhaust(filter, HOST_A, 1000);
        request(API_PATH, HOST_A, 1000);

        filter.handle(context);

        verify(context, times(7)).next();
        verify(response).setStatusCode(429);
    }

    @Test
    void passesThroughWhenRemoteAddressIsMissing() {
        var filter = new IpRateLimitRouteFilter(config);
        request(API_PATH, null, 0);
        for (int i = 0; i < 5; i++) {
            filter.handle(context);
        }

        verify(context, times(5)).next();
        verify(response, never()).setStatusCode(anyInt());
    }

    @Test
    void closesConnectionOnHttp1() {
        var filter = new IpRateLimitRouteFilter(config);
        exhaust(filter, HOST_A, 1000);
        request(API_PATH, HOST_A, 1000);

        filter.handle(context);

        verify(response).putHeader(HttpHeaders.CONNECTION, HttpHeaders.CLOSE);
    }

    @Test
    void doesNotSetConnectionHeaderOnHttp2() {
        var filter = new IpRateLimitRouteFilter(config);
        lenient().when(request.version()).thenReturn(HttpVersion.HTTP_2);
        exhaust(filter, HOST_A, 1000);
        request(API_PATH, HOST_A, 1000);

        filter.handle(context);

        verify(response).setStatusCode(429);
        verify(response, never()).putHeader(eq(HttpHeaders.CONNECTION), any(CharSequence.class));
    }

    @ParameterizedTest
    @CsvSource({"false,20,600", "true,-1,-1", "true,0,0"})
    void registersNoFilterWhenDisabledOrBothLimitsOff(boolean enabled, int perSecond, int perMinute) {
        lenient().when(config.isRateLimitEnabled()).thenReturn(enabled);
        lenient().when(config.getRateLimitRequestsPerSecond()).thenReturn(perSecond);
        lenient().when(config.getRateLimitRequestsPerMinute()).thenReturn(perMinute);
        var filter = new IpRateLimitRouteFilter(config);

        filter.register(filters);

        verify(filters, never()).register(any(), anyInt());
    }

    @ParameterizedTest
    @CsvSource({"-1,600", "20,-1"})
    void registersFilterWhenOneLimitIsOff(int perSecond, int perMinute) {
        lenient().when(config.getRateLimitRequestsPerSecond()).thenReturn(perSecond);
        lenient().when(config.getRateLimitRequestsPerMinute()).thenReturn(perMinute);
        var filter = new IpRateLimitRouteFilter(config);

        filter.register(filters);

        verify(filters).register(any(), eq(IpRateLimitRouteFilter.FILTER_PRIORITY));
    }

    private void exhaust(IpRateLimitRouteFilter filter, String host, int port) {
        request(API_PATH, host, port);
        filter.handle(context);
        filter.handle(context);
    }

    private void request(String path, String host, int port) {
        lenient().when(context.normalizedPath()).thenReturn(path);
        var address = host == null ? null : SocketAddress.inetSocketAddress(port, host);
        lenient().when(request.remoteAddress()).thenReturn(address);
    }
}
