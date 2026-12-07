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
package org.niis.xroad.confproxy.test;

import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.niis.xroad.test.apitest.core.junit.Step;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 0400 - Configuration Proxy: per-IP rate limit of the REST API. The stack keeps the default limit of
 * 20 requests per second. The limit is keyed on the TCP peer address, so every request of the test JVM
 * shares one bucket. Runs last because the burst exhausts that bucket for about a second, and requests
 * of later classes would be answered with 429.
 */
@Order(400)
class ConfProxyRateLimitIntTest extends AbstractConfProxyIntTest {

    private static final int HTTP_TOO_MANY_REQUESTS = 429;
    private static final int BURST_SIZE = 60;

    @Test
    @DisplayName("Burst of invalid-key requests over HTTPS is limited")
    void burstOfInvalidKeyRequestsIsLimited() {
        var responses = Step.when("a concurrent burst of requests with an invalid API key is sent over HTTPS",
                this::sendConcurrentBurst);

        Step.then("every response is 401 or 429", () -> {
            assertThat(responses).extracting(Response::statusCode).containsOnly(HTTP_UNAUTHORIZED, HTTP_TOO_MANY_REQUESTS);
        });
        Step.and("at least one 429 carries the status body", () -> {
            assertThat(rejectedBodies(responses))
                    .isNotEmpty()
                    .allSatisfy(body -> assertThat(body).isEqualToIgnoringWhitespace("{\"status\":429}"));
        });
    }

    private List<Response> sendConcurrentBurst() {
        try (var executor = Executors.newFixedThreadPool(BURST_SIZE)) {
            var futures = IntStream.range(0, BURST_SIZE)
                    .mapToObj(_ -> CompletableFuture.supplyAsync(this::sendInvalidKeyRequest, executor))
                    .toList();
            return futures.stream().map(CompletableFuture::join).toList();
        }
    }

    private Response sendInvalidKeyRequest() {
        return RestAssuredFactory.givenSilent()
                .header("Authorization", "X-Road-ApiKey token=invalid")
                .get(containerSetup.httpsApiBaseUrl() + "/v1/instances");
    }

    private static List<String> rejectedBodies(List<Response> responses) {
        return responses.stream()
                .filter(response -> response.statusCode() == HTTP_TOO_MANY_REQUESTS)
                .map(Response::asString)
                .toList();
    }
}
