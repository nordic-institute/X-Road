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

import jakarta.annotation.Nullable;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpStatus;
import org.niis.xroad.securityserver.restapi.dto.ConnectionStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.niis.xroad.common.core.exception.ErrorCode.SERVICE_RESPONSE_ERROR;

/**
 * Maps the reply of the REST connection test request to a {@link ConnectionStatus}.
 * An X-Road error is reported with its error code and message. Any other non-200 reply is reported
 * with the HTTP status only; the response body of the service is never part of the result.
 */
@UtilityClass
class DiagnosticRestReplyMapper {
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    /**
     * The body supplier is called only for a non-200 reply that has a non-blank X-Road-Error header.
     */
    ConnectionStatus toConnectionStatus(int httpStatus, @Nullable String xRoadErrorHeader, Supplier<String> body) {
        if (httpStatus == HttpStatus.SC_OK) {
            return ConnectionStatus.ok();
        }
        Optional<ConnectionStatus> xRoadError = StringUtils.isNotBlank(xRoadErrorHeader)
                ? parseXRoadError(body.get())
                : Optional.empty();
        return xRoadError
                .orElseGet(() -> ConnectionStatus.error(SERVICE_RESPONSE_ERROR.code(), List.of(String.valueOf(httpStatus))));
    }

    private Optional<ConnectionStatus> parseXRoadError(@Nullable String body) {
        if (body == null) {
            return Optional.empty();
        }
        try {
            JsonNode json = MAPPER.readTree(body);
            String type = json.path("type").asString("");
            if (StringUtils.isBlank(type)) {
                return Optional.empty();
            }
            String message = json.path("message").asString("");
            List<String> metadata = StringUtils.isBlank(message) ? List.of() : List.of(message);
            return Optional.of(ConnectionStatus.error(type, metadata));
        } catch (JacksonException _) {
            return Optional.empty();
        }
    }
}
