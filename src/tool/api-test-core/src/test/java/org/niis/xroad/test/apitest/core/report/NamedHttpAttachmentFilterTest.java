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
package org.niis.xroad.test.apitest.core.report;

import com.sun.net.httpserver.HttpServer;
import io.qameta.allure.Allure;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AllureResultsWriter;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.model.TestResultContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NamedHttpAttachmentFilterTest {

    private static final String PASSWORD = "per-run-Pa55word-value";

    private final List<String> attachments = new ArrayList<>();
    private AllureLifecycle originalLifecycle;
    private HttpServer server;

    @BeforeEach
    void setUp() throws IOException {
        originalLifecycle = Allure.getLifecycle();
        var lifecycle = new AllureLifecycle(new CapturingWriter(attachments));
        Allure.setLifecycle(lifecycle);
        var testResult = new TestResult().setUuid("filter-test");
        lifecycle.scheduleTestCase(testResult);
        lifecycle.startTestCase(testResult.getUuid());

        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/login", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
        Allure.setLifecycle(originalLifecycle);
    }

    @Test
    void loginFormAttachmentMasksThePasswordAndKeepsTheUserName() {
        var response = RestAssuredFactory.given()
                .formParam("username", "xrd")
                .formParam("password", PASSWORD)
                .post("http://127.0.0.1:" + server.getAddress().getPort() + "/login");

        assertThat(response.getStatusCode()).isEqualTo(200);
        assertThat(attachments).isNotEmpty();
        assertThat(String.join("\n", attachments))
                .contains("username: xrd")
                .contains("password: [ MASKED ]")
                .doesNotContain(PASSWORD);
    }

    private record CapturingWriter(List<String> attachments) implements AllureResultsWriter {

        @Override
        public void write(TestResult testResult) {
            // results are not inspected
        }

        @Override
        public void write(TestResultContainer testResultContainer) {
            // results are not inspected
        }

        @Override
        public void write(String source, InputStream attachment) {
            try (attachment) {
                attachments.add(new String(attachment.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
