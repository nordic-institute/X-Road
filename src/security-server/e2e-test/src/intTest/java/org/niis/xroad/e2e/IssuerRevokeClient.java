/*
 * The MIT License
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
package org.niis.xroad.e2e;

import io.grpc.Grpc;
import io.grpc.InsecureChannelCredentials;
import io.grpc.ManagedChannel;
import io.restassured.path.json.JsonPath;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;
import org.niis.xroad.ds.identity.DspConventions;
import org.niis.xroad.e2e.container.AuxStackSetup;
import org.niis.xroad.e2e.container.E2eEnvSetup;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerProvisioningServiceGrpc;
import org.niis.xroad.edc.issuer.provisioning.proto.RevokeCredentialReq;

import java.net.HttpURLConnection;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Revokes a member's membership credential at the Central Server's collocated Issuer Service, over a
 * plaintext gRPC channel built at run time. Hides the channel, the issuer's fixed participant context, and
 * the holder DID lookup: {@link #revoke(String, String)} takes the member's class and code only, resolving
 * the DID it was actually issued to from the member's published {@code did:web} document rather than
 * rederiving it.
 *
 * <p>Wired for the Compose facade ({@link E2eEnvSetup}), the Kubernetes adapter ({@link K8sEnvSetup}) and
 * the LXD adapter ({@link LxdEnvSetup}); the holder DID fetch branches on the adapter, since only the
 * Compose facade can curl from inside the identity hub's own container, while the other adapters expose
 * the document through {@link DidResolutionOps}.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class IssuerRevokeClient implements AutoCloseable {

    /** {@code DataspaceIssuerProvisioningServiceImpl.ISSUER_PARTICIPANT_ID} in the Central Server admin service. */
    private static final String ISSUER_PARTICIPANT_ID = "issuer";

    private static final String SS0_ENV = "ss0";
    private static final String X_ROAD_INSTANCE = "DEV";
    /** The identity hub's did:web serving port ({@code web.http.did.port} in its {@code application.yaml}). */
    private static final int IDENTITY_HUB_DID_PORT = 7183;
    private static final Duration DID_POLL_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration DID_POLL_INTERVAL = Duration.ofSeconds(2);

    /** The revoke itself only re-signs one statuslist; a stalled issuer fails the call instead of hanging. */
    private static final Duration REVOKE_DEADLINE = Duration.ofSeconds(30);

    private final E2eEnvironment env;
    private final ManagedChannel channel;
    private final IssuerProvisioningServiceGrpc.IssuerProvisioningServiceBlockingStub stub;

    /**
     * Builds a plaintext channel to the Central Server's Issuer Service provisioning port and returns a
     * client ready to revoke credentials.
     *
     * <p>The dev Central Server image seeds {@code xroad.common-rpc.use-tls=false}
     * ({@code development/docker/central-server/files/etc/xroad/db-config-seed/10-central-server.properties})
     * on the Compose and Kubernetes lanes; the LXD e2e inventory seeds the same key through ansible
     * ({@code xroad_cs_issuer_provisioning_exposed}), as a {@code configuration_properties} row that
     * applies to the whole Central Server, not only the Issuer Service, and restarts every one of its
     * gRPC peers ({@code xroad-signer}, {@code xroad-registry-core}, {@code xroad-registry-management-service},
     * {@code xroad-registry-registration-service}, {@code xroad-ds-issuer-service}) so none is left resolving
     * TLS against a now-plaintext listener. Either way the Issuer Service's internal gRPC server runs
     * without TLS, and the client connects in plaintext, the same way the Central Server's own admin
     * service connects to the Issuer Service.
     */
    static IssuerRevokeClient connect(E2eEnvironment env) {
        var mapping = env.getContainerMapping(CentralServerApi.CS_ENV, AuxStackSetup.CS, AuxStackSetup.Port.ISSUER_PROVISIONING);
        var channel = Grpc.newChannelBuilderForAddress(mapping.host(), mapping.port(), InsecureChannelCredentials.create()).build();
        return new IssuerRevokeClient(env, channel, IssuerProvisioningServiceGrpc.newBlockingStub(channel));
    }

    /**
     * Revokes every credential the issuer holds for the member {@code DEV:memberClass:memberCode}, using
     * the holder DID its published {@code did:web} document actually carries, and returns the number of
     * credentials revoked.
     */
    int revoke(String memberClass, String memberCode) {
        var holderDid = awaitHolderDid(memberClass, memberCode);
        var response = stub.withDeadlineAfter(REVOKE_DEADLINE).revokeCredential(RevokeCredentialReq.newBuilder()
                .setParticipantContextId(ISSUER_PARTICIPANT_ID)
                .setHolderDid(holderDid)
                .setIssuedBefore(System.currentTimeMillis())
                .build());
        return response.getRevokedCount();
    }

    @Override
    public void close() {
        channel.shutdown();
    }

    /**
     * Resolves {@code DEV:memberClass:memberCode}'s holder DID from its published {@code did:web} document's
     * own {@code id}, never rederived from the member identifier, branching on the environment adapter
     * for how the document is fetched.
     */
    private String awaitHolderDid(String memberClass, String memberCode) {
        var didAuthority = DspConventions.didAuthority(env.securityServerAddress(SS0_ENV), IDENTITY_HUB_DID_PORT);
        var didDocumentUrl = "https://%s/v1/%s/%s/%s/did.json"
                .formatted(didAuthority, X_ROAD_INSTANCE, memberClass, memberCode);
        return switch (env) {
            case E2eEnvSetup composeEnv -> awaitHolderDidInContainer(composeEnv, didAuthority, didDocumentUrl, memberClass, memberCode);
            case DidResolutionOps didResolution -> awaitHolderDidViaResolutionOps(didResolution, didDocumentUrl, memberClass, memberCode);
            default -> throw new IllegalStateException(
                    "No holder DID resolution wired for " + env.getClass().getSimpleName());
        };
    }

    /**
     * Polls {@code fetch} until it resolves a holder DID, and returns it. {@code fetch} returns the DID on
     * success, or {@code null} plus the failure detail to report if the timeout is reached. When
     * {@code fetch} itself throws, the exception's message becomes the failure detail, so a timeout
     * carries that cause instead of an empty string.
     */
    private String awaitHolderDid(Supplier<DidFetchAttempt> fetch, String memberClass, String memberCode, String didDocumentUrl) {
        var holderDid = new AtomicReference<String>();
        var lastDetail = new AtomicReference<>("");

        try {
            Awaitility.await()
                    .pollInterval(DID_POLL_INTERVAL)
                    .timeout(DID_POLL_TIMEOUT)
                    .ignoreExceptions()
                    .until(() -> {
                        DidFetchAttempt attempt;
                        try {
                            attempt = fetch.get();
                        } catch (Exception e) {
                            lastDetail.set(e.getMessage());
                            throw e;
                        }
                        lastDetail.set(attempt.failureDetail());
                        holderDid.set(attempt.did());
                        return holderDid.get() != null;
                    });
        } catch (ConditionTimeoutException e) {
            throw new ConditionTimeoutException(
                    "Timed out waiting for %s:%s's DID document at %s: %s"
                            .formatted(memberClass, memberCode, didDocumentUrl, lastDetail.get()), e);
        }
        return holderDid.get();
    }

    /**
     * Curls the did:web endpoint from inside the container that serves it rather than through an exposed
     * port: on the multi-container stack that is {@code ds-identity-hub}, which sits on both
     * {@code xrd-ss-network} and {@code xroad-network}, and the Compose lane's Testcontainers ambassador
     * cannot join a container that is on more than one network; on the sidecar stack the identity hub
     * listens on the single container's own loopback, so the curl runs there instead.
     * {@link E2eEnvSetup#identityHubContainer(String)} tells the two apart. {@code curl}'s
     * {@code --resolve} option points the request at the hub's local loopback listener while still
     * carrying the authority the hub published its document under.
     */
    private String awaitHolderDidInContainer(E2eEnvSetup composeEnv, String didAuthority, String didDocumentUrl,
                                              String memberClass, String memberCode) {
        var identityHubContainer = composeEnv.identityHubContainer(SS0_ENV);
        return awaitHolderDid(() -> {
            var result = composeEnv.execInEnvContainer(SS0_ENV, identityHubContainer,
                    "curl", "-sSfk", "--resolve", didAuthority + ":127.0.0.1", didDocumentUrl);
            if (result.getExitCode() != 0) {
                return new DidFetchAttempt(null, result.getStderr());
            }
            return new DidFetchAttempt(JsonPath.from(result.getStdout()).getString("id"), "");
        }, memberClass, memberCode, didDocumentUrl);
    }

    /**
     * Resolves the did:web endpoint through {@link DidResolutionOps}, the way a dataspace counter-party
     * does: from inside the environment, since the identity hub serves a document only under the exact
     * authority it was published for and the document cannot be fetched through a port-forward.
     */
    private String awaitHolderDidViaResolutionOps(DidResolutionOps didResolution, String didDocumentUrl,
                                                   String memberClass, String memberCode) {
        return awaitHolderDid(() -> {
            var response = didResolution.resolveDidDocument(SS0_ENV, didDocumentUrl);
            if (response.status() != HttpURLConnection.HTTP_OK) {
                return new DidFetchAttempt(null, "last status " + response.status());
            }
            return new DidFetchAttempt(JsonPath.from(response.body()).getString("id"), "");
        }, memberClass, memberCode, didDocumentUrl);
    }

    /** One holder DID fetch attempt: the resolved DID, or {@code null} plus the detail to report on timeout. */
    private record DidFetchAttempt(String did, String failureDetail) {
    }
}
