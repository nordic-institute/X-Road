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

import ee.ria.xroad.common.util.MimeUtils;

import io.restassured.RestAssured;
import io.restassured.response.ValidatableResponse;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.niis.xroad.common.core.exception.ErrorCode;
import org.niis.xroad.e2e.container.E2eEnvSetup;
import org.niis.xroad.e2e.container.SsStackSetup;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.net.HttpURLConnection;
import java.time.Duration;
import java.util.regex.Pattern;

import static ee.ria.xroad.common.ErrorCodes.SERVER_CLIENTPROXY_X;
import static io.restassured.config.XmlConfig.xmlConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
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
 * existing {@code TestService} provider through ss0's own client proxy over both REST and SOAP and succeed;
 * the issuer then revokes one member's membership credential over a gRPC call, and the provider refuses
 * that member on both protocols while still serving the other.
 *
 * <p>Both members are registered as new local clients of ss0 through {@link DedicatedMemberFixture},
 * exactly like {@link SsMemberDeprovisioningTest}'s dedicated member. The two must be different members,
 * not two subsystems of one member, because credentials and DIDs belong to members. No cleanup step:
 * each CI run recreates the environment.
 *
 * <p>Wired for the Compose facade ({@link E2eEnvSetup}), the Kubernetes adapter ({@link K8sEnvSetup}) and
 * the LXD adapter ({@link LxdEnvSetup}), the environments that publish the Issuer Service's provisioning
 * gRPC port to the test runner; this scenario self-skips on every other environment via {@link Assumptions}.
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

    private static final String GET_RANDOM_SERVICE_CODE = "getRandom";

    /** The refusal code XRDADR-50 promises clients: {@code server.clientproxy.access_denied}. */
    private static final String EXPECTED_FAULT_CODE = SERVER_CLIENTPROXY_X + "." + ErrorCode.ACCESS_DENIED.code();

    /** Matches a SOAP fault body carrying {@link #EXPECTED_FAULT_CODE} as its {@code faultcode}. */
    private static final String SOAP_ACCESS_DENIED_FAULT_PATTERN =
            "(?s).*<(?:[\\w.-]+:)?faultcode[^>]*>\\s*" + Pattern.quote(EXPECTED_FAULT_CODE) + "\\s*</(?:[\\w.-]+:)?faultcode>.*";

    private static final String SOAP_GET_RANDOM_REQUEST = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                    xmlns:xro="http://x-road.eu/xsd/xroad.xsd" xmlns:iden="http://x-road.eu/xsd/identifiers">
                <soapenv:Header>
                    <xro:client iden:objectType="SUBSYSTEM">
                        <iden:xRoadInstance>%s</iden:xRoadInstance>
                        <iden:memberClass>%s</iden:memberClass>
                        <iden:memberCode>%s</iden:memberCode>
                        <iden:subsystemCode>%s</iden:subsystemCode>
                    </xro:client>
                    <xro:service iden:objectType="SERVICE">
                        <iden:xRoadInstance>DEV</iden:xRoadInstance>
                        <iden:memberClass>COM</iden:memberClass>
                        <iden:memberCode>1234</iden:memberCode>
                        <iden:subsystemCode>TestService</iden:subsystemCode>
                        <iden:serviceCode>getRandom</iden:serviceCode>
                        <iden:serviceVersion>v1</iden:serviceVersion>
                    </xro:service>
                    <xro:id>%s</xro:id>
                    <xro:userId>EE1234567890</xro:userId>
                    <xro:protocolVersion>4.0</xro:protocolVersion>
                </soapenv:Header>
                <soapenv:Body>
                    <prod:getRandom xmlns:prod="http://test.x-road.fi/producer">
                        <prod:request/>
                    </prod:getRandom>
                </soapenv:Body>
            </soapenv:Envelope>
            """;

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
        Assumptions.assumeFalse(AclParityProperties.isLegacyRun(),
                "a legacy run starts the stack with SKIP_ISSUER_SERVICE, so no membership credential is ever "
                        + "issued and the dedicated member registration would time out");
        Assumptions.assumeTrue(env instanceof E2eEnvSetup || env instanceof DidResolutionOps,
                () -> ("%s does not publish the Issuer Service's provisioning gRPC port; credential "
                        + "revocation is only wired for the Compose, Kubernetes and LXD e2e lanes")
                        .formatted(env.getClass().getSimpleName()));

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

        and("both new clients are granted access to the provider's REST and SOAP services", () -> {
            grantConsumerAccessRights(ss0BaseUrl, ss0Session, MOCK1_CLIENT_ID, REVOKED_CLIENT_ID, MOCK1_SERVICE_CODE);
            grantConsumerAccessRights(ss0BaseUrl, ss0Session, MOCK1_CLIENT_ID, CONTROL_CLIENT_ID, MOCK1_SERVICE_CODE);
            grantConsumerAccessRights(ss0BaseUrl, ss0Session, MOCK1_CLIENT_ID, REVOKED_CLIENT_ID, GET_RANDOM_SERVICE_CODE);
            grantConsumerAccessRights(ss0BaseUrl, ss0Session, MOCK1_CLIENT_ID, CONTROL_CLIENT_ID, GET_RANDOM_SERVICE_CODE);
        });

        then("both members call the provider over REST through ss0 and succeed, establishing the baseline", () -> {
            assertSucceeds(env, REVOKED_X_ROAD_CLIENT);
            assertSucceeds(env, CONTROL_X_ROAD_CLIENT);
        });

        and("both members call the provider over SOAP through ss0 and succeed, establishing the baseline", () -> {
            assertSoapSucceeds(env, REVOKED_MEMBER_CODE, REVOKED_SUBSYSTEM_CODE);
            assertSoapSucceeds(env, CONTROL_MEMBER_CODE, CONTROL_SUBSYSTEM_CODE);
        });

        var revokedCount = when("the issuer revokes the first member's credential", () -> {
            try (var revokeClient = IssuerRevokeClient.connect(env)) {
                return revokeClient.revoke(MEMBER_CLASS, REVOKED_MEMBER_CODE);
            }
        });

        then("at least one credential was revoked", () -> assertThat(revokedCount).isGreaterThanOrEqualTo(1));

        and("the revoked member's REST call is now denied with the access_denied error", () ->
                awaitDenied(env, REVOKED_X_ROAD_CLIENT));

        and("the revoked member's SOAP call is now denied with the access_denied fault", () ->
                awaitSoapDenied(env, REVOKED_MEMBER_CODE, REVOKED_SUBSYSTEM_CODE));

        and("the control member's REST call still succeeds", () -> assertSucceedsOnce(env, CONTROL_X_ROAD_CLIENT));

        and("the control member's SOAP call still succeeds", () ->
                assertSoapSucceedsOnce(env, CONTROL_MEMBER_CODE, CONTROL_SUBSYSTEM_CODE));
    }

    private void assertSucceeds(E2eEnvironment env, String xRoadClient) {
        awaitCallSucceeds(() -> callService(env, SS0_ENV, xRoadClient, MOCK1_SERVICE_PATH),
                BASELINE_POLL_TIMEOUT, BASELINE_POLL_INTERVAL);
    }

    /**
     * Calls the provider through ss0 once, with no retry, and asserts the call succeeds: used for the
     * control member's post-revoke check, so a wrong denial that clears before the next poll still fails
     * the test.
     */
    private void assertSucceedsOnce(E2eEnvironment env, String xRoadClient) {
        callService(env, SS0_ENV, xRoadClient, MOCK1_SERVICE_PATH)
                .statusCode(HttpURLConnection.HTTP_OK)
                .body("message", equalTo("Hello, world from POST service!"));
    }

    /**
     * Polls the provider through ss0 until the revoked member's call is refused with the exact
     * refusal XRDADR-50 promises: HTTP 500, the {@code X-Road-Error} header and the body's
     * {@code type} both equal to {@link #EXPECTED_FAULT_CODE}.
     */
    private void awaitDenied(E2eEnvironment env, String xRoadClient) {
        Awaitility.await()
                .pollInterval(DENIAL_POLL_INTERVAL)
                .timeout(DENIAL_POLL_TIMEOUT)
                .ignoreExceptions()
                .untilAsserted(() ->
                        callService(env, SS0_ENV, xRoadClient, MOCK1_SERVICE_PATH)
                                .statusCode(HttpURLConnection.HTTP_INTERNAL_ERROR)
                                .header(MimeUtils.HEADER_ERROR, equalTo(EXPECTED_FAULT_CODE))
                                .body("type", equalTo(EXPECTED_FAULT_CODE)));
    }

    private void assertSoapSucceeds(E2eEnvironment env, String memberCode, String subsystemCode) {
        Awaitility.await()
                .pollInterval(BASELINE_POLL_INTERVAL)
                .timeout(BASELINE_POLL_TIMEOUT)
                .ignoreExceptions()
                .untilAsserted(() ->
                        sendSoapRequest(env, memberCode, subsystemCode)
                                .statusCode(HttpURLConnection.HTTP_OK)
                                .body(matchesPattern(SsProxyMessageFlowTest.GET_RANDOM_RESPONSE_PATTERN)));
    }

    /**
     * Sends the SOAP request once, with no retry, and asserts the call succeeds: used for the control
     * member's post-revoke check, so a wrong denial that clears before the next poll still fails the test.
     */
    private void assertSoapSucceedsOnce(E2eEnvironment env, String memberCode, String subsystemCode) {
        sendSoapRequest(env, memberCode, subsystemCode)
                .statusCode(HttpURLConnection.HTTP_OK)
                .body(matchesPattern(SsProxyMessageFlowTest.GET_RANDOM_RESPONSE_PATTERN));
    }

    /**
     * Polls the provider through ss0 until the revoked member's SOAP call carries a fault whose
     * {@code faultcode} equals {@link #EXPECTED_FAULT_CODE}.
     */
    private void awaitSoapDenied(E2eEnvironment env, String memberCode, String subsystemCode) {
        Awaitility.await()
                .pollInterval(DENIAL_POLL_INTERVAL)
                .timeout(DENIAL_POLL_TIMEOUT)
                .ignoreExceptions()
                .untilAsserted(() ->
                        sendSoapRequest(env, memberCode, subsystemCode)
                                .body(matchesPattern(SOAP_ACCESS_DENIED_FAULT_PATTERN)));
    }

    private ValidatableResponse sendSoapRequest(E2eEnvironment env, String memberCode, String subsystemCode) {
        var mapping = env.getContainerMapping(SS0_ENV, SsStackSetup.PROXY, SsStackSetup.Port.PROXY);
        var body = SOAP_GET_RANDOM_REQUEST.formatted(X_ROAD_INSTANCE, MEMBER_CLASS, memberCode, subsystemCode,
                "ID-" + memberCode);
        return RestAssuredFactory.given()
                .config(RestAssured.config()
                        .xmlConfig(xmlConfig()
                                .namespaceAware(true)
                                .declareNamespace("soapenv", "http://schemas.xmlsoap.org/soap/envelope/")))
                .body(body)
                .header("Content-Type", "text/xml")
                .post("http://%s:%s".formatted(mapping.host(), mapping.port()))
                .then();
    }
}
