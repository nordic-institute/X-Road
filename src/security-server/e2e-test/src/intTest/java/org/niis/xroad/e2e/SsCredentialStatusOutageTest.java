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
import org.junit.jupiter.api.parallel.Isolated;
import org.niis.xroad.e2e.AdminApi.AdminSession;

import java.util.Map;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.e2e.AdminApi.ISSUED_CREDENTIAL_STATUS;
import static org.niis.xroad.e2e.AdminApi.KIND_KEY;
import static org.niis.xroad.e2e.AdminApi.MEMBER_KIND;
import static org.niis.xroad.e2e.AdminApi.SYSTEM_KIND;
import static org.niis.xroad.e2e.AdminApi.adminBaseUrl;
import static org.niis.xroad.e2e.AdminApi.awaitAllParticipantContexts;
import static org.niis.xroad.e2e.AdminApi.hasCredentialStatus;
import static org.niis.xroad.e2e.AdminApi.isContextCreated;
import static org.niis.xroad.e2e.AdminApi.login;
import static org.niis.xroad.e2e.IssuerOutageOps.DEFAULT_ISSUER_DATA_FRESHNESS_SECONDS;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Proves that the {@code credential_status} of every participant context of ss1, the SYSTEM one and each member's,
 * is UNUSABLE while the Central Server's status list is unreachable, and returns to ISSUED once it is reachable
 * again. The Issuer Service is stopped, so the identity hub's download of the status list is refused. The maximum
 * age for issuer data is shortened first, so the identity hub does not keep serving its stored copy for the whole
 * outage. The scenario recreates ss1's identity hub with a short status list cache and a short credential check
 * period when it starts, and with the defaults when it ends, so no other scenario sees the short values.
 *
 * <p>When it ends, also on failure, it starts the Issuer Service, removes the shortened maximum age, waits until ss1,
 * and ss0 when it runs separate dataspace services, have downloaded the default maximum age, recreates the identity
 * hub with the defaults and waits until every ss1 credential is ISSUED again. It acts only on ss1, which always runs
 * separate dataspace services, so it runs with either kind of ss0. It is isolated, and it is skipped in a legacy ACL
 * run and in an environment without {@link IssuerOutageOps}.
 */
@DisplayName("SS dataspace - credential status shows UNUSABLE during a status list outage")
@Order(421)
@Isolated
class SsCredentialStatusOutageTest extends E2eTest {

    private static final String SS0_ENV = "ss0";
    private static final String SS1_ENV = "ss1";
    private static final String STATUS_UNUSABLE = "UNUSABLE";

    private static final int SHORT_MAXIMUM_AGE_SECONDS = 15;

    @Test
    @DisplayName("Every ss1 context shows UNUSABLE while the status list is unreachable and ISSUED again after")
    void credentialStatusFollowsTheStatusListOutage(E2eEnvironment env) throws Exception {
        Assumptions.assumeFalse(AclParityProperties.isLegacyRun(), "a legacy run has no Issuer Service to stop");
        Assumptions.assumeTrue(env instanceof IssuerOutageOps,
                () -> "%s cannot stop the Issuer Service and recreate the identity hub"
                        .formatted(env.getClass().getSimpleName()));

        var ops = (IssuerOutageOps) env;
        var baseUrl = adminBaseUrl(env, SS1_ENV);

        given("the environment is initialized", () -> assertThat(env.isInitialized()).isTrue());
        var session = given("an admin session is established on ss1", () -> login(baseUrl));

        try (AutoCloseable _ = () -> restoreIdentityHub(ops, baseUrl, session);
             AutoCloseable _ = () -> awaitDefaultMaximumAge(ops);
             AutoCloseable _ = ops::restoreIssuerServiceAndMaximumAge) {
            given("ss1's identity hub has a short status list cache and credential check period",
                    () -> ops.recreateIdentityHubWithShortStatusTimings(SS1_ENV));
            and("every ss1 credential is ISSUED", () -> awaitEveryCredential(baseUrl, session,
                    ISSUED_CREDENTIAL_STATUS, hasCredentialStatus(ISSUED_CREDENTIAL_STATUS)));
            when("the maximum age is shortened", () -> ops.setIssuerDataFreshnessSeconds(SHORT_MAXIMUM_AGE_SECONDS));
            and("the maximum age reaches ss1",
                    () -> ops.awaitIssuerDataFreshnessDelivered(SS1_ENV, SHORT_MAXIMUM_AGE_SECONDS));
            when("the Issuer Service is stopped", ops::stopIssuerService);
            then("every ss1 credential is UNUSABLE and its context exists", () -> awaitEveryCredential(baseUrl, session,
                    STATUS_UNUSABLE, hasCredentialStatus(STATUS_UNUSABLE).and(isContextCreated())));
            when("the Issuer Service is started again", ops::startIssuerService);
            then("every ss1 credential is ISSUED again", () -> awaitEveryCredential(baseUrl, session,
                    ISSUED_CREDENTIAL_STATUS + " again", hasCredentialStatus(ISSUED_CREDENTIAL_STATUS)));
        }
    }

    private static void awaitEveryCredential(String baseUrl, AdminSession session, String expectedStatus,
                                             Predicate<Map<String, Object>> done) {
        var alias = "every credential of ss1 is " + expectedStatus;
        var contexts = awaitAllParticipantContexts(baseUrl, session, alias, done);
        assertThat(contexts).as("participant contexts of ss1, %s", alias)
                .extracting(context -> context.get(KIND_KEY))
                .contains(SYSTEM_KIND, MEMBER_KIND);
    }

    private static void restoreIdentityHub(IssuerOutageOps ops, String baseUrl, AdminSession session) {
        ops.recreateIdentityHubWithDefaultStatusTimings(SS1_ENV);
        awaitEveryCredential(baseUrl, session, ISSUED_CREDENTIAL_STATUS + " after the identity hub restore",
                hasCredentialStatus(ISSUED_CREDENTIAL_STATUS));
    }

    private static void awaitDefaultMaximumAge(IssuerOutageOps ops) {
        if (ops.ss0RunsSeparateDataspaceServices()) {
            ops.awaitIssuerDataFreshnessDelivered(SS0_ENV, DEFAULT_ISSUER_DATA_FRESHNESS_SECONDS);
        }
        ops.awaitIssuerDataFreshnessDelivered(SS1_ENV, DEFAULT_ISSUER_DATA_FRESHNESS_SECONDS);
    }
}
