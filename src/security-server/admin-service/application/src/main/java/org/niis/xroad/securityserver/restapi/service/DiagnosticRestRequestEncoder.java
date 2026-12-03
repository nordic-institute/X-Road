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

import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.SecurityServerId;
import ee.ria.xroad.common.message.RestMessage;

import com.google.common.net.UrlEscapers;
import lombok.experimental.UtilityClass;
import org.niis.xroad.common.core.exception.XrdRuntimeException;

import java.util.Arrays;
import java.util.stream.Collectors;

import static org.niis.xroad.common.core.exception.ErrorCode.INVALID_REQUEST;

/**
 * Builds the REST path and X-Road identifier header values of the connection test request.
 * Every identifier part is percent-encoded as a single path segment.
 */
@UtilityClass
final class DiagnosticRestRequestEncoder {

    String listMethodsPath(ClientId targetClientId) {
        if (targetClientId.getSubsystemCode() == null) {
            throw XrdRuntimeException.systemException(INVALID_REQUEST, "Target client subsystem is required");
        }
        return "/r%d/%s/listMethods".formatted(RestMessage.PROTOCOL_VERSION, encodeParts(
                targetClientId.getXRoadInstance(),
                targetClientId.getMemberClass(),
                targetClientId.getMemberCode(),
                targetClientId.getSubsystemCode()));
    }

    String clientHeaderValue(ClientId clientId) {
        return clientId.getSubsystemCode() != null
                ? encodeParts(clientId.getXRoadInstance(), clientId.getMemberClass(), clientId.getMemberCode(),
                clientId.getSubsystemCode())
                : encodeParts(clientId.getXRoadInstance(), clientId.getMemberClass(), clientId.getMemberCode());
    }

    String securityServerHeaderValue(SecurityServerId securityServerId) {
        return encodeParts(securityServerId.getXRoadInstance(), securityServerId.getMemberClass(),
                securityServerId.getMemberCode(), securityServerId.getServerCode());
    }

    private String encodeParts(String... parts) {
        return Arrays.stream(parts)
                .map(DiagnosticRestRequestEncoder::encodePart)
                .collect(Collectors.joining("/"));
    }

    private String encodePart(String part) {
        return switch (part) {
            case "." -> "%2E";
            case ".." -> "%2E%2E";
            default -> UrlEscapers.urlPathSegmentEscaper().escape(part);
        };
    }
}
