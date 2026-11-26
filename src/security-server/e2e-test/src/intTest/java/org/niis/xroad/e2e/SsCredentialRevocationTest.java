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

import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.niis.xroad.e2e.container.E2eEnvSetup;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.e2e.AdminApi.adminBaseUrl;
import static org.niis.xroad.e2e.AdminApi.grantConsumerAccessRights;
import static org.niis.xroad.e2e.AdminApi.login;
import static org.niis.xroad.e2e.DisabledServiceFault.awaitCallSucceeds;
import static org.niis.xroad.e2e.Mock1Fixture.MOCK1_CLIENT_ID;
import static org.niis.xroad.e2e.Mock1Fixture.MOCK1_SERVICE_CODE;
import static org.niis.xroad.e2e.Mock1Fixture.MOCK1_SERVICE_PATH;
import static org.niis.xroad.e2e.Mock1Fixture.callService;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Proves the revocation check end to end: two new members, registered as local clients of ss0, call the
 * existing {@code TestService} provider through ss0's own client proxy and succeed; the issuer then revokes
 * one member's membership credential over a gRPC call, and the provider refuses that member while still
 * serving the other.
 *
 * <p>Both members are registered as new local clients of ss0 through {@link DedicatedMemberFixture},
 * exactly like {@link SsMemberDeprovisioningTest}'s dedicated member. The two must be different members,
 * not two subsystems of one member, because credentials and DIDs belong to members. No cleanup step:
 * each CI run recreates the environment.
 *
 * <p>Only the Compose facade ({@link E2eEnvSetup}) publishes the Issuer Service's provisioning gRPC port
 * reachable from the test runner today; this scenario self-skips on every other environment via
 * {@link Assumptions}.
 */
@DisplayName("SS dataspace - revoking a member's credential denies it and leaves another member unaffected")
@Order(396)
class SsCredentialRevocationTest extends E2eTest {

    private static final String SS0_ENV = "ss0";

    private static final String X_ROAD_INSTANCE = "DEV";
    private static final String MEMBER_CLASS = "COM";

    private static final String REVOKED_MEMBER_CODE = "6101";
    private static final String REVOKED_SUBSYSTEM_CODE = "RevocationTarget";
    private static final String REVOKED_CLIENT_ID =
            X_ROAD_INSTANCE + ":" + MEMBER_CLASS + ":" + REVOKED_MEMBER_CODE + ":" + REVOKED_SUBSYSTEM_CODE;
    private static final String REVOKED_MEMBER_ID = X_ROAD_INSTANCE + ":" + MEMBER_CLASS + ":" + REVOKED_MEMBER_CODE;
    private static final String REVOKED_X_ROAD_CLIENT =
            X_ROAD_INSTANCE + "/" + MEMBER_CLASS + "/" + REVOKED_MEMBER_CODE + "/" + REVOKED_SUBSYSTEM_CODE;

    private static final String CONTROL_MEMBER_CODE = "6102";
    private static final String CONTROL_SUBSYSTEM_CODE = "RevocationControl";
    private static final String CONTROL_CLIENT_ID =
            X_ROAD_INSTANCE + ":" + MEMBER_CLASS + ":" + CONTROL_MEMBER_CODE + ":" + CONTROL_SUBSYSTEM_CODE;
    private static final String CONTROL_MEMBER_ID = X_ROAD_INSTANCE + ":" + MEMBER_CLASS + ":" + CONTROL_MEMBER_CODE;
    private static final String CONTROL_X_ROAD_CLIENT =
            X_ROAD_INSTANCE + "/" + MEMBER_CLASS + "/" + CONTROL_MEMBER_CODE + "/" + CONTROL_SUBSYSTEM_CODE;

    private static final int HTTP_OK = 200;

    /** The provider control plane serves its catalog from a cache with a bounded TTL; calls retry across it. */
    private static final Duration BASELINE_POLL_TIMEOUT = Duration.ofSeconds(150);
    private static final Duration BASELINE_POLL_INTERVAL = Duration.ofSeconds(10);

    /**
     * The consumer proxy reuses the data-plane token it minted for the baseline call until that token's
     * own expiry, so a call placed right after the revoke can still carry the pre-revoke token for up to
     * its default 60 s TTL minus a 5 s margin.
     */
    private static final Duration DENIAL_POLL_TIMEOUT = Duration.ofSeconds(90);
    private static final Duration DENIAL_POLL_INTERVAL = Duration.ofSeconds(2);

    @Test
    @DisplayName("Revoking one member's credential denies its calls through ss0 and leaves the control member unaffected")
    void revokingACredentialDeniesOnlyThatMember(E2eEnvironment env) {
        Assumptions.assumeTrue(env instanceof E2eEnvSetup,
                () -> ("%s does not publish the Issuer Service's provisioning gRPC port; credential "
                        + "revocation is only wired for the Compose e2e lane")
                        .formatted(env.getClass().getSimpleName()));
        var stack = (E2eEnvSetup) env;

        given("the environment is initialized", () -> assertThat(env.isInitialized()).isTrue());

        var ss0BaseUrl = adminBaseUrl(env, SS0_ENV);
        var csBaseUrl = CentralServerApi.baseUrl(env);
        var ss0Session = given("an admin session is established on ss0", () -> login(ss0BaseUrl));
        var csSession = given("an admin session is established on the Central Server", () -> login(csBaseUrl));

        when("a dedicated member to revoke is registered on ss0", () ->
                DedicatedMemberFixture.registerDedicatedMember(
                        env, ss0BaseUrl, ss0Session, csBaseUrl, csSession, REVOKED_CLIENT_ID, REVOKED_MEMBER_ID));

        and("a second, dedicated control member is registered on ss0", () ->
                DedicatedMemberFixture.registerDedicatedMember(
                        env, ss0BaseUrl, ss0Session, csBaseUrl, csSession, CONTROL_CLIENT_ID, CONTROL_MEMBER_ID));

        and("both new clients are granted access to the provider's service", () -> {
            grantConsumerAccessRights(ss0BaseUrl, ss0Session, MOCK1_CLIENT_ID, REVOKED_CLIENT_ID, MOCK1_SERVICE_CODE);
            grantConsumerAccessRights(ss0BaseUrl, ss0Session, MOCK1_CLIENT_ID, CONTROL_CLIENT_ID, MOCK1_SERVICE_CODE);
        });

        then("both members call the provider over REST through ss0 and succeed, establishing the baseline", () -> {
            assertSucceeds(env, REVOKED_X_ROAD_CLIENT);
            assertSucceeds(env, CONTROL_X_ROAD_CLIENT);
        });

        var revokedCount = when("the issuer revokes the first member's credential", () -> {
            try (var revokeClient = IssuerRevokeClient.connect(stack)) {
                return revokeClient.revoke(MEMBER_CLASS, REVOKED_MEMBER_CODE);
            }
        });

        then("at least one credential was revoked", () -> assertThat(revokedCount).isGreaterThanOrEqualTo(1));

        and("the revoked member's call is now denied", () -> awaitDenied(env, REVOKED_X_ROAD_CLIENT));

        and("the control member's call still succeeds", () -> assertSucceeds(env, CONTROL_X_ROAD_CLIENT));
    }

    private void assertSucceeds(E2eEnvironment env, String xRoadClient) {
        awaitCallSucceeds(() -> callService(env, SS0_ENV, xRoadClient, MOCK1_SERVICE_PATH),
                BASELINE_POLL_TIMEOUT, BASELINE_POLL_INTERVAL);
    }

    /**
     * Polls the provider through ss0 until it answers with a non-200 response, the way a
     * counter-party observing revocation enforcement would.
     */
    private void awaitDenied(E2eEnvironment env, String xRoadClient) {
        var lastStatus = new AtomicInteger();
        try {
            Awaitility.await()
                    .pollInterval(DENIAL_POLL_INTERVAL)
                    .timeout(DENIAL_POLL_TIMEOUT)
                    .ignoreExceptions()
                    .until(() -> {
                        var status = callService(env, SS0_ENV, xRoadClient, MOCK1_SERVICE_PATH).extract().statusCode();
                        lastStatus.set(status);
                        return status != HTTP_OK;
                    });
        } catch (ConditionTimeoutException e) {
            throw new ConditionTimeoutException(
                    "Timed out waiting for %s's call through ss0 to be denied; last observed status %d"
                            .formatted(xRoadClient, lastStatus.get()), e);
        }
    }
}
