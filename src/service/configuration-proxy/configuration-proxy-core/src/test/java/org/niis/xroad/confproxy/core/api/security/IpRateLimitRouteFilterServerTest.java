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

import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;
import io.vertx.ext.web.Router;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.api.throttle.IpThrottlingFilterConfig;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class IpRateLimitRouteFilterServerTest {

    private static final String API_PATH = ApiKeyAuthenticationMechanism.API_PATH_PREFIX + "v1/instances";
    private static final int READ_TIMEOUT_MILLIS = 5000;
    private static final String KEEP_ALIVE_REQUEST = "GET " + API_PATH + " HTTP/1.1\r\n"
            + "Host: localhost\r\n"
            + "Connection: keep-alive\r\n"
            + "\r\n";

    @Mock
    private IpThrottlingFilterConfig config;

    private Vertx vertx;
    private HttpServer server;

    @BeforeEach
    void startServer() throws Exception {
        lenient().when(config.getRateLimitRequestsPerSecond()).thenReturn(-1);
        lenient().when(config.getRateLimitRequestsPerMinute()).thenReturn(1);
        lenient().when(config.getRateLimitCacheSize()).thenReturn(100);
        lenient().when(config.getRateLimitExpireAfterAccessMinutes()).thenReturn(5);
        var filter = new IpRateLimitRouteFilter(config);

        vertx = Vertx.vertx();
        var router = Router.router(vertx);
        router.route().handler(filter::handle);
        router.route().handler(context -> context.response().setStatusCode(200).end("ok"));
        server = vertx.createHttpServer()
                .requestHandler(router)
                .listen(0, "127.0.0.1")
                .toCompletionStage().toCompletableFuture().get(READ_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    }

    @AfterEach
    void stopServer() throws Exception {
        vertx.close().toCompletionStage().toCompletableFuture().get(READ_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    }

    @Test
    void closesTheHttp1ConnectionAfterThe429EvenWhenTheClientAsksForKeepAlive() throws IOException {
        try (var socket = new Socket(InetAddress.getLoopbackAddress(), server.actualPort())) {
            socket.setSoTimeout(READ_TIMEOUT_MILLIS);
            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();

            out.write(KEEP_ALIVE_REQUEST.getBytes(StandardCharsets.US_ASCII));
            out.flush();
            var allowed = readUntilBodyComplete(in, "ok");

            out.write(KEEP_ALIVE_REQUEST.getBytes(StandardCharsets.US_ASCII));
            out.flush();
            var rejected = readUntilEndOfStream(in);

            assertThat(allowed).startsWith("HTTP/1.1 200");
            assertThat(rejected)
                    .startsWith("HTTP/1.1 429")
                    .containsIgnoringCase("connection: close")
                    .containsIgnoringCase("content-type: application/json;charset=utf-8")
                    .endsWith("{\"status\":429}");
        }
    }

    private static String readUntilBodyComplete(InputStream in, String bodyEnd) throws IOException {
        var buffer = new ByteArrayOutputStream();
        int read;
        while (!buffer.toString(StandardCharsets.US_ASCII).endsWith(bodyEnd) && (read = in.read()) != -1) {
            buffer.write(read);
        }
        return buffer.toString(StandardCharsets.US_ASCII);
    }

    private static String readUntilEndOfStream(InputStream in) throws IOException {
        return new String(in.readAllBytes(), StandardCharsets.US_ASCII);
    }
}
