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

import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.iam.did.spi.document.DidDocument;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class XRoadWebDidResolverTest {

    private static final String DID = "did:web:ss0.example.org%3A7183:v1:DEV:COM:222%3FB";
    private static final String DOCUMENT_URL = "https://ss0.example.org:7183/v1/DEV/COM/222%3FB/did.json";

    private final EdcHttpClient httpClient = mock(EdcHttpClient.class);
    private final Monitor monitor = mock(Monitor.class);
    private final List<Request> requests = new ArrayList<>();
    private final XRoadWebDidResolver resolver =
            new XRoadWebDidResolver(httpClient, true, JsonMapper.builder().build(), monitor);

    @Test
    void shouldRequestTheDocumentUrlWithTheEscapesOfTheMemberCodeKept() {
        answer(200, document(DID));

        var result = resolver.resolve(DID);

        assertThat(result.succeeded()).isTrue();
        assertThat(requests).singleElement()
                .satisfies(request -> assertThat(request.url().toString()).isEqualTo(DOCUMENT_URL));
    }

    @Test
    void shouldReturnTheDocumentOfTheRequestedDid() {
        answer(200, document(DID));

        assertThat(resolver.resolve(DID).getContent().getId()).isEqualTo(DID);
    }

    @Test
    void shouldFailWhenTheDocumentIdIsAnotherDid() {
        answer(200, document("did:web:ss0.example.org%3A7183:v1:DEV:COM:222"));

        assertThat(resolver.resolve(DID).failed()).isTrue();
    }

    @Test
    void shouldFailWhenTheServerAnswersWithAnErrorStatus() {
        answer(404, "");

        assertThat(resolver.resolve(DID).failed()).isTrue();
    }

    @Test
    void shouldFailWhenTheBodyIsNotADidDocument() {
        answer(200, "not json");

        assertThat(resolver.resolve(DID).failed()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"did:key:z6MkhaXgBZDvotDkL5257faiztiGiC2QtKLGpbnnEGta2doK",
            "did:web:ss0.example.org%3A7183:v1:DEV:COM:222%2FB", "did:web:ss0.example.org:..:222"})
    void shouldFailWithoutRequestWhenTheDidMapsToNoDocumentUrl(String did) {
        var result = resolver.resolve(did);

        assertThat(result.failed()).isTrue();
        verify(httpClient, never()).execute(any(Request.class), anyList(), any());
    }

    private void answer(int code, String body) {
        when(httpClient.<DidDocument>execute(any(Request.class), anyList(), any())).thenAnswer(invocation -> {
            Request request = invocation.getArgument(0);
            requests.add(request);
            Function<Response, Result<DidDocument>> handler = invocation.getArgument(2);
            return handler.apply(new Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code)
                    .message("answer").body(ResponseBody.create(body, MediaType.get("application/json"))).build());
        });
    }

    private static String document(String id) {
        return """
                {"@context": ["https://www.w3.org/ns/did/v1"], "id": "%s"}""".formatted(id);
    }
}
