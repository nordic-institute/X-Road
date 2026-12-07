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
import org.niis.xroad.e2e.AdminApi.AdminSession;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.e2e.AdminApi.addLocalClient;
import static org.niis.xroad.e2e.AdminApi.addRestServiceDescription;
import static org.niis.xroad.e2e.AdminApi.adminBaseUrl;
import static org.niis.xroad.e2e.AdminApi.awaitClientRegistered;
import static org.niis.xroad.e2e.AdminApi.awaitMemberPublication;
import static org.niis.xroad.e2e.AdminApi.discoverBackendUrl;
import static org.niis.xroad.e2e.AdminApi.enableServiceDescription;
import static org.niis.xroad.e2e.AdminApi.grantConsumerAccessRights;
import static org.niis.xroad.e2e.AdminApi.login;
import static org.niis.xroad.e2e.AdminApi.registerClient;
import static org.niis.xroad.e2e.DisabledServiceFault.awaitCallSucceeds;
import static org.niis.xroad.e2e.DspNegotiationDbAssertions.NO_BASELINE;
import static org.niis.xroad.e2e.SignCertificateOps.provisionSignCertificate;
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
 * <p>The question mark is the hardest character: left unescaped, it ends the path and starts the query. The test
 * helpers therefore encode every client id they put in an admin API or proxy path.
 *
 * <p>The member's certificate subject carries {@code ?} safely. It self-skips on an environment without
 * {@link DsControlPlaneDbOps}.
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
    private static final String PROVIDER_SERVICE_CODE = "mock1";
    private static final String PROVIDER_ASSET_ID = PROVIDER_CLIENT_ID + ":" + PROVIDER_SERVICE_CODE;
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
        Assumptions.assumeTrue(env instanceof DsControlPlaneDbOps,
                () -> "%s has no ds-control-plane database access; runtime member provisioning needs it"
                        .formatted(env.getClass().getSimpleName()));
        var ss0Assertions = new DspNegotiationDbAssertions((DsControlPlaneDbOps) env,
                SS0_ENV, PROVIDER_ASSET_ID, CONSUMER_CTX_ID, PROVIDER_CTX_ID);
        var ss1Assertions = new DspNegotiationDbAssertions((DsControlPlaneDbOps) env,
                SS1_ENV, PROVIDER_ASSET_ID, CONSUMER_CTX_ID, PROVIDER_CTX_ID);

        given("the environment is initialized", () -> assertThat(env.isInitialized()).isTrue());

        var ss0BaseUrl = adminBaseUrl(env, SS0_ENV);
        var csBaseUrl = CentralServerApi.baseUrl(env);

        var ss0Session = given("an admin session is established on ss0", () -> login(ss0BaseUrl));

        var clientId = when("the RuntimeProvider subsystem of member DEV:COM:222?B is added to ss0 as a local client", () ->
                addLocalClient(ss0BaseUrl, ss0Session, PROVIDER_CLIENT_ID));

        and("a CA-signed sign certificate for the member is provisioned on ss0's token", () ->
                provisionSignCertificate(env, ss0Session, PROVIDER_MEMBER_ID));

        and("its registration is submitted from ss0 to the Central Server", () ->
                registerClient(ss0BaseUrl, ss0Session, clientId));

        var csSession = given("an admin session is established on the Central Server", () -> login(csBaseUrl));

        then("the Central Server approves the pending request and ss0 reports the client as REGISTERED", () ->
                awaitClientRegistered(ss0BaseUrl, ss0Session, csBaseUrl, csSession, clientId));

        var backendUrl = and("the backend URL of ss0's existing TestService mock1 service is discovered", () ->
                discoverBackendUrl(ss0BaseUrl, ss0Session, Mock1Fixture.MOCK1_SERVICE_ID));

        var serviceDescriptionId = and("a REST service description reusing that backend is added for the new client", () ->
                addRestServiceDescription(ss0BaseUrl, ss0Session, clientId, backendUrl, PROVIDER_SERVICE_CODE));

        and("the new service description is enabled", () ->
                enableServiceDescription(ss0BaseUrl, ss0Session, serviceDescriptionId));

        and("the consumer on ss1 is granted access to the new client's service", () ->
                grantConsumerAccessRights(ss0BaseUrl, ss0Session, clientId, CONSUMER_CLIENT_ID, PROVIDER_SERVICE_CODE));

        and("ss0 shows the member context's credential issued and its member DID published", () ->
                awaitMemberCredentialIssuedAndDidPublished(ss0BaseUrl, ss0Session));

        when("a REST request from the consumer to the new client's service succeeds via the ss1 proxy "
                        + "with the expected POST service message",
                () -> awaitCallSucceeds(
                        () -> Mock1Fixture.callService(env, SS1_ENV, CONSUMER_X_ROAD_CLIENT, PROVIDER_SERVICE_PATH,
                                PROVIDER_MEMBER_CODE),
                        CALL_TIMEOUT, CALL_POLL_INTERVAL));

        then("ss0 recorded a finalized provider negotiation on the escaped context id with the consumer", () ->
                awaitProviderNegotiation(ss0Assertions));

        and("ss1 recorded a finalized consumer negotiation with the escaped provider DID", () ->
                awaitConsumerNegotiation(ss1Assertions));
    }

    private void awaitMemberCredentialIssuedAndDidPublished(String ss0BaseUrl, AdminSession ss0) {
        awaitMemberPublication(ss0BaseUrl, ss0, PROVIDER_CTX_ID,
                "credential of %s is ISSUED and its DID is PUBLISHED".formatted(PROVIDER_CTX_ID),
                SsProxyDspEncodedProviderMemberTest::isIssuedAndPublished);
    }

    private static boolean isIssuedAndPublished(Map<String, Object> member) {
        return AdminApi.ISSUED_CREDENTIAL_STATUS.equals(member.get("credential_status"))
                && AdminApi.PUBLISHED_STATE.equals(member.get("publication_state"));
    }

    private void awaitProviderNegotiation(DspNegotiationDbAssertions ss0Assertions) {
        ss0Assertions.awaitProviderNegotiations(CONSUMER_COUNTERPARTY_ID_LIKE, NO_BASELINE, negotiations ->
                assertThat(negotiations)
                        .as("ss0 PROVIDER negotiations on context %s with the consumer", PROVIDER_CTX_ID)
                        .isNotEmpty()
                        .allMatch(negotiation -> negotiation.counterpartyId().endsWith(CONSUMER_DID_SUFFIX))
                        .anyMatch(DspNegotiationDbAssertions.ProviderNegotiation::isFinalized));
    }

    private void awaitConsumerNegotiation(DspNegotiationDbAssertions ss1Assertions) {
        ss1Assertions.awaitConsumerNegotiations(PROVIDER_COUNTERPARTY_ID_LIKE, NO_BASELINE, negotiations ->
                assertThat(negotiations)
                        .as("ss1 CONSUMER negotiations on context %s with a DEV:COM:222* counterparty", CONSUMER_CTX_ID)
                        .anyMatch(negotiation -> negotiation.isFinalized()
                                && negotiation.counterpartyId().endsWith(PROVIDER_DID_SUFFIX)));
    }
}
