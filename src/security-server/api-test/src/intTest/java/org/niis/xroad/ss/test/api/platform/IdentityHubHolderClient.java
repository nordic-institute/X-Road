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
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.niis.xroad.edc.identityhub.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.DeleteParticipantContextReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.GetParticipantContextDidReq;
import org.niis.xroad.edc.identityhub.provisioning.proto.IdentityHubProvisioningServiceGrpc;
import org.niis.xroad.ss.test.api.Port;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

/**
 * Creates and deletes Identity Hub participant contexts over the stack's exposed provisioning gRPC, as a
 * client the server's mutual TLS accepts.
 */
@RequiredArgsConstructor
@SuppressWarnings("checkstyle:magicnumber")
final class IdentityHubHolderClient implements AutoCloseable {

    private static final String HOLDER_DID_TEMPLATE = "did:web:ss-api-test-holder%%3A1:%s";
    private static final String CREDENTIAL_SERVICE_URL_TEMPLATE =
            "https://ds-identity-hub:7185/api/credentials/v1/participants/%s";
    private static final String VAULT_TOKEN_HEADER = "X-Vault-Token";
    private static final String PKI_ISSUE_PATH = "/v1/xrd-pki/issue/xrd-internal";
    private static final String PKI_CLIENT_COMMON_NAME = "ss-api-test-identity-hub-holder-client";
    private static final String PKCS8_PRIVATE_KEY_FORMAT = "pkcs8";
    private static final String IDENTITY_HUB_RPC_AUTHORITY = "ds-identity-hub";

    private final ManagedChannel channel;

    /**
     * Builds a client wired to the given stack's exposed provisioning gRPC, with a client certificate issued
     * from the stack's OpenBao PKI.
     */
    static IdentityHubHolderClient create(SsApiTestContainerSetup stack) {
        var openBaoMapping = stack.getContainerMapping(SsApiTestContainerSetup.OPENBAO, Port.OPENBAO);
        var openBaoUrl = "http://%s:%d".formatted(openBaoMapping.host(), openBaoMapping.port());
        var clientCertificate = issueClientCertificate(openBaoUrl, stack.openBaoDevToken());

        var grpcMapping = stack.getContainerMapping(SsApiTestContainerSetup.DS_IDENTITY_HUB,
                Port.DS_IDENTITY_HUB_PROVISIONING);
        var channel = Grpc.newChannelBuilderForAddress(grpcMapping.host(), grpcMapping.port(),
                        clientTlsCredentials(clientCertificate))
                .overrideAuthority(IDENTITY_HUB_RPC_AUTHORITY)
                .build();
        return new IdentityHubHolderClient(channel);
    }

    /**
     * Issues the client its own short-lived certificate from the stack's OpenBao PKI, over HTTP with the
     * dev token, so the provisioning gRPC channel can present it for the server's required mutual TLS.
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
     * Creates a participant context for the given id, with a {@code did:web:} identity Identity Hub stores
     * and later returns unchanged from {@link #participantDid}. The credential service URL is the context's
     * own DCP storage endpoint inside the stack network, where an issuer delivers credentials.
     */
    void createParticipantContext(String participantContextId) {
        var did = HOLDER_DID_TEMPLATE.formatted(participantContextId);
        stub().createParticipantContext(CreateParticipantContextReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .setDid(did)
                .setCredentialServiceUrl(CREDENTIAL_SERVICE_URL_TEMPLATE.formatted(participantContextId))
                .setKeyId(did + "#key-1")
                .setPrivateKeyAlias(participantContextId + "-key")
                .setReanchorMemberIdOnConflict(false)
                .build());
    }

    /**
     * Returns the DID Identity Hub stores for the given participant context, or empty if none exists.
     */
    Optional<String> participantDid(String participantContextId) {
        var response = stub().getParticipantContextDid(GetParticipantContextDidReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .build());
        return response.hasDid() ? Optional.of(response.getDid()) : Optional.empty();
    }

    /**
     * Deletes the given participant context, idempotently.
     */
    void deleteParticipantContext(String participantContextId) {
        stub().deleteParticipantContext(DeleteParticipantContextReq.newBuilder()
                .setParticipantContextId(participantContextId)
                .build());
    }

    private IdentityHubProvisioningServiceGrpc.IdentityHubProvisioningServiceBlockingStub stub() {
        return IdentityHubProvisioningServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public void close() {
        channel.shutdown();
    }

    /**
     * The PEM material OpenBao's PKI {@code issue} endpoint returns for a freshly issued client certificate.
     */
    private record ClientCertificate(String certificatePem, String privateKeyPem, String issuingCaPem) {
    }
}
