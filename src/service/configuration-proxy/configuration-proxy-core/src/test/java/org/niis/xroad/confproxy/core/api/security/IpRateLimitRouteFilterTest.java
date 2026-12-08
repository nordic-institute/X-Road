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

package org.niis.xroad.confproxy.core.api.security;

import io.quarkus.vertx.http.runtime.filters.Filters;
import io.quarkus.vertx.http.runtime.security.SecurityHandlerPriorities;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.http.HttpConnection;
import io.vertx.core.http.HttpHeaders;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.http.HttpVersion;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.RoutingContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.api.throttle.IpThrottlingFilterConfig;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IpRateLimitRouteFilterTest {

    private static final int LIMIT = 2;
    private static final String API_PATH = ApiKeyAuthenticationMechanism.API_PATH_PREFIX + "v1/instances";
    private static final String HEALTH_PATH = "/q/health/ready";
    private static final String HOST_A = "10.0.0.1";
    private static final String HOST_B = "10.0.0.2";
    private static final String HOST_C = "10.0.0.3";
    private static final String BODY = "{\"status\":429}";

    @Mock
    private IpThrottlingFilterConfig config;

    @Mock
    private RoutingContext context;

    @Mock
    private HttpServerRequest request;

    @Mock
    private HttpConnection connection;

    @Mock
    private HttpServerResponse response;

    @Mock
    private Filters filters;

    @Captor
    private ArgumentCaptor<Handler<RoutingContext>> handlerCaptor;

    @Test
    void callsNextWhenUnderLimit() {
        var filter = filterLimitedPerMinute();
        apiRequest(HOST_A, 1000);

        filter.handle(context);

        verify(context).next();
        verify(response, never()).setStatusCode(anyInt());
    }

    @Test
    void answers429AndStopsWhenOverLimit() {
        var filter = filterLimitedPerMinute();
        expectRejectionOver(HttpVersion.HTTP_1_1);
        exhaust(filter, HOST_A, 1000);
        apiRequest(HOST_A, 1000);

        filter.handle(context);

        verify(context, times(LIMIT)).next();
        verify(response).setStatusCode(429);
        verify(response).putHeader(HttpHeaders.CONTENT_TYPE, "application/json;charset=utf-8");
        verify(response).end(BODY);
    }

    @Test
    void sameHostWithDifferentPortsSharesOneBucket() {
        var filter = filterLimitedPerMinute();
        expectRejectionOver(HttpVersion.HTTP_1_1);
        apiRequest(HOST_A, 1000);
        filter.handle(context);
        apiRequest(HOST_A, 2000);
        filter.handle(context);
        apiRequest(HOST_A, 3000);

        filter.handle(context);

        verify(context, times(LIMIT)).next();
        verify(response).setStatusCode(429);
    }

    @Test
    void differentHostsAreIsolated() {
        var filter = filterLimitedPerMinute();
        exhaust(filter, HOST_A, 1000);
        apiRequest(HOST_B, 1000);

        filter.handle(context);

        verify(context, times(LIMIT + 1)).next();
        verify(response, never()).setStatusCode(anyInt());
    }

    @Test
    void keysOnTheConnectionPeerNotOnTheRequestRemoteAddress() {
        var filter = filterLimitedPerMinute();
        expectRejectionOver(HttpVersion.HTTP_1_1);
        apiRequest(HOST_A, 1000);
        lenient().when(request.remoteAddress()).thenReturn(
                SocketAddress.inetSocketAddress(1000, HOST_B),
                SocketAddress.inetSocketAddress(1000, HOST_C),
                SocketAddress.inetSocketAddress(1000, "10.0.0.4"));

        filter.handle(context);
        filter.handle(context);
        filter.handle(context);

        verify(context, times(LIMIT)).next();
        verify(response).setStatusCode(429);
        verify(request, never()).remoteAddress();
    }

    @Test
    void countsApiPathsAndIgnoresOtherPaths() {
        var filter = filterLimitedPerMinute();
        expectRejectionOver(HttpVersion.HTTP_1_1);
        when(context.normalizedPath()).thenReturn(HEALTH_PATH);
        for (int i = 0; i < LIMIT + 3; i++) {
            filter.handle(context);
        }
        exhaust(filter, HOST_A, 1000);
        apiRequest(HOST_A, 1000);

        filter.handle(context);

        verify(context, times(2 * LIMIT + 3)).next();
        verify(response).setStatusCode(429);
    }

    @Test
    void passesThroughWhenRemoteAddressIsMissing() {
        var filter = newFilter();
        when(context.normalizedPath()).thenReturn(API_PATH);
        when(context.request()).thenReturn(request);
        when(request.connection()).thenReturn(connection);
        for (int i = 0; i < LIMIT + 3; i++) {
            filter.handle(context);
        }

        verify(context, times(LIMIT + 3)).next();
        verify(response, never()).setStatusCode(anyInt());
    }

    @Test
    void closesConnectionOnHttp1() {
        var filter = filterLimitedPerMinute();
        expectRejectionOver(HttpVersion.HTTP_1_1);
        exhaust(filter, HOST_A, 1000);
        apiRequest(HOST_A, 1000);

        filter.handle(context);

        verify(response).putHeader(HttpHeaders.CONNECTION, HttpHeaders.CLOSE);
        verify(response).close();
    }

    @Test
    void doesNotSetConnectionHeaderOnHttp2() {
        var filter = filterLimitedPerMinute();
        expectRejectionOver(HttpVersion.HTTP_2);
        exhaust(filter, HOST_A, 1000);
        apiRequest(HOST_A, 1000);

        filter.handle(context);

        verify(response).setStatusCode(429);
        verify(response, never()).putHeader(eq(HttpHeaders.CONNECTION), any(CharSequence.class));
        verify(response, never()).close();
    }

    @Test
    void registersNoFilterWhenDisabled() {
        var filter = newFilter();
        when(config.isRateLimitEnabled()).thenReturn(false);

        filter.register(filters);

        verify(filters, never()).register(any(), anyInt());
    }

    @ParameterizedTest
    @CsvSource({"-1,-1", "0,0", "-1,0"})
    void registersNoFilterWhenBothLimitsOff(int perSecond, int perMinute) {
        var filter = newFilter();
        when(config.isRateLimitEnabled()).thenReturn(true);
        when(config.getRateLimitRequestsPerSecond()).thenReturn(perSecond);
        when(config.getRateLimitRequestsPerMinute()).thenReturn(perMinute);

        filter.register(filters);

        verify(filters, never()).register(any(), anyInt());
    }

    @Test
    void registersFilterThatRunsBeforeAuthenticationAndRejectsOverTheLimit() {
        var filter = newFilter();
        when(config.isRateLimitEnabled()).thenReturn(true);
        when(config.getRateLimitRequestsPerSecond()).thenReturn(-1);
        when(config.getRateLimitRequestsPerMinute()).thenReturn(LIMIT);
        expectRejectionOver(HttpVersion.HTTP_1_1);
        apiRequest(HOST_A, 1000);

        filter.register(filters);

        verify(filters).register(handlerCaptor.capture(), eq(IpRateLimitRouteFilter.FILTER_PRIORITY));
        assertTrue(IpRateLimitRouteFilter.FILTER_PRIORITY > SecurityHandlerPriorities.AUTHENTICATION);
        var registered = handlerCaptor.getValue();
        for (int i = 0; i <= LIMIT; i++) {
            registered.handle(context);
        }
        verify(context, times(LIMIT)).next();
        verify(response).setStatusCode(429);
    }

    private IpRateLimitRouteFilter newFilter() {
        when(config.getRateLimitCacheSize()).thenReturn(100);
        when(config.getRateLimitExpireAfterAccessMinutes()).thenReturn(5);
        return new IpRateLimitRouteFilter(config);
    }

    private IpRateLimitRouteFilter filterLimitedPerMinute() {
        when(config.getRateLimitRequestsPerSecond()).thenReturn(-1);
        when(config.getRateLimitRequestsPerMinute()).thenReturn(LIMIT);
        return newFilter();
    }

    private void expectRejectionOver(HttpVersion version) {
        when(context.response()).thenReturn(response);
        when(request.version()).thenReturn(version);
        when(response.end(BODY)).thenReturn(Future.succeededFuture());
    }

    private void exhaust(IpRateLimitRouteFilter filter, String host, int port) {
        apiRequest(host, port);
        for (int i = 0; i < LIMIT; i++) {
            filter.handle(context);
        }
    }

    private void apiRequest(String host, int port) {
        when(context.normalizedPath()).thenReturn(API_PATH);
        when(context.request()).thenReturn(request);
        when(request.connection()).thenReturn(connection);
        when(connection.remoteAddress()).thenReturn(SocketAddress.inetSocketAddress(port, host));
    }
}
