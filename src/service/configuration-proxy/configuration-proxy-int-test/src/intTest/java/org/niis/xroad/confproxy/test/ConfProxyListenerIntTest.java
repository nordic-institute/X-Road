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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.niis.xroad.test.apitest.core.junit.Step;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.confproxy.test.container.ConfProxyIntTestContainerSetup.CONFIGURATION_PROXY;
import static org.niis.xroad.confproxy.test.container.ConfProxyIntTestContainerSetup.Port.PLAIN_HTTP;

/**
 * 0050 - Configuration Proxy: network listeners. The proxy serves its REST API and health endpoints only
 * over HTTPS 4000; the plain HTTP port of the container profile is closed.
 */
@Order(50)
class ConfProxyListenerIntTest extends AbstractConfProxyIntTest {

    private static final int CURL_EXIT_COULDNT_CONNECT = 7;

    @Test
    @DisplayName("Plain HTTP port 4099 is closed and HTTPS health answers")
    void plainHttpPortIsClosedAndHttpsHealthAnswers() {
        var plainHttp = Step.when("a plain HTTP connection to port %d is attempted inside the container".formatted(PLAIN_HTTP),
                () -> containerSetup.execInContainer(CONFIGURATION_PROXY, "curl", "-s", "-o", "/dev/null",
                        "http://localhost:%d/q/health/live".formatted(PLAIN_HTTP)));
        Step.then("the plain HTTP connection is refused",
                () -> assertThat(plainHttp.getExitCode())
                        .as("plain HTTP port %d accepted a connection", PLAIN_HTTP)
                        .isEqualTo(CURL_EXIT_COULDNT_CONNECT));

        var statusCode = Step.when("the liveness endpoint is called over HTTPS 4000",
                () -> RestAssuredFactory.given().get(containerSetup.httpsBaseUrl() + "/q/health/live").statusCode());
        Step.then("the HTTPS liveness response is 200", () -> assertThat(statusCode).isEqualTo(HTTP_OK));
    }
}
