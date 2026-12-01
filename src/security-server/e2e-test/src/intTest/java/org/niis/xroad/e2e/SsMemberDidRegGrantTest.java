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
package org.niis.xroad.e2e;

import lombok.extern.slf4j.Slf4j;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.niis.xroad.e2e.AdminApi.AdminSession;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.niis.xroad.e2e.AdminApi.PUBLISHED_STATE;
import static org.niis.xroad.e2e.AdminApi.addLocalClient;
import static org.niis.xroad.e2e.AdminApi.adminBaseUrl;
import static org.niis.xroad.e2e.AdminApi.awaitClientRegistered;
import static org.niis.xroad.e2e.AdminApi.awaitMemberContextAbsent;
import static org.niis.xroad.e2e.AdminApi.awaitMemberPublication;
import static org.niis.xroad.e2e.AdminApi.awaitSystemValuesPublished;
import static org.niis.xroad.e2e.AdminApi.deleteClient;
import static org.niis.xroad.e2e.AdminApi.grantConsumerAccessRights;
import static org.niis.xroad.e2e.AdminApi.login;
import static org.niis.xroad.e2e.AdminApi.registerClient;
import static org.niis.xroad.e2e.AdminApi.revokeConsumerAccessRights;
import static org.niis.xroad.e2e.AdminApi.revokeConsumerAccessRightsIfPresent;
import static org.niis.xroad.e2e.AdminApi.unregisterClient;
import static org.niis.xroad.e2e.SignCertificateOps.provisionSignCertificate;
import static org.niis.xroad.e2e.parity.acl.AclParticipants.MANAGEMENT;
import static org.niis.xroad.e2e.parity.acl.AclParticipants.OWNERS_GROUP;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Member DIDs travel to the Central Server through the management Security Server, which offers the
 * {@code memberDidReg} service only when its security server owners group holds the access right. A server upgraded
 * from X-Road 7 sits in that state until an operator adds the right. The scenario shows what happens around that
 * step: with the right missing, a member's DID stays not sent with a send failure, and once the right is granted the
 * Security Server publishes the DID on its own retry.
 *
 * <p>A member that was just registered has no publication state when it is bound, the same as a member of an
 * upgraded server, so the scenario needs no database write to simulate the upgrade. It revokes the right on ss0,
 * registers a new member on ss1, waits for the failure, grants the right again and waits for PUBLISHED. The right and
 * the member are restored afterwards. Both restore steps always run; a failed restore step fails the test, and when
 * the scenario itself failed, that failure stays the reported one and the restore failures are attached to it.
 *
 * <p>A failed member send pauses all member sends of the server for the backoff period, and the revoked right also
 * stops the member sends of ss0 itself. The scenario therefore ends only after the member is PUBLISHED, which
 * clears the pause.
 *
 * <p><b>Ordering.</b> The member sends and their retries add message log records on both servers, so the scenario
 * runs after {@link SsMessagelogArchiveTest} and {@link SsMonitoringTest}, whose assertions depend on the traffic
 * of the whole run, and after the scenarios that add members and wait for their publication. It runs before
 * {@link SsIssuerOutageTest}, which stops the Issuer Service and restarts the control plane of ss0, so the
 * publication path is undisturbed.
 */
@Slf4j
@DisplayName("SS dataspace - member DIDs published after the memberDidReg grant")
@Order(410)
@Isolated
class SsMemberDidRegGrantTest extends E2eTest {

    private static final String SS0_ENV = "ss0";
    private static final String SS1_ENV = "ss1";

    private static final String MEMBER_DID_REG_SERVICE = "memberDidReg";

    private static final String NEW_MEMBER_ID = "DEV:COM:222";
    private static final String NEW_CLIENT_ID = NEW_MEMBER_ID + ":UpgradedService";

    private static final String ACCESS_DENIED_REASON = "SEND_FAILURE: server.serverproxy.access_denied";
    private static final String NOT_SENT_STATE = "NOT_SENT";

    private static final Duration ACCESS_CACHE_MARGIN = Duration.ofSeconds(15);
    private static final Duration MEMBER_REMOVAL_POLL_TIMEOUT = Duration.ofMinutes(3);

    @Test
    @DisplayName("A member DID stays not sent while memberDidReg is not granted, then is published once it is")
    void memberDidIsPublishedAfterTheMemberDidRegGrant(E2eEnvironment env) {
        assumeFalse(AclParityProperties.isLegacyRun(), "a legacy run has no Issuer Service, so nothing is published");
        given("the environment is initialized", () -> assertThat(env.isInitialized()).isTrue());

        var ss0BaseUrl = adminBaseUrl(env, SS0_ENV);
        var ss1BaseUrl = adminBaseUrl(env, SS1_ENV);
        var csBaseUrl = CentralServerApi.baseUrl(env);

        var ss0Session = given("an admin session is established on ss0", () -> login(ss0BaseUrl));
        var ss1Session = given("an admin session is established on ss1", () -> login(ss1BaseUrl));
        var csSession = given("an admin session is established on the Central Server", () -> login(csBaseUrl));

        given("ss1's SYSTEM values are PUBLISHED", () -> awaitSystemValuesPublished(ss1BaseUrl, ss1Session, SS1_ENV));

        var grantCreatedBySetup = given("the security server owners group holds memberDidReg on ss0's management "
                + "subsystem", () -> grantConsumerAccessRights(ss0BaseUrl, ss0Session, MANAGEMENT, OWNERS_GROUP,
                MEMBER_DID_REG_SERVICE));

        try {
            when("the memberDidReg access right of the security server owners group is revoked", () ->
                    revokeConsumerAccessRights(ss0BaseUrl, ss0Session, MANAGEMENT,
                            OWNERS_GROUP, MEMBER_DID_REG_SERVICE));

            and("the revocation has passed ss0's access right cache", () -> awaitCachePeriod(env));

            and("a new member is added to ss1 as a local client with a CA-signed sign certificate", () -> {
                addLocalClient(ss1BaseUrl, ss1Session, NEW_CLIENT_ID);
                provisionSignCertificate(env, SS1_ENV, ss1Session, NEW_MEMBER_ID);
            });

            and("its registration is submitted, approved and reported REGISTERED by ss1", () -> {
                registerClient(ss1BaseUrl, ss1Session, NEW_CLIENT_ID);
                awaitClientRegistered(ss1BaseUrl, ss1Session, csBaseUrl, csSession, NEW_CLIENT_ID);
            });

            then("ss1 reports the new member's DID as NOT_SENT with the access_denied send failure", () ->
                    awaitMemberPublication(ss1BaseUrl, ss1Session, NEW_MEMBER_ID,
                            "member %s is NOT_SENT with %s".formatted(NEW_MEMBER_ID, ACCESS_DENIED_REASON),
                            SsMemberDidRegGrantTest::isNotSentWithAccessDenied));

            when("the memberDidReg access right is granted to the security server owners group again", () ->
                    grantConsumerAccessRights(ss0BaseUrl, ss0Session, MANAGEMENT,
                            OWNERS_GROUP, MEMBER_DID_REG_SERVICE));

            then("ss1 retries on its own and reports the new member's DID as PUBLISHED", () ->
                    awaitMemberPublication(ss1BaseUrl, ss1Session, NEW_MEMBER_ID,
                            "member %s is PUBLISHED".formatted(NEW_MEMBER_ID),
                            context -> PUBLISHED_STATE.equals(context.get("publication_state"))));
        } catch (Exception | AssertionError scenarioFailure) {
            cleanUp(ss0BaseUrl, ss0Session, ss1BaseUrl, ss1Session, grantCreatedBySetup)
                    .attachTo(scenarioFailure);
            throw scenarioFailure;
        }
        cleanUp(ss0BaseUrl, ss0Session, ss1BaseUrl, ss1Session, grantCreatedBySetup).failIfAny();
    }

    private static boolean isNotSentWithAccessDenied(Map<String, Object> context) {
        return NOT_SENT_STATE.equals(context.get("publication_state"))
                && ACCESS_DENIED_REASON.equals(context.get("publication_reason"));
    }

    private static void awaitCachePeriod(E2eEnvironment env) {
        var wait = env.serverConfCachePeriod().plus(ACCESS_CACHE_MARGIN);
        Awaitility.await().pollDelay(wait).atMost(wait.plus(ACCESS_CACHE_MARGIN)).until(() -> true);
    }

    private static Cleanup cleanUp(String ss0BaseUrl, AdminSession ss0Session, String ss1BaseUrl,
                                   AdminSession ss1Session, boolean grantCreatedBySetup) {
        var cleanup = new Cleanup();
        cleanup.run("restore the memberDidReg access right on ss0", () ->
                restoreMemberDidRegRight(ss0BaseUrl, ss0Session, grantCreatedBySetup));
        removeNewMember(ss1BaseUrl, ss1Session, cleanup);
        return cleanup;
    }

    private static void restoreMemberDidRegRight(String baseUrl, AdminSession session, boolean grantCreatedBySetup) {
        if (grantCreatedBySetup) {
            revokeConsumerAccessRightsIfPresent(baseUrl, session, MANAGEMENT, OWNERS_GROUP, MEMBER_DID_REG_SERVICE);
        } else {
            grantConsumerAccessRights(baseUrl, session, MANAGEMENT, OWNERS_GROUP, MEMBER_DID_REG_SERVICE);
        }
    }

    private static void removeNewMember(String baseUrl, AdminSession session, Cleanup cleanup) {
        cleanup.run("unregister the new client on ss1", () -> unregisterClient(baseUrl, session, NEW_CLIENT_ID));
        var deleted = cleanup.run("delete the new client from ss1", () ->
                deleteClient(baseUrl, session, NEW_CLIENT_ID));
        if (deleted) {
            cleanup.run("wait until the new member is gone from ss1's provisioning status", () ->
                    awaitMemberContextAbsent(baseUrl, session, NEW_MEMBER_ID, MEMBER_REMOVAL_POLL_TIMEOUT));
        }
    }

    /** Runs the cleanup steps one by one and keeps the failure of each step instead of stopping at the first. */
    private static final class Cleanup {
        private final List<StepFailure> failures = new ArrayList<>();

        boolean run(String step, Runnable action) {
            try {
                action.run();
                return true;
            } catch (Exception | AssertionError e) {
                log.warn("Cleanup step failed: {}", step, e);
                failures.add(new StepFailure(step, e));
                return false;
            }
        }

        void attachTo(Throwable scenarioFailure) {
            failures.forEach(failure -> scenarioFailure.addSuppressed(failure.toException()));
        }

        void failIfAny() {
            if (failures.isEmpty()) {
                return;
            }
            var steps = failures.stream().map(StepFailure::step).toList();
            var error = new IllegalStateException(
                    "The scenario passed, but its cleanup failed: " + String.join("; ", steps),
                    failures.getFirst().cause());
            failures.stream().skip(1).forEach(failure -> error.addSuppressed(failure.toException()));
            throw error;
        }
    }

    private record StepFailure(String step, Throwable cause) {
        IllegalStateException toException() {
            return new IllegalStateException("Cleanup step failed: " + step, cause);
        }
    }
}
