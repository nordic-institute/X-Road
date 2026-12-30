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

import io.grpc.ManagedChannel;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.awaitility.Awaitility;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignOutcome;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateAttestationDefinitionReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateCredentialDefinitionReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CredentialMapping;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerProvisioningServiceGrpc;
import org.niis.xroad.ss.test.api.Port;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Provisions the Issuer Service's X-Road membership participant context, attestation definition and
 * credential definition over its provisioning gRPC, the way {@code DataspaceIssuerProvisioningServiceImpl}
 * provisions it for the Central Server, so a test can request a credential against it. Public so a test in
 * another package can provision it before requesting a credential.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings("checkstyle:magicnumber")
public final class IssuerProvisioningSupport {

    private static final String ISSUER_PARTICIPANT_ID = "issuer";
    private static final String ISSUER_SERVICE_URL =
            "https://" + IssuerBindingSupport.HOST + ":" + Port.DS_ISSUER_SERVICE_ISSUANCE + "/api/issuance/v1/participants/issuer";
    private static final String ISSUER_KEY_ALIAS = "issuer-key";
    private static final String ATTESTATION_DEFINITION_ID = "xroad-membership-attestation-definition";
    private static final String ATTESTATION_TYPE = "holder";
    public static final String CREDENTIAL_DEFINITION_ID = "xroad-membership-credential-definition";
    private static final String CREDENTIAL_TYPE = "XRoadMembershipCredential";
    private static final String CREDENTIAL_PROFILE = "vc11-bssl/jwt";
    private static final String CREDENTIAL_JSON_SCHEMA = "{}";
    private static final long CREDENTIAL_VALIDITY_SECONDS = 2592000L;
    private static final String CREDENTIAL_SUBJECT_PREFIX = "credentialSubject.";
    private static final Duration CAN_SIGN_POLL_INTERVAL = Duration.ofSeconds(2);
    private static final Duration CAN_SIGN_POLL_TIMEOUT = Duration.ofSeconds(60);

    /**
     * Ensures the Issuer Service can sign X-Road membership credentials for its own participant context,
     * creating whatever is missing. A participant context is created only when the issuer cannot already
     * sign, since repeating that call fails; the attestation and credential definitions are recreated on
     * every call, since the server tolerates that repeat.
     */
    public static void ensureIssuerProvisioned(SsApiTestContainerSetup stack) {
        var channel = DsRpcChannelSupport.openMutualTlsChannel(stack, SsApiTestContainerSetup.DS_ISSUER_SERVICE,
                Port.DS_RPC);
        try {
            if (awaitFirstCanSignOutcome(channel) != CanSignOutcome.CAN_SIGN) {
                stub(channel).createParticipantContext(CreateParticipantContextReq.newBuilder()
                        .setParticipantContextId(ISSUER_PARTICIPANT_ID)
                        .setDid(IssuerBindingSupport.DID)
                        .setIssuerServiceUrl(ISSUER_SERVICE_URL)
                        .setKeyId(IssuerBindingSupport.DID + "#key-1")
                        .setPrivateKeyAlias(ISSUER_KEY_ALIAS)
                        .build());
            }

            stub(channel).createAttestationDefinition(CreateAttestationDefinitionReq.newBuilder()
                    .setParticipantContextId(ISSUER_PARTICIPANT_ID)
                    .setAttestationDefinitionId(ATTESTATION_DEFINITION_ID)
                    .setAttestationType(ATTESTATION_TYPE)
                    .build());
            stub(channel).createCredentialDefinition(CreateCredentialDefinitionReq.newBuilder()
                    .setParticipantContextId(ISSUER_PARTICIPANT_ID)
                    .setCredentialDefinitionId(CREDENTIAL_DEFINITION_ID)
                    .setCredentialType(CREDENTIAL_TYPE)
                    .setProfile(CREDENTIAL_PROFILE)
                    .setJsonSchema(CREDENTIAL_JSON_SCHEMA)
                    .setValiditySeconds(CREDENTIAL_VALIDITY_SECONDS)
                    .addAllAttestations(List.of(ATTESTATION_DEFINITION_ID))
                    .addAllMappings(membershipMappings())
                    .build());

            Awaitility.await()
                    .pollDelay(Duration.ZERO)
                    .pollInterval(CAN_SIGN_POLL_INTERVAL)
                    .atMost(CAN_SIGN_POLL_TIMEOUT)
                    .until(() -> canSignOutcome(channel) == CanSignOutcome.CAN_SIGN);
        } finally {
            channel.shutdown();
        }
    }

    private static CanSignOutcome canSignOutcome(ManagedChannel channel) {
        return stub(channel).canSign(CanSignReq.newBuilder().setParticipantContextId(ISSUER_PARTICIPANT_ID).build()).getOutcome();
    }

    /**
     * Probes "can sign" once the Issuer Service's mutual TLS gRPC server accepts the call, retrying a
     * transient rejection while the server is still becoming reachable on its configured interface just
     * after the container starts.
     */
    private static CanSignOutcome awaitFirstCanSignOutcome(ManagedChannel channel) {
        var outcome = new AtomicReference<CanSignOutcome>();
        Awaitility.await()
                .pollDelay(Duration.ZERO)
                .pollInterval(CAN_SIGN_POLL_INTERVAL)
                .atMost(CAN_SIGN_POLL_TIMEOUT)
                .ignoreExceptions()
                .until(() -> {
                    outcome.set(canSignOutcome(channel));
                    return true;
                });
        return outcome.get();
    }

    private static IssuerProvisioningServiceGrpc.IssuerProvisioningServiceBlockingStub stub(ManagedChannel channel) {
        return IssuerProvisioningServiceGrpc.newBlockingStub(channel)
                .withDeadlineAfter(DsRpcChannelSupport.RPC_DEADLINE.toMillis(), TimeUnit.MILLISECONDS);
    }

    private static List<CredentialMapping> membershipMappings() {
        return List.of(
                membershipMapping("membershipType"),
                membershipMapping("xroadInstance"),
                membershipMapping("memberClass"),
                membershipMapping("memberCode"));
    }

    private static CredentialMapping membershipMapping(String field) {
        return CredentialMapping.newBuilder()
                .setInput(field)
                .setOutput(CREDENTIAL_SUBJECT_PREFIX + field)
                .setRequired(true)
                .build();
    }
}
