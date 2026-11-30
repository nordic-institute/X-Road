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

import okhttp3.HttpUrl;
import okhttp3.Request;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.iam.did.spi.resolution.DidResolver;
import org.eclipse.edc.iam.did.web.resolution.WebDidResolver;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StockWebDidParityTest {

    private static final List<String> DIDS_WITHOUT_ESCAPED_MEMBER_CODE = List.of(
            "did:web:ss0.example.org",
            "did:web:ss0.example.org%3A7183",
            "did:web:ss0.example.org:v1:DEV:COM:222",
            "did:web:ss0.example.org%3A7183:v1:DEV:COM:222",
            "did:web:ss0.example.org%3A7183:v1:DEV:COM:222:TESTSERVICE");

    private static final List<String> NOT_RESOLVABLE_DIDS = List.of(
            "did:key:z6MkhaXgBZDvotDkL5257faiztiGiC2QtKLGpbnnEGta2doK",
            "urn:web:ss0.example.org",
            "did:web:ss0.example.org:",
            "did:web:ss0 example.org");

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRequestTheUrlOfTheStockResolverForEveryDidWithoutEscapedMemberCode(boolean useHttps) {
        for (var did : DIDS_WITHOUT_ESCAPED_MEMBER_CODE) {
            var stock = requestedUrls(did, new WebDidResolverFactory(useHttps, true));
            var ours = requestedUrls(did, new WebDidResolverFactory(useHttps, false));

            assertThat(stock).as(did).hasSize(1);
            assertThat(ours).as(did).isEqualTo(stock);
        }
    }

    @ParameterizedTest
    @CsvSource(value = {
            "did:web:ss0.example.org:v1:DEV:COM:222%28A%29 | /v1/DEV/COM/222(A)/did.json | | /v1/DEV/COM/222%28A%29/did.json",
            "did:web:ss0.example.org:v1:DEV:COM:222%3FB | /v1/DEV/COM/222 | B/did.json | /v1/DEV/COM/222%3FB/did.json"},
            delimiter = '|')
    void shouldKeepTheEscapesOfTheMemberCodeWhereTheStockResolverUnescapesThem(
            String did, String stockPath, String stockQuery, String ourPath) {
        var stock = requestedUrl(did, new WebDidResolverFactory(true, true));
        var ours = requestedUrl(did, new WebDidResolverFactory(true, false));

        assertThat(stock.encodedPath()).as("stock path").isEqualTo(stockPath);
        assertThat(stock.encodedQuery()).as("stock query").isEqualTo(stockQuery);
        assertThat(ours.encodedPath()).as("X-Road path").isEqualTo(ourPath);
        assertThat(ours.encodedQuery()).as("X-Road query").isNull();
        assertThat(ours.toString()).isNotEqualTo(stock.toString());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldMakeNoRequestForEveryDidTheStockResolverCannotResolve(boolean useHttps) {
        for (var did : NOT_RESOLVABLE_DIDS) {
            var stock = requestedUrls(did, new WebDidResolverFactory(useHttps, true));
            var ours = requestedUrls(did, new WebDidResolverFactory(useHttps, false));

            assertThat(stock).as(did).isEmpty();
            assertThat(ours).as(did).isEmpty();
        }
    }

    private static HttpUrl requestedUrl(String did, WebDidResolverFactory factory) {
        var urls = requestedUrls(did, factory);
        assertThat(urls).as(did).hasSize(1);
        return HttpUrl.get(urls.getFirst());
    }

    private static List<String> requestedUrls(String did, WebDidResolverFactory factory) {
        var httpClient = mock(EdcHttpClient.class);
        var urls = new ArrayList<String>();
        when(httpClient.<DidDocument>execute(any(Request.class), anyList(), any())).thenAnswer(invocation -> {
            Request request = invocation.getArgument(0);
            urls.add(request.url().toString());
            return Result.failure("recorded");
        });

        var result = factory.create(httpClient, JsonMapper.builder().build()).resolve(did);

        assertThat(result.failed()).as(did).isTrue();
        return urls;
    }

    private record WebDidResolverFactory(boolean useHttps, boolean stock) {

        DidResolver create(EdcHttpClient httpClient, ObjectMapper mapper) {
            var monitor = mock(Monitor.class);
            return stock
                    ? new WebDidResolver(httpClient, useHttps, mapper, monitor)
                    : new XRoadWebDidResolver(httpClient, useHttps, mapper, monitor);
        }
    }
}
