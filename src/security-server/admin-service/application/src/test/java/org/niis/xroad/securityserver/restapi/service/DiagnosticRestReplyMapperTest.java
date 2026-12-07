/*
 * The MIT License
 *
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
package org.niis.xroad.securityserver.restapi.service;

import ee.ria.xroad.common.DiagnosticStatus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.common.core.exception.ErrorCode.SERVICE_RESPONSE_ERROR;

class DiagnosticRestReplyMapperTest {

    private static final String MARKER = "marker-from-service-body";

    @Test
    void status200IsOk() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(200, null, () -> "{\"note\":\"" + MARKER + "\"}");

        assertThat(status.getStatus()).isEqualTo(DiagnosticStatus.OK);
        assertThat(status.getErrorCode()).isNull();
        assertThat(status.getErrorMetadata()).isEmpty();
    }

    @Test
    void unparsableBodyWithXRoadErrorShowsOnlyHttpStatus() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "server.serverproxy.service_failed",
                () -> "{\"type\": " + MARKER);

        assertThat(status.getStatus()).isEqualTo(DiagnosticStatus.ERROR);
        assertThat(status.getErrorCode()).isEqualTo(SERVICE_RESPONSE_ERROR.code());
        assertThat(status.getErrorMetadata()).containsExactly("500");
        assertThat(status.toString()).doesNotContain(MARKER);
    }

    @Test
    void xRoadErrorKeepsTypeAsCodeAndMessageAsMetadata() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "server.serverproxy.access_denied",
                () -> "{\"type\":\"server.serverproxy.access_denied\",\"message\":\"Request is not allowed\"}");

        assertThat(status.getStatus()).isEqualTo(DiagnosticStatus.ERROR);
        assertThat(status.getErrorCode()).isEqualTo("server.serverproxy.access_denied");
        assertThat(status.getErrorMetadata()).containsExactly("Request is not allowed");
    }

    @Test
    void xRoadErrorWithoutTypeShowsOnlyHttpStatus() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "server.serverproxy.access_denied",
                () -> "{\"message\":\"" + MARKER + "\"}");

        assertThat(status.getErrorCode()).isEqualTo(SERVICE_RESPONSE_ERROR.code());
        assertThat(status.getErrorMetadata()).containsExactly("500");
        assertThat(status.toString()).doesNotContain(MARKER);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void xRoadErrorWithNullOrBlankTypeShowsOnlyHttpStatus(String type) {
        var typeJson = type == null ? "null" : "\"" + type + "\"";
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "server.serverproxy.access_denied",
                () -> "{\"type\":" + typeJson + ",\"message\":\"" + MARKER + "\"}");

        assertThat(status.getStatus()).isEqualTo(DiagnosticStatus.ERROR);
        assertThat(status.getErrorCode()).isEqualTo(SERVICE_RESPONSE_ERROR.code());
        assertThat(status.getErrorMetadata()).containsExactly("500");
        assertThat(status.toString()).doesNotContain(MARKER);
    }

    @Test
    void xRoadErrorWithoutMessageHasNoMetadata() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "server.serverproxy.access_denied",
                () -> "{\"type\":\"server.serverproxy.access_denied\"}");

        assertThat(status.getStatus()).isEqualTo(DiagnosticStatus.ERROR);
        assertThat(status.getErrorCode()).isEqualTo("server.serverproxy.access_denied");
        assertThat(status.getErrorMetadata()).isEmpty();
    }

    @Test
    void xRoadErrorWithNullMessageHasNoMetadata() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "server.serverproxy.access_denied",
                () -> "{\"type\":\"server.serverproxy.access_denied\",\"message\":null}");

        assertThat(status.getStatus()).isEqualTo(DiagnosticStatus.ERROR);
        assertThat(status.getErrorCode()).isEqualTo("server.serverproxy.access_denied");
        assertThat(status.getErrorMetadata()).isEmpty();
    }

    @Test
    void blankXRoadErrorHeaderIgnoresBody() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "  ",
                () -> "{\"type\":\"" + MARKER + "\",\"message\":\"" + MARKER + "\"}");

        assertThat(status.getErrorCode()).isEqualTo(SERVICE_RESPONSE_ERROR.code());
        assertThat(status.getErrorMetadata()).containsExactly("500");
        assertThat(status.toString()).doesNotContain(MARKER);
    }

    @Test
    void nullBodyWithXRoadErrorShowsOnlyHttpStatus() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(500, "server.serverproxy.access_denied", () -> null);

        assertThat(status.getErrorCode()).isEqualTo(SERVICE_RESPONSE_ERROR.code());
        assertThat(status.getErrorMetadata()).containsExactly("500");
    }

    @Test
    void bodyIsNotReadWithoutXRoadErrorHeader() {
        var status = DiagnosticRestReplyMapper.toConnectionStatus(502, null, () -> {
            throw new AssertionError("body must not be read");
        });

        assertThat(status.getErrorCode()).isEqualTo(SERVICE_RESPONSE_ERROR.code());
    }
}
