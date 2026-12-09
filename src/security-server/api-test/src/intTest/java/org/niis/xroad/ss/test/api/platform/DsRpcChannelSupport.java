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
package org.niis.xroad.ss.test.api.platform;

import io.grpc.ChannelCredentials;
import io.grpc.Grpc;
import io.grpc.ManagedChannel;
import io.grpc.TlsChannelCredentials;
import io.restassured.http.ContentType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.SneakyThrows;
import org.niis.xroad.ss.test.api.Port;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * Opens a mutual TLS channel to a ds-* service's shared gRPC server, with a client certificate this
 * helper issues itself from the stack's OpenBao PKI, since the server requires client authentication and
 * no host-side caller holds a certificate from that PKI already.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings("checkstyle:magicnumber")
final class DsRpcChannelSupport {

    private static final String VAULT_TOKEN_HEADER = "X-Vault-Token";
    private static final String PKI_ISSUE_PATH = "/v1/xrd-pki/issue/xrd-internal";
    private static final String PKI_CLIENT_COMMON_NAME = "ss-api-test-ds-rpc-client";
    private static final String PKCS8_PRIVATE_KEY_FORMAT = "pkcs8";

    /**
     * Deadline a blocking gRPC stub to a ds-* service's provisioning server applies per call, so a server
     * that accepts the call and stops answering fails it with {@code DEADLINE_EXCEEDED} instead of blocking
     * the caller's thread indefinitely.
     */
    static final Duration RPC_DEADLINE = Duration.ofSeconds(30);

    /**
     * Opens a mutual TLS channel to the given ds-* service's shared gRPC server, with the channel authority
     * overridden to the service's container name, matching the server certificate's SAN.
     */
    static ManagedChannel openMutualTlsChannel(SsApiTestContainerSetup stack, String serviceContainerName, int containerPort) {
        var openBaoMapping = stack.getContainerMapping(SsApiTestContainerSetup.OPENBAO, Port.OPENBAO);
        var openBaoUrl = "http://%s:%d".formatted(openBaoMapping.host(), openBaoMapping.port());
        var clientCertificate = issueClientCertificate(openBaoUrl, stack.openBaoDevToken());

        var grpcMapping = stack.getContainerMapping(serviceContainerName, containerPort);
        return Grpc.newChannelBuilderForAddress(grpcMapping.host(), grpcMapping.port(), clientTlsCredentials(clientCertificate))
                .overrideAuthority(serviceContainerName)
                .build();
    }

    /**
     * Issues the client its own short-lived certificate from the stack's OpenBao PKI, over HTTP with the
     * dev token, so the gRPC channel can present it for the server's required mutual TLS.
     */
    private static ClientCertificate issueClientCertificate(String openBaoUrl, String openBaoToken) {
        var response = RestAssuredFactory.givenSilent()
                .header(VAULT_TOKEN_HEADER, openBaoToken)
                .contentType(ContentType.JSON)
                .body(Map.of("common_name", PKI_CLIENT_COMMON_NAME, "private_key_format", PKCS8_PRIVATE_KEY_FORMAT))
                .post(openBaoUrl + PKI_ISSUE_PATH)
                .then()
                .statusCode(200)
                .extract();

        String certificatePem = response.path("data.certificate");
        String privateKeyPem = response.path("data.private_key");
        String issuingCaPem = response.path("data.issuing_ca");
        if (certificatePem == null || privateKeyPem == null || issuingCaPem == null) {
            throw new IllegalStateException(
                    "OpenBao PKI issue response is missing certificate, private_key or issuing_ca");
        }
        return new ClientCertificate(certificatePem, privateKeyPem, issuingCaPem);
    }

    @SneakyThrows
    private static ChannelCredentials clientTlsCredentials(ClientCertificate certificate) {
        return TlsChannelCredentials.newBuilder()
                .keyManager(pemStream(certificate.certificatePem()), pemStream(certificate.privateKeyPem()))
                .trustManager(pemStream(certificate.issuingCaPem()))
                .build();
    }

    private static InputStream pemStream(String pem) {
        return new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * The PEM material OpenBao's PKI {@code issue} endpoint returns for a freshly issued client certificate.
     */
    private record ClientCertificate(String certificatePem, String privateKeyPem, String issuingCaPem) {
    }
}
