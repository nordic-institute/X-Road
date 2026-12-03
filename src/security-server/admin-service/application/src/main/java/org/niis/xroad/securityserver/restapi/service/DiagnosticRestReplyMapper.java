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

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.niis.xroad.securityserver.restapi.dto.ConnectionStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/**
 * Maps the reply of the REST connection test request to a {@link ConnectionStatus}.
 * An X-Road error is reported with its error code and message. Any other non-200 reply is reported
 * with the HTTP status only; the response body of the service is never part of the result.
 */
@UtilityClass
final class DiagnosticRestReplyMapper {
    static final String SERVICE_RESPONSE_ERROR = "service_response_error";

    private static final int HTTP_200 = 200;
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    ConnectionStatus toConnectionStatus(int httpStatus, String xRoadErrorHeader, String body) {
        if (httpStatus == HTTP_200) {
            return ConnectionStatus.ok();
        }
        if (StringUtils.isNotBlank(xRoadErrorHeader)) {
            var xRoadError = parseXRoadError(body);
            if (xRoadError != null) {
                return xRoadError;
            }
        }
        return ConnectionStatus.error(SERVICE_RESPONSE_ERROR, List.of(String.valueOf(httpStatus)));
    }

    private ConnectionStatus parseXRoadError(String body) {
        try {
            JsonNode json = MAPPER.readTree(body);
            if (json == null || !json.has("type")) {
                return null;
            }
            List<String> metadata = json.has("message") ? List.of(json.get("message").asString()) : List.of();
            return ConnectionStatus.error(json.get("type").asString(), metadata);
        } catch (JacksonException e) {
            return null;
        }
    }
}
