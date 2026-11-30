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
package org.niis.xroad.edc.didweb;

import lombok.RequiredArgsConstructor;
import okhttp3.Request;
import okhttp3.Response;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.iam.did.spi.resolution.DidResolver;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.jetbrains.annotations.NotNull;
import org.niis.xroad.ds.identity.DidWebMapping;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.List;

import static org.eclipse.edc.http.spi.FallbackFactories.retryWhenStatusNot2xxOr4xx;

/**
 * Resolves a {@code did:web} DID with the address rule of {@link DidWebMapping}: the escapes of a path segment stay
 * in the request URL. It replaces the stock {@code WebDidResolver}, which unescapes the whole DID and so asks for
 * the wrong address when a member code has escaped characters. The resolved document must carry the requested DID
 * as its {@code id}.
 */
@RequiredArgsConstructor
public class XRoadWebDidResolver implements DidResolver {

    private static final String DID_METHOD = "web";

    private final EdcHttpClient httpClient;
    private final boolean useHttps;
    private final ObjectMapper mapper;
    private final Monitor monitor;

    @Override
    public @NotNull String getMethod() {
        return DID_METHOD;
    }

    @Override
    @NotNull
    public Result<DidDocument> resolve(String didKey) {
        return fetch(didKey).compose(document -> didKey.equals(document.getId())
                ? Result.success(document)
                : Result.failure("DID document id '%s' differs from the requested DID %s"
                        .formatted(document.getId(), didKey)));
    }

    /**
     * Fetches and parses the DID document without comparing its {@code id} to the requested DID, for a caller that
     * reports an id mismatch apart from other failures.
     */
    @NotNull
    public Result<DidDocument> fetch(String didKey) {
        Request request;
        try {
            request = new Request.Builder().url(DidWebMapping.documentUrl(didKey, useHttps)).get().build();
        } catch (IllegalArgumentException e) {
            monitor.warning("Invalid DID key: " + didKey, e);
            return Result.failure("Invalid DID key: " + e.getMessage());
        }
        return httpClient.execute(request, List.of(retryWhenStatusNot2xxOr4xx()),
                response -> toDidDocument(didKey, response));
    }

    private Result<DidDocument> toDidDocument(String didKey, Response response) {
        if (response.code() != HttpURLConnection.HTTP_OK) {
            return Result.failure("Error resolving DID: %s. HTTP Code was: %s".formatted(didKey, response.code()));
        }
        try (var body = response.body()) {
            if (body == null) {
                return Result.failure("DID response contained an empty body: " + didKey);
            }
            return Result.success(mapper.readValue(body.string(), DidDocument.class));
        } catch (IOException | JacksonException e) {
            monitor.warning("Error resolving DID: " + didKey, e);
            return Result.failure("Error resolving DID: " + e.getMessage());
        }
    }
}
