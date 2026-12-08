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

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.niis.xroad.e2e.DspNegotiationDbAssertions.Negotiation;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.e2e.AdminApi.addRestServiceDescription;
import static org.niis.xroad.e2e.AdminApi.adminBaseUrl;
import static org.niis.xroad.e2e.AdminApi.awaitMemberCredentialIssuedAndDidPublished;
import static org.niis.xroad.e2e.AdminApi.discoverBackendUrl;
import static org.niis.xroad.e2e.AdminApi.enableServiceDescription;
import static org.niis.xroad.e2e.AdminApi.grantConsumerAccessRights;
import static org.niis.xroad.e2e.AdminApi.login;
import static org.niis.xroad.e2e.DisabledServiceFault.awaitCallSucceeds;
import static org.niis.xroad.e2e.DspNegotiationDbAssertions.TYPE_CONSUMER;
import static org.niis.xroad.e2e.DspNegotiationDbAssertions.TYPE_PROVIDER;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * A member whose code has special characters serves a DSP negotiation as the provider.
 *
 * <p>Member {@code DEV:COM:222?B} is registered on ss0 at run time and offers a REST service on the mock backend.
 * Its context id is {@code DEV:COM:222%3FB}. The consumer {@code DEV:COM:4321:TestClient} on ss1 calls the service
 * with the member code percent-encoded in the REST proxy path, so the negotiation runs between two Security Servers.
 *
 * <p>The question mark is the hardest character: left unescaped, it ends the path and starts the query. The
 * {@link AdminApi} helpers this test calls therefore pass client and service ids as encoded path parameters, and the
 * proxy call takes the member code as a path parameter too.
 *
 * <p>The member's certificate subject carries {@code ?} safely.
 *
 * <p>The test is skipped when a finalized negotiation for the member context already exists, because the
 * consumer then reuses the stored agreement and no negotiation takes place.
 */
@DisplayName("SS proxy - provider member with a percent-encoded context id serves a negotiation to ss1")
@Order(365)
class SsProxyDspEncodedProviderMemberTest extends E2eTest {

    private static final String SS0_ENV = "ss0";
    private static final String SS1_ENV = "ss1";

    private static final String PROVIDER_MEMBER_CODE = "222?B";
    private static final String PROVIDER_MEMBER_ID = "DEV:COM:" + PROVIDER_MEMBER_CODE;
    private static final String PROVIDER_CLIENT_ID = PROVIDER_MEMBER_ID + ":RuntimeProvider";
    private static final String PROVIDER_CTX_ID = "DEV:COM:222%3FB";
    private static final String PROVIDER_DID_SUFFIX = ":v1:" + PROVIDER_CTX_ID;
    private static final String PROVIDER_ASSET_ID = PROVIDER_CLIENT_ID + ":" + Mock1Fixture.MOCK1_SERVICE_CODE;
    private static final String PROVIDER_SERVICE_PATH = "/r1/DEV/COM/{memberCode}/RuntimeProvider/mock1";
    private static final String PROVIDER_COUNTERPARTY_ID_LIKE = "%:v1:DEV:COM:222%";

    private static final String CONSUMER_CLIENT_ID = "DEV:COM:4321:TestClient";
    private static final String CONSUMER_X_ROAD_CLIENT = "DEV/COM/4321/TestClient";
    private static final String CONSUMER_CTX_ID = "DEV:COM:4321";
    private static final String CONSUMER_DID_SUFFIX = ":v1:" + CONSUMER_CTX_ID;
    private static final String CONSUMER_COUNTERPARTY_ID_LIKE = "%" + CONSUMER_DID_SUFFIX;

    /**
     * The first call needs ss1's global configuration to list the new member, and the provider's catalog cache
     * (default TTL 60 s) to list the new asset.
     */
    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(240);
    private static final Duration CALL_POLL_INTERVAL = Duration.ofSeconds(10);

    @Test
    @DisplayName("A runtime-registered provider member with a percent-encoded context id completes a "
            + "negotiation with ss1")
    void encodedProviderMemberCompletesNegotiation(E2eEnvironment env) {
        Assumptions.assumeFalse(AclParityProperties.isLegacyRun(),
                "a legacy run starts the stack with SKIP_ISSUER_SERVICE, so no membership credential is "
                        + "ever issued and no DSP negotiation happens");
        var ss0Assertions = new DspNegotiationDbAssertions((DsControlPlaneDbOps) env,
                SS0_ENV, PROVIDER_ASSET_ID, CONSUMER_CTX_ID, PROVIDER_CTX_ID);
        var ss1Assertions = new DspNegotiationDbAssertions((DsControlPlaneDbOps) env,
                SS1_ENV, PROVIDER_ASSET_ID, CONSUMER_CTX_ID, PROVIDER_CTX_ID);

        given("the environment is initialized", () -> assertThat(env.isInitialized()).isTrue());

        Assumptions.assumeFalse(
                ss1Assertions.hasFinalizedNegotiation(TYPE_CONSUMER, PROVIDER_COUNTERPARTY_ID_LIKE)
                        || ss0Assertions.hasFinalizedNegotiation(TYPE_PROVIDER, CONSUMER_COUNTERPARTY_ID_LIKE),
                "a finalized negotiation for this member context already exists, so the consumer reuses its stored "
                        + "agreement and the negotiation is not exercised");
        var consumerNegotiationsBefore = given("the ss1 consumer negotiations that exist before this run are noted", () ->
                ss1Assertions.latestNegotiationCreatedAt(TYPE_CONSUMER, PROVIDER_COUNTERPARTY_ID_LIKE));
        var providerNegotiationsBefore = given("the ss0 provider negotiations that exist before this run are noted", () ->
                ss0Assertions.latestNegotiationCreatedAt(TYPE_PROVIDER, CONSUMER_COUNTERPARTY_ID_LIKE));

        var ss0BaseUrl = adminBaseUrl(env, SS0_ENV);
        var csBaseUrl = CentralServerApi.baseUrl(env);

        var ss0Session = given("an admin session is established on ss0", () -> login(ss0BaseUrl));
        var csSession = given("an admin session is established on the Central Server", () -> login(csBaseUrl));

        var clientId = DedicatedMemberFixture.registerDedicatedMember(env, ss0BaseUrl, ss0Session, csBaseUrl, csSession,
                PROVIDER_CLIENT_ID, PROVIDER_MEMBER_ID);

        var backendUrl = and("the backend URL of ss0's existing TestService mock1 service is discovered", () ->
                discoverBackendUrl(ss0BaseUrl, ss0Session, Mock1Fixture.MOCK1_SERVICE_ID));

        var serviceDescriptionId = and("a REST service description reusing that backend is added for the new client", () ->
                addRestServiceDescription(ss0BaseUrl, ss0Session, clientId, backendUrl,
                        Mock1Fixture.MOCK1_SERVICE_CODE));

        and("the new service description is enabled", () ->
                enableServiceDescription(ss0BaseUrl, ss0Session, serviceDescriptionId));

        and("the consumer on ss1 is granted access to the new client's service", () ->
                grantConsumerAccessRights(ss0BaseUrl, ss0Session, clientId, CONSUMER_CLIENT_ID,
                        Mock1Fixture.MOCK1_SERVICE_CODE));

        and("ss0 shows the member context's credential issued and its member DID published", () ->
                awaitMemberCredentialIssuedAndDidPublished(ss0BaseUrl, ss0Session, PROVIDER_CTX_ID));

        when("a REST request from the consumer to the new client's service succeeds via the ss1 proxy "
                        + "with the expected POST service message",
                () -> awaitCallSucceeds(
                        () -> Mock1Fixture.callService(env, SS1_ENV, CONSUMER_X_ROAD_CLIENT, PROVIDER_SERVICE_PATH,
                                PROVIDER_MEMBER_CODE),
                        CALL_TIMEOUT, CALL_POLL_INTERVAL));

        then("ss0 recorded a finalized provider negotiation on the escaped context id with the consumer", () ->
                awaitProviderNegotiation(ss0Assertions, providerNegotiationsBefore));

        and("ss1 recorded a finalized consumer negotiation with the escaped provider DID", () ->
                awaitConsumerNegotiation(ss1Assertions, consumerNegotiationsBefore));
    }

    private void awaitProviderNegotiation(DspNegotiationDbAssertions ss0Assertions, long createdAfter) {
        ss0Assertions.awaitNegotiations(TYPE_PROVIDER, CONSUMER_COUNTERPARTY_ID_LIKE, createdAfter, negotiations ->
                assertThat(negotiations)
                        .as("ss0 PROVIDER negotiations of this run on context %s with the consumer", PROVIDER_CTX_ID)
                        .isNotEmpty()
                        .anyMatch(Negotiation::isFinalized));
    }

    private void awaitConsumerNegotiation(DspNegotiationDbAssertions ss1Assertions, long createdAfter) {
        ss1Assertions.awaitNegotiations(TYPE_CONSUMER, PROVIDER_COUNTERPARTY_ID_LIKE, createdAfter, negotiations ->
                assertThat(negotiations)
                        .as("ss1 CONSUMER negotiations of this run on context %s with a DEV:COM:222* counterparty",
                                CONSUMER_CTX_ID)
                        .anyMatch(negotiation -> negotiation.isFinalized()
                                && negotiation.counterpartyId().endsWith(PROVIDER_DID_SUFFIX)));
    }
}
