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
package org.niis.xroad.cs.test.api.issuerservice;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.GeneralName;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.util.io.pem.PemObject;
import org.bouncycastle.util.io.pem.PemWriter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceAccessMode;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.ResourceLocks;
import org.niis.xroad.cs.test.api.CsApiTest;
import org.niis.xroad.cs.test.api.CsBaselineSeeder;
import org.niis.xroad.cs.test.api.admin.IssuerServiceAdminClient;
import org.niis.xroad.cs.test.api.admin.TrustedIssuersAdminClient;

import java.io.StringWriter;
import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * API tests for the Central Server Issuer Service host and issuer keys: the host, the status and the
 * issuer removal, and the key list, key store list and key add endpoints with their refusals.
 */
@SuppressWarnings("checkstyle:magicnumber")
class IssuerServiceApiTest extends CsApiTest {

    /** Shared with {@code DsTlsCertificateApiTest}: both read the one connector TLS certificate slot. */
    private static final String VAULT_SECRET_PATH = "/v1/xrd-secret/tls/ds-https";
    private static final String VAULT_RESOURCE_LOCK = "ds-tls-vault-slot";
    private static final String LEASE_OWNER_NODE = "issuer-status-api-test";
    private static final String ISSUER_PARTICIPANT_ID = "issuer";
    private static final String ISSUER_KEY_STORE_ID = "central-server-secret-store";
    private static final String OTHER_PARTICIPANT_ID = "other";
    private static final String ISSUER_NOT_FOUND = "issuer_not_found";
    private static final String ISSUER_SERVICE_UNAVAILABLE = "issuer_service_unavailable";
    private static final String ISSUER_SERVICE_ALREADY_BOUND = "issuer_service_already_bound";

    /**
     * This stack runs no Issuer Service: {@link org.niis.xroad.cs.admin.core.dataspace.IssuerProvisioningRpcClient
     * #canSign} always falls back to its deadline, so a "can sign" probe never answers quicker than that - a
     * generous margin above it still catches a probe that hangs instead of failing fast.
     */
    private static final Duration CAN_SIGN_PROBE_MARGIN = Duration.ofSeconds(10);

    @Test
    @ResourceLock("issuer-service-host")
    void settingTheHostIsReflectedByTheNextGet(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        // The seeder sets a host before any test runs. Setting that host again keeps the seeded host for
        // the tests that follow; the destructive phase covers changing it to a different host.
        var stateBeforeSet = given("the current issuer service state", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .extract().jsonPath());

        var host = stateBeforeSet.getString("host");

        if (!stateBeforeSet.getBoolean("bound")) {
            when("the current host is set again", () ->
                    issuerService.setIssuerServiceHost(host)
                            .statusCode(200)
                            .body("host", equalTo(host))
                            .body("bound", equalTo(false)));

            then("a following get returns the same host", () ->
                    issuerService.getIssuerServiceState()
                            .statusCode(200)
                            .body("host", equalTo(host))
                            .body("bound", equalTo(false)));
        } else {
            then("a following get still returns the already-bound host", () ->
                    issuerService.getIssuerServiceState()
                            .statusCode(200)
                            .body("host", equalTo(host)));
        }
    }

    @Test
    @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ)
    void settingTheHostIsForbiddenWithoutThePermission(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newManagementServiceOnlySession());

        then("setting the host is forbidden", () ->
                issuerService.setIssuerServiceHost("cs.example.org")
                        .statusCode(403));
    }

    @Test
    @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ_WRITE)
    void settingAnInvalidHostIsRejected(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        var hostBeforeRejection = given("the current issuer service host", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .extract().jsonPath().getString("host"));

        when("an invalid host is set", () ->
                issuerService.setIssuerServiceHost("not a valid host")
                        .statusCode(400)
                        .body("error.code", equalTo("invalid_dns_name")));

        then("the stored host is unchanged", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .body("host", equalTo(hostBeforeRejection)));
    }

    @Test
    @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ_WRITE)
    void settingLocalhostIsRejected(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        var hostBeforeRejection = given("the current issuer service host", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .extract().jsonPath().getString("host"));

        when("localhost is set", () ->
                issuerService.setIssuerServiceHost("localhost")
                        .statusCode(400)
                        .body("error.code", equalTo("invalid_dns_name")));

        then("the stored host is unchanged", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .body("host", equalTo(hostBeforeRejection)));
    }

    @Test
    @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ_WRITE)
    void startingInitializationIsRefusedWhenTheHostIsUnset(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        var stateBeforeClear = given("the current issuer service state", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .extract().jsonPath());

        // The host can never be unset again once bound, so on a warm stack already bound by an earlier
        // run the host-unset path can no longer be produced.
        assumeFalse(stateBeforeClear.getBoolean("bound"), "the issuer is already bound; the host-unset path cannot be produced");

        var host = stateBeforeClear.getString("host");
        when("the issuer service host is cleared", seeder::clearIssuerServiceHost);
        try {
            then("initialization is refused because the host is unset", () ->
                    issuerService.initialize()
                            .statusCode(409)
                            .body("error.code", equalTo("issuer_service_host_not_set")));
        } finally {
            issuerService.setIssuerServiceHost(host).statusCode(200);
        }
    }

    @Test
    @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ)
    void startingInitializationIsForbiddenWithoutThePermission(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newManagementServiceOnlySession());

        then("starting initialization is forbidden", () ->
                issuerService.initialize()
                        .statusCode(403));
    }

    @Test
    void listingIssuerKeysAndKeyStoresIsForbiddenWithoutThePermission(CsBaselineSeeder seeder) {
        var managementServiceOnly = new IssuerServiceAdminClient(seeder.newManagementServiceOnlySession());
        var systemAdministratorOnly = new IssuerServiceAdminClient(seeder.newSystemAdministratorOnlySession());

        then("listing the issuer keys is forbidden without the permission", () ->
                managementServiceOnly.getIssuerKeys(ISSUER_PARTICIPANT_ID)
                        .statusCode(403));

        and("listing the key stores is forbidden without the permission", () ->
                managementServiceOnly.getKeyStores()
                        .statusCode(403));

        and("listing the issuer keys is forbidden for a system administrator", () ->
                systemAdministratorOnly.getIssuerKeys(ISSUER_PARTICIPANT_ID)
                        .statusCode(403));

        and("listing the key stores is forbidden for a system administrator", () ->
                systemAdministratorOnly.getKeyStores()
                        .statusCode(403));
    }

    @Test
    void addingAnIssuerKeyIsForbiddenWithoutTheGeneratePermission(CsBaselineSeeder seeder) {
        var managementServiceOnly = new IssuerServiceAdminClient(seeder.newManagementServiceOnlySession());
        var systemAdministratorOnly = new IssuerServiceAdminClient(seeder.newSystemAdministratorOnlySession());

        then("adding an issuer key is forbidden without the permission", () ->
                managementServiceOnly.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                        .statusCode(403));

        and("adding an issuer key is forbidden for a system administrator", () ->
                systemAdministratorOnly.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                        .statusCode(403));
    }

    @Test
    void securityOfficerListsTheCentralServerSecretStoreAsAKeyStore(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        then("the key stores include the Central Server secret store", () ->
                issuerService.getKeyStores()
                        .statusCode(200)
                        .body("id", hasItem(ISSUER_KEY_STORE_ID)));
    }

    /**
     * Runs in the destructive phase: once any issuer identity is bound, even a removed one, the issuer counts as
     * set up, so the test deletes every {@code issuer_dids} row first and binds the active identity again
     * afterwards for the tests that follow.
     */
    @Test
    @Tag("destructive")
    void addingAnIssuerKeyIsRefusedAsNotFoundWhenNoIssuerIsSetUp(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        try {
            given("no issuer identity is bound", seeder::deleteIssuerBindings);

            then("adding a key is refused because no issuer is set up", () ->
                    issuerService.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                            .statusCode(404)
                            .body("error.code", equalTo(ISSUER_NOT_FOUND)));

            and("listing the keys is refused for the same reason", () ->
                    issuerService.getIssuerKeys(ISSUER_PARTICIPANT_ID)
                            .statusCode(404)
                            .body("error.code", equalTo(ISSUER_NOT_FOUND)));
        } finally {
            seeder.bindIssuerIdentity();
        }
    }

    /**
     * The lease is held directly against its Postgres row rather than through a real set-up run, because
     * this stack has no reachable Issuer Service to run one against. Once the issuer identity is bound,
     * holding the lease no longer changes the overall status (it only matters pre-bind), so on a warm
     * stack already bound by an earlier run's destructive phase this outcome can no longer be produced.
     */
    @Test
    @ResourceLocks({
            @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ),
            @ResourceLock(value = VAULT_RESOURCE_LOCK, mode = ResourceAccessMode.READ_WRITE)
    })
    void statusShowsInitializingWhileARunHoldsTheLeaseAndRevertsWhenItEnds(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        var stateBefore = given("the current issuer service state", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .extract().jsonPath());

        assumeFalse(stateBefore.getBoolean("bound"),
                "the issuer is already bound; holding the lease no longer changes the overall status");

        var host = stateBefore.getString("host");
        var certificateMock = validConnectorCertificateMock(host);

        given("a valid connector TLS certificate mocked for the issuer host", () ->
                seeder.mockExpectation(certificateMock));
        try {
            var statusBeforeLease = when("the status is read with no run in progress", () ->
                    issuerService.getIssuerServiceState()
                            .statusCode(200)
                            .body("run_in_progress", equalTo(false))
                            .extract().jsonPath().getString("status"));

            given("an initialization run holds the lease", () -> seeder.acquireIssuerSetUpLease(LEASE_OWNER_NODE));
            try {
                then("the status reports a run in progress and the overall state as initializing", () ->
                        issuerService.getIssuerServiceState()
                                .statusCode(200)
                                .body("run_in_progress", equalTo(true))
                                .body("status", equalTo("INITIALIZING")));
            } finally {
                seeder.releaseIssuerSetUpLease();
            }

            and("the status reverts to its value from before the lease was held", () ->
                    issuerService.getIssuerServiceState()
                            .statusCode(200)
                            .body("run_in_progress", equalTo(false))
                            .body("status", equalTo(statusBeforeLease)));
        } finally {
            seeder.clearMockExpectations(VAULT_SECRET_PATH);
        }
    }

    /**
     * Runs in the destructive phase: binding is permanent, and there is no API to undo it. The issuer
     * identity is bound here by inserting an {@code issuer_dids} row directly, because this stack has no
     * reachable Issuer Service to run set-up against. Idempotent across reruns on a warm stack: if the
     * issuer identity is already bound from an earlier run, the already-bound host is used instead of
     * setting a new one.
     */
    @Test
    @Tag("destructive")
    @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ_WRITE)
    void aHostChangeIsRefusedOnceTheIssuerIdentityIsBound(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        var stateBeforeBinding = given("the current issuer service state", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .extract().jsonPath());

        String boundHost = stateBeforeBinding.getString("host");
        if (!stateBeforeBinding.getBoolean("bound")) {
            boundHost = when("a host is set before binding", () ->
                    issuerService.setIssuerServiceHost("issuer.example.org")
                            .statusCode(200)
                            .body("bound", equalTo(false))
                            .extract().jsonPath().getString("host"));

            seeder.bindIssuerIdentity();
        }
        var host = boundHost;

        then("a following get reports the host as bound", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .body("host", equalTo(host))
                        .body("bound", equalTo(true)));

        when("a different host is set after binding", () ->
                issuerService.setIssuerServiceHost("other-" + host)
                        .statusCode(409)
                        .body("error.code", equalTo(ISSUER_SERVICE_ALREADY_BOUND))
                        .body("error.metadata[0]", equalTo(host)));

        when("the same host is set again after binding", () ->
                issuerService.setIssuerServiceHost(host)
                        .statusCode(409)
                        .body("error.code", equalTo(ISSUER_SERVICE_ALREADY_BOUND)));

        then("the stored host is unchanged and still reported as bound", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .body("host", equalTo(host))
                        .body("bound", equalTo(true)));
    }

    /**
     * Runs in the destructive phase alongside {@link #aHostChangeIsRefusedOnceTheIssuerIdentityIsBound}:
     * seeds an active issuer identity, also when an earlier test removed it. This stack runs no Issuer
     * Service, so once bound the "can sign" probe always fails; which cause it reports depends on how the
     * RPC client fails in this tier, so only its presence is asserted here.
     */
    @Test
    @Tag("destructive")
    void statusShowsCannotSignWithACauseWhenTheIssuerServiceIsUnreachable(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        given("an active issuer identity is seeded", seeder::bindIssuerIdentity);

        var start = Instant.now();
        then("the status reports cannot-sign with a cause and the overall state as failed, "
                + "within the can-sign deadline", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .body("bound", equalTo(true))
                        .body("can_sign", equalTo(false))
                        .body("can_sign_cause", notNullValue())
                        .body("status", equalTo("FAILED")));
        var elapsed = Duration.between(start, Instant.now());

        assertTrue(elapsed.compareTo(CAN_SIGN_PROBE_MARGIN) < 0,
                "status read took " + elapsed + ", expected it to return within the can-sign deadline");
    }

    /**
     * Runs in the destructive phase: the add endpoint needs an active bound issuer, which this stack can only
     * get by seeding the row directly. The seeder makes the issuer active again if an earlier destructive
     * test removed it, so this holds whichever destructive test ran first.
     */
    @Test
    @Tag("destructive")
    void addingAnIssuerKeyWithAnUnknownKeyStoreIsRejected(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        given("an active issuer identity is seeded", seeder::bindIssuerIdentity);

        then("adding a key to an unknown key store is rejected", () ->
                issuerService.addIssuerKey(ISSUER_PARTICIPANT_ID, "unknown-store")
                        .statusCode(400)
                        .body("error.code", equalTo("issuer_key_store_unknown")));
    }

    /**
     * Runs in the destructive phase: needs an active bound issuer (see
     * {@link #addingAnIssuerKeyWithAnUnknownKeyStoreIsRejected}). The lease is held directly against its
     * Postgres row, under this Central Server's own node name, as a running add on this node would hold it.
     * A refused add must leave the lease in place, so a second add is refused too.
     */
    @Test
    @Tag("destructive")
    void addingAnIssuerKeyWhileAnOperationHoldsTheLeaseIsAConflict(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        given("an active issuer identity is seeded", seeder::bindIssuerIdentity);
        given("an operation on this node holds the lease",
                () -> seeder.acquireIssuerSetUpLease(CsBaselineSeeder.CENTRAL_SERVER_NODE));
        try {
            then("adding a key is refused as an operation in progress", () ->
                    issuerService.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                            .statusCode(409)
                            .body("error.code", equalTo("issuer_operation_in_progress")));

            and("adding a key again is still refused, so the refusal kept the lease", () ->
                    issuerService.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                            .statusCode(409)
                            .body("error.code", equalTo("issuer_operation_in_progress")));
        } finally {
            seeder.releaseIssuerSetUpLease();
        }
    }

    /**
     * Runs in the destructive phase: needs an active bound issuer (see
     * {@link #addingAnIssuerKeyWithAnUnknownKeyStoreIsRejected}). This stack has no reachable Issuer Service,
     * so the 201 case cannot run here. The add call has to pass authorization, the issuer check, the key
     * store check and the lease, and so reach the Issuer Service call, which fails at once with
     * {@code issuer_service_unavailable}. A second add gets the same answer: a lease kept by the first
     * failed call would turn it into a conflict. The test releases the lease in case a failed call kept it.
     */
    @Test
    @Tag("destructive")
    void addingAnIssuerKeyAsASecurityOfficerReachesTheIssuerService(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        given("an active issuer identity is seeded", seeder::bindIssuerIdentity);
        try {
            then("a key add reaches the Issuer Service call, which is unreachable", () ->
                    issuerService.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                            .statusCode(503)
                            .body("error.code", equalTo(ISSUER_SERVICE_UNAVAILABLE)));

            and("a second key add gets the same answer, so the failed call kept no lease", () ->
                    issuerService.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                            .statusCode(503)
                            .body("error.code", equalTo(ISSUER_SERVICE_UNAVAILABLE)));
        } finally {
            seeder.releaseIssuerSetUpLease();
        }
    }

    /**
     * Runs in the destructive phase: with an active issuer bound, a participant id other than the issuer's
     * is refused. Phase 1 has no bound issuer, so it cannot tell this refusal from the no-issuer one.
     */
    @Test
    @Tag("destructive")
    void listingAndAddingKeysForAnotherParticipantIsNotFoundOnceAnIssuerIsBound(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());

        given("an active issuer identity is seeded", seeder::bindIssuerIdentity);

        then("listing the keys of another participant is not found", () ->
                issuerService.getIssuerKeys(OTHER_PARTICIPANT_ID)
                        .statusCode(404)
                        .body("error.code", equalTo(ISSUER_NOT_FOUND)));

        and("adding a key for another participant is not found", () ->
                issuerService.addIssuerKey(OTHER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                        .statusCode(404)
                        .body("error.code", equalTo(ISSUER_NOT_FOUND)));
    }

    /**
     * Runs in the destructive phase: seeds an active bound issuer, then removes it through the
     * trusted-issuers admin API. A removed issuer stays removed: the trusted-issuers list no longer holds
     * its DID, the issuer service state reports bound and {@code REMOVED}, a host change is refused with the
     * already-bound cause, initialization and a key add are refused with the removed cause, and a key list
     * still reaches the Issuer Service and gets {@code issuer_service_unavailable}. The removed state stays
     * for the tests that follow, which call {@link CsBaselineSeeder#bindIssuerIdentity()} when they need an
     * active issuer.
     */
    @Test
    @Tag("destructive")
    @ResourceLock(value = "issuer-service-host", mode = ResourceAccessMode.READ_WRITE)
    void aRemovedIssuerStaysRemovedAcrossSetUpAndHostChange(CsBaselineSeeder seeder) {
        var issuerService = new IssuerServiceAdminClient(seeder.newSecurityOfficerSession());
        var trustedIssuers = new TrustedIssuersAdminClient(seeder.newSecurityOfficerSession());

        given("an active issuer identity is seeded", seeder::bindIssuerIdentity);

        var boundId = when("the trusted-issuers list is read", () ->
                trustedIssuers.list().statusCode(200)
                        .body("did", hasItem(CsBaselineSeeder.BOUND_ISSUER_DID))
                        .extract().jsonPath()
                        .getInt("find { it.did == '" + CsBaselineSeeder.BOUND_ISSUER_DID + "' }.id"));

        and("the bound issuer is removed", () ->
                trustedIssuers.delete(boundId).statusCode(204));

        then("the trusted-issuers list no longer holds the bound DID", () ->
                trustedIssuers.list()
                        .statusCode(200)
                        .body("did", not(hasItem(CsBaselineSeeder.BOUND_ISSUER_DID))));

        and("the issuer service state reports bound and removed", () ->
                issuerService.getIssuerServiceState()
                        .statusCode(200)
                        .body("bound", equalTo(true))
                        .body("status", equalTo("REMOVED")));

        and("a host change is refused because the issuer is already bound", () ->
                issuerService.setIssuerServiceHost("other-removed-issuer.example.org")
                        .statusCode(409)
                        .body("error.code", equalTo(ISSUER_SERVICE_ALREADY_BOUND)));

        and("initialization is refused because the issuer has been removed", () ->
                issuerService.initialize()
                        .statusCode(409)
                        .body("error.code", equalTo("issuer_service_removed")));

        and("adding a key is refused because the issuer has been removed", () ->
                issuerService.addIssuerKey(ISSUER_PARTICIPANT_ID, ISSUER_KEY_STORE_ID)
                        .statusCode(409)
                        .body("error.code", equalTo("issuer_service_removed")));

        and("listing the keys still reaches the Issuer Service call, which is unreachable", () ->
                issuerService.getIssuerKeys(ISSUER_PARTICIPANT_ID)
                        .statusCode(503)
                        .body("error.code", equalTo(ISSUER_SERVICE_UNAVAILABLE)));
    }

    /**
     * Builds a MockServer expectation for the shared {@code tls/ds-https} vault slot: a freshly
     * generated, currently valid certificate carrying the given host as its only DNS subject
     * alternative name, the way {@link org.niis.xroad.cs.admin.core.dataspace.ConnectorCertificateCheck}
     * requires it.
     */
    private static String validConnectorCertificateMock(String host) {
        try {
            var keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            var keyPair = keyPairGenerator.generateKeyPair();

            var subject = new X500Name("CN=" + host);
            var certificateBuilder = new JcaX509v3CertificateBuilder(
                    subject,
                    BigInteger.valueOf(System.nanoTime()),
                    Date.from(Instant.now().minus(1, ChronoUnit.DAYS)),
                    Date.from(Instant.now().plus(365, ChronoUnit.DAYS)),
                    subject,
                    keyPair.getPublic());
            certificateBuilder.addExtension(Extension.subjectAlternativeName, false,
                    new GeneralNames(new GeneralName(GeneralName.dNSName, host)));
            var signer = new JcaContentSignerBuilder("SHA256withRSA").build(keyPair.getPrivate());
            var certificate = new JcaX509CertificateConverter().getCertificate(certificateBuilder.build(signer));

            return """
                    {
                      "httpRequest": {"method": "GET", "path": "%s"},
                      "httpResponse": {
                        "statusCode": 200,
                        "headers": {"Content-Type": ["application/json"]},
                        "body": {
                          "type": "JSON",
                          "json": {
                            "renewable": false,
                            "lease_duration": 0,
                            "data": {
                              "certificate": "%s",
                              "privateKey": "%s"
                            }
                          }
                        }
                      }
                    }
                    """.formatted(VAULT_SECRET_PATH,
                    pemEncode("CERTIFICATE", certificate.getEncoded()),
                    pemEncode("PRIVATE KEY", keyPair.getPrivate().getEncoded()));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build a connector TLS certificate for the issuer status test", e);
        }
    }

    private static String pemEncode(String type, byte[] encoded) {
        try {
            var writer = new StringWriter();
            try (var pemWriter = new PemWriter(writer)) {
                pemWriter.writeObject(new PemObject(type, encoded));
            }
            return writer.toString().replace("\r\n", "\\n").replace("\n", "\\n");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to PEM-encode a " + type + " for the issuer status test", e);
        }
    }
}
