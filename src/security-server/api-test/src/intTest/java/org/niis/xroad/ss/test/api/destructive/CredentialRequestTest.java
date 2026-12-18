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
package org.niis.xroad.ss.test.api.destructive;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;
import org.niis.xroad.ss.test.api.platform.IdentityHubDatabase;
import org.niis.xroad.ss.test.api.platform.IdentityHubHolderClient;
import org.niis.xroad.ss.test.api.platform.IssuerBindingSupport;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_ERROR;
import static org.niis.xroad.edc.identityhub.provisioning.proto.MembershipCredentialStatus.MEMBERSHIP_CREDENTIAL_STATUS_PENDING;
import static org.niis.xroad.ss.test.api.platform.IssuerBindingSupport.bindIssuer;
import static org.niis.xroad.ss.test.api.platform.IssuerBindingSupport.getDidDocument;
import static org.niis.xroad.ss.test.api.platform.IssuerBindingSupport.getStatusList;
import static org.niis.xroad.ss.test.api.platform.IssuerBindingSupport.unbindIssuer;
import static org.niis.xroad.ss.test.api.platform.IssuerProvisioningSupport.CREDENTIAL_DEFINITION_ID;
import static org.niis.xroad.ss.test.api.platform.IssuerProvisioningSupport.ensureIssuerProvisioned;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Traces a membership credential request through the Identity Hub holder client's provisioning gRPC: an
 * unprovisioned, unbound Issuer Service never answers the request, a provisioned and bound one admits it
 * past the issuance gate to membership attestation. Attestation refuses the test holder, which carries no
 * signed X-Road member claim, and this stack gives the issuer no global conf to verify one against, so
 * issuance itself is proven in the e2e tier. Ordered so the unbound case runs first, on the fresh stack's
 * issuer that serves neither a statuslist nor a DID document yet, and sharing {@link IssuerBindingSupport}'s
 * resource lock with {@code IssuerIdentityBindingTest}, whose own {@code finally} unbinds and leaves the
 * issuer's identity holder holding a removed binding for up to its recheck interval. The bound case
 * provisions the Issuer Service's participant context, which no RPC in this stack ever deletes, so the class
 * runs on the shared stack's destructive phase instead of the concurrent one.
 */
@DisplayName("Credential request: unbound Issuer Service never answers, bound Issuer Service admits to attestation")
@ResourceLock(IssuerBindingSupport.RESOURCE_LOCK)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SuppressWarnings("checkstyle:magicnumber")
class CredentialRequestTest extends SsSharedStackDestructiveTest {

    private static final String HOLDER_ID_UNBOUND = "credential-request-unbound";
    private static final String HOLDER_ID_BOUND = "credential-request-bound";
    private static final String ISSUER_REFUSAL_STATUS = "403";
    private static final String ISSUER_ATTESTATION_REJECTION_LOG = "X-Road membership attestation rejected: CLAIM_MISSING";
    private static final Duration UNBOUND_HOLD = Duration.ofSeconds(30);
    private static final Duration ATTESTATION_LOG_TIMEOUT = Duration.ofSeconds(10);

    @Test
    @Order(1)
    @DisplayName("against an unbound Issuer Service, the request stays PENDING")
    void unboundRequestStaysPending(SsApiTestContainerSetup stack) {
        given("the unbound Issuer Service serves no statuslist", () ->
                await()
                        .pollDelay(Duration.ZERO)
                        .pollInterval(IssuerBindingSupport.POLL_INTERVAL)
                        .atMost(IssuerBindingSupport.IDENTITY_REFRESH_TIMEOUT)
                        .ignoreExceptions()
                        .untilAsserted(() ->
                                assertThat(getStatusList(stack).statusCode()).isEqualTo(503)));

        and("serves no DID document, so Identity Hub cannot resolve the issuer", () ->
                assertThat(getDidDocument(stack).statusCode()).isEqualTo(404));

        try (var client = IdentityHubHolderClient.create(stack)) {
            try {
                when("a holder participant context is created", () ->
                        client.createParticipantContext(HOLDER_ID_UNBOUND));

                and("a membership credential is ensured and the request is PENDING", () ->
                        assertThat(client.ensureMembershipCredential(HOLDER_ID_UNBOUND, IssuerBindingSupport.DID,
                                CREDENTIAL_DEFINITION_ID)).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_PENDING));

                then("the request stays PENDING, never ISSUED or ERROR, for " + UNBOUND_HOLD.toSeconds() + " s", () ->
                        await()
                                .pollDelay(Duration.ZERO)
                                .pollInterval(IssuerBindingSupport.POLL_INTERVAL)
                                .during(UNBOUND_HOLD)
                                .atMost(UNBOUND_HOLD.plus(IssuerBindingSupport.IDENTITY_REFRESH_TIMEOUT))
                                .ignoreExceptions()
                                .untilAsserted(() ->
                                        assertThat(client.membershipCredentialStatus(HOLDER_ID_UNBOUND, CREDENTIAL_DEFINITION_ID))
                                                .isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_PENDING)));
            } finally {
                and("the holder context is deleted", () ->
                        client.deleteParticipantContext(HOLDER_ID_UNBOUND));
            }
        }
    }

    @Test
    @Order(2)
    @DisplayName("against a bound Issuer Service, the request is admitted and refused by membership attestation")
    void boundRequestReachesAttestation(SsApiTestContainerSetup stack) {
        given("the Issuer Service is provisioned and bound", () -> {
            ensureIssuerProvisioned(stack);
            bindIssuer(stack);
        });

        and("its DID document carries the issuer's DID", () -> {
            var response = getDidDocument(stack);
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.jsonPath().getString("id")).isEqualTo(IssuerBindingSupport.DID);
        });

        try (var client = IdentityHubHolderClient.create(stack)) {
            try {
                when("a holder participant context is created", () ->
                        client.createParticipantContext(HOLDER_ID_BOUND));

                and("the statuslist endpoint serves no list yet once the issuer's identity holder has refreshed", () ->
                        await()
                                .pollDelay(Duration.ZERO)
                                .pollInterval(IssuerBindingSupport.POLL_INTERVAL)
                                .atMost(IssuerBindingSupport.IDENTITY_REFRESH_TIMEOUT)
                                .ignoreExceptions()
                                .untilAsserted(() ->
                                        assertThat(getStatusList(stack).statusCode()).isEqualTo(404)));

                and("a membership credential is ensured and the request is PENDING", () ->
                        assertThat(client.ensureMembershipCredential(HOLDER_ID_BOUND, IssuerBindingSupport.DID,
                                CREDENTIAL_DEFINITION_ID)).isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_PENDING));

                then("the request reaches ERROR: the bound issuer admits it past the issuance gate", () ->
                        assertThat(client.awaitTerminalMembershipCredentialStatus(HOLDER_ID_BOUND, CREDENTIAL_DEFINITION_ID))
                                .isEqualTo(MEMBERSHIP_CREDENTIAL_STATUS_ERROR));

                and("the issuer refused it at membership attestation with 403, not at the gate", () ->
                        assertThat(IdentityHubDatabase.requestErrorDetail(stack, HOLDER_ID_BOUND))
                                .hasValueSatisfying(detail -> assertThat(detail).contains(ISSUER_REFUSAL_STATUS)));

                and("the Issuer Service log names the refusing step: membership attestation, missing claim", () ->
                        await()
                                .pollDelay(Duration.ZERO)
                                .pollInterval(IssuerBindingSupport.POLL_INTERVAL)
                                .atMost(ATTESTATION_LOG_TIMEOUT)
                                .ignoreExceptions()
                                .untilAsserted(() ->
                                        assertThat(stack.containerLogs(SsApiTestContainerSetup.DS_ISSUER_SERVICE))
                                                .contains(ISSUER_ATTESTATION_REJECTION_LOG)));
            } finally {
                and("the holder context is deleted and the issuer unbound", () -> {
                    client.deleteParticipantContext(HOLDER_ID_BOUND);
                    unbindIssuer(stack);
                });
            }
        }
    }
}
