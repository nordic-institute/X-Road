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
package org.niis.xroad.edc.issuer.didresolution;

import dev.failsafe.RetryPolicy;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import okhttp3.ConnectionPool;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import org.eclipse.edc.http.client.EdcHttpClientImpl;
import org.eclipse.edc.iam.did.web.resolution.WebDidResolver;
import org.eclipse.edc.spi.monitor.Monitor;
import org.niis.xroad.ds.identity.ParticipantIdentifierScheme;
import tools.jackson.databind.ObjectMapper;

import java.net.HttpURLConnection;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Fetches the DID document of a submitted did:web DID over HTTPS and checks that the document names the DID.
 *
 * <p>The fetch uses a copy of the runtime's OkHttp client, so it trusts exactly what the runtime trusts. The copy
 * follows no redirects, does not retry, and has its own connection pool and call timeout.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class SubmittedDidResolver {

    static final long MAX_DOCUMENT_BYTES = WebDidResolver.DEFAULT_MAX_RESPONSE_BYTES;

    private final WebDidResolver webDidResolver;
    private final RecordingEdcHttpClient httpClient;
    private final Monitor monitor;

    /**
     * @param runtimeHttpClient the runtime's OkHttp client; copied, not modified
     * @param mapper            the JSON mapper that reads DID documents
     * @param fetchTimeout      the call timeout of one DID document fetch
     * @param monitor           the monitor of the runtime
     */
    public static SubmittedDidResolver create(OkHttpClient runtimeHttpClient, ObjectMapper mapper,
                                              Duration fetchTimeout, Monitor monitor) {
        var edcMonitor = new SevereToDebugMonitor(monitor);
        var fetchClient = runtimeHttpClient.newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .connectionPool(new ConnectionPool(BatchDidResolver.MAX_CONCURRENT_RESOLUTIONS, 1, TimeUnit.SECONDS))
                .callTimeout(fetchTimeout)
                .build();
        var recordingClient = new RecordingEdcHttpClient(new EdcHttpClientImpl(
                fetchClient, RetryPolicy.<Response>builder().withMaxRetries(0).build(), edcMonitor), mapper,
                MAX_DOCUMENT_BYTES);
        return new SubmittedDidResolver(
                new WebDidResolver(recordingClient, true, mapper, edcMonitor, MAX_DOCUMENT_BYTES),
                recordingClient, monitor);
    }

    public Resolution resolve(String did) {
        if (fetchEndpoint(did).isEmpty()) {
            return Resolution.notResolved(did, Reason.MALFORMED_DID);
        }
        try {
            var result = webDidResolver.resolve(did);
            if (result.succeeded()) {
                return Resolution.resolved(did);
            }
            monitor.debug(() -> "DID document of %s not resolved: %s".formatted(did, result.getFailureDetail()));
            return Resolution.notResolved(did, failureReason(did), requestFailed());
        } catch (RuntimeException e) {
            monitor.debug(() -> "DID document of %s could not be fetched".formatted(did), e);
            return Resolution.notResolved(did, Reason.FETCH_FAILURE, requestFailed());
        } finally {
            httpClient.forget();
        }
    }

    private boolean requestFailed() {
        var attempt = httpClient.lastAttempt();
        return attempt != null && attempt.failure() != null;
    }

    private Reason failureReason(String did) {
        var attempt = httpClient.lastAttempt();
        if (attempt == null) {
            return Reason.MALFORMED_DID;
        }
        if (attempt.failure() == null && attempt.status() != null && attempt.status() != HttpURLConnection.HTTP_OK) {
            return Reason.NO_DOCUMENT;
        }
        if (attempt.document() != null && !did.equals(attempt.document().getId())) {
            return Reason.ID_MISMATCH;
        }
        return Reason.FETCH_FAILURE;
    }

    /**
     * Accepts an X-Road member or SYSTEM DID whose server address parses as an HTTPS authority; the participant
     * identifier scheme validates everything else about the DID.
     *
     * @return the host and effective port of the server address, as the HTTP client dials them; empty when the DID
     * is not resolvable
     */
    static Optional<Endpoint> fetchEndpoint(String did) {
        try {
            var url = HttpUrl.parse("https://" + ParticipantIdentifierScheme.decodeDid(did).ssHost());
            return Optional.ofNullable(url).map(parsed -> new Endpoint(parsed.host(), parsed.port()));
        } catch (RuntimeException _) {
            return Optional.empty();
        }
    }

    record Endpoint(String host, int port) {
    }

    public enum Reason {
        MALFORMED_DID,
        NO_DOCUMENT,
        ID_MISMATCH,
        FETCH_FAILURE
    }

    /**
     * @param did           the DID that was resolved
     * @param reason        why the DID did not resolve, {@code null} when it resolved
     * @param requestFailed whether the document request failed without an HTTP response, as opposed to a response
     *                      that was refused or unusable
     */
    public record Resolution(String did, Reason reason, boolean requestFailed) {

        static Resolution resolved(String did) {
            return new Resolution(did, null, false);
        }

        static Resolution notResolved(String did, Reason reason) {
            return new Resolution(did, reason, false);
        }

        static Resolution notResolved(String did, Reason reason, boolean requestFailed) {
            return new Resolution(did, reason, requestFailed);
        }

        public boolean isResolved() {
            return reason == null;
        }
    }
}
