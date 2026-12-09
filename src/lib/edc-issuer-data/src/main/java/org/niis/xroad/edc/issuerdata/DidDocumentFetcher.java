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

package org.niis.xroad.edc.issuerdata;

import jakarta.annotation.Nonnull;
import okhttp3.Request;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.iam.did.spi.document.Service;
import org.eclipse.edc.iam.did.web.resolution.WebDidResolver;
import org.eclipse.edc.spi.result.Result;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * DID documents, downloaded from their did:web URL and stored as received. A document is read the way
 * the stock resolver reads a response: at most {@link WebDidResolver#DEFAULT_MAX_RESPONSE_BYTES} of body, an
 * {@code id} equal to the requested DID, and no two service entries with the same id.
 */
public class DidDocumentFetcher implements IssuerDataFetcher<DidDocument> {

    private final IssuerDataDownload download;
    private final UnaryOperator<String> didUrlResolver;
    private final ObjectMapper mapper;

    public DidDocumentFetcher(EdcHttpClient httpClient, UnaryOperator<String> didUrlResolver, ObjectMapper mapper) {
        this.download = new IssuerDataDownload(httpClient);
        this.didUrlResolver = didUrlResolver;
        this.mapper = mapper;
    }

    @Override
    public IssuerDataKind kind() {
        return IssuerDataKind.DID;
    }

    @Override
    @Nonnull
    public Result<Download> download(String did) {
        try {
            var request = new Request.Builder().url(didUrlResolver.apply(did)).get().build();
            return download.get(request, "the DID document of " + did, WebDidResolver.DEFAULT_MAX_RESPONSE_BYTES);
        } catch (IllegalArgumentException e) {
            return Result.failure("Invalid DID key: " + e.getMessage());
        }
    }

    @Override
    @Nonnull
    public Result<DidDocument> parse(String did, String payload) {
        DidDocument document;
        try {
            document = mapper.readValue(payload, DidDocument.class);
        } catch (JacksonException e) {
            return Result.failure("DID document of %s is malformed: %s".formatted(did, e.getOriginalMessage()));
        }
        if (!did.equals(document.getId())) {
            return Result.failure("DID document id '%s' does not match the requested DID %s".formatted(document.getId(), did));
        }
        if (hasDuplicateServiceIds(did, document)) {
            return Result.failure("DID document of %s contains multiple service entries with the same id".formatted(did));
        }
        return Result.success(document);
    }

    private static boolean hasDuplicateServiceIds(String did, DidDocument document) {
        var serviceIds = document.getService().stream()
                .map(Service::getId)
                .filter(Objects::nonNull)
                .map(id -> id.startsWith(did) ? id : did + id)
                .toList();
        return serviceIds.stream().distinct().count() != serviceIds.size();
    }
}
