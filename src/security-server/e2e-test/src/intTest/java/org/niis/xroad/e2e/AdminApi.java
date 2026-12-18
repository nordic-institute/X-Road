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

import io.restassured.http.Method;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;
import org.niis.xroad.e2e.container.SsStackSetup;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Predicate;

import static java.net.HttpURLConnection.HTTP_CONFLICT;
import static java.net.HttpURLConnection.HTTP_CREATED;
import static java.net.HttpURLConnection.HTTP_MULT_CHOICE;
import static java.net.HttpURLConnection.HTTP_NOT_FOUND;
import static java.net.HttpURLConnection.HTTP_NO_CONTENT;
import static java.net.HttpURLConnection.HTTP_OK;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Security Server admin REST API access: session login, service-description CRUD, access rights, the
 * client lifecycle, and service lookup, plus the external RPC CA, op-monitor CA and agreement-token key
 * endpoints.
 */
@Slf4j
@UtilityClass
class AdminApi {

    private static final String ADMIN_USERNAME = "xrd";
    private static final String ADMIN_PASSWORD = "secret123!";
    private static final int MEMBER_ID_PARTS = 3;
    private static final int CLIENT_ID_PARTS = 4;
    private static final int MAX_TRAFFIC_INTERVAL_MINUTES = 35_791;
    private static final String REGISTERED_STATUS = "REGISTERED";
    private static final Duration REGISTRATION_POLL_TIMEOUT = Duration.ofMinutes(3);
    private static final Duration REGISTRATION_POLL_INTERVAL = Duration.ofSeconds(3);
    static final String KIND_KEY = "kind";
    static final String SYSTEM_KIND = "SYSTEM";
    static final String MEMBER_KIND = "MEMBER";
    private static final String CREDENTIAL_STATUS_KEY = "credential_status";
    private static final String CONTEXT_CREATED_KEY = "context_created";
    /** The {@code credential_status} of a participant context whose membership credential has been issued. */
    static final String ISSUED_CREDENTIAL_STATUS = "ISSUED";
    private static final Duration CREDENTIAL_STATUS_POLL_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration CREDENTIAL_STATUS_POLL_INTERVAL = Duration.ofSeconds(5);
    static final String REJECTED_STATE = "REJECTED";
    static final String PUBLISHED_STATE = "PUBLISHED";
    private static final String CLIENT_PATH = "/api/v1/clients/{clientId}";
    private static final String CLIENT_SERVICE_DESCRIPTIONS_PATH = CLIENT_PATH + "/service-descriptions";
    static final Duration PUBLICATION_POLL_TIMEOUT = Duration.ofMinutes(8);
    static final Duration PUBLICATION_POLL_INTERVAL = Duration.ofSeconds(5);

    /** The mapped {@code https://host:port} of one environment's admin UI container. */
    static String adminBaseUrl(E2eEnvironment env, String envName) {
        var mapping = env.getContainerMapping(envName, SsStackSetup.UI, SsStackSetup.Port.UI);
        return "https://%s:%s".formatted(mapping.host(), mapping.port());
    }

    /** Logs in as the default admin user, failing the test if the form login does not return 200. */
    static AdminSession login(String baseUrl) {
        var response = RestAssuredFactory.given()
                .formParam("username", ADMIN_USERNAME)
                .formParam("password", ADMIN_PASSWORD)
                .post(baseUrl + "/login");
        assertThat(response.getStatusCode()).as("login to %s", baseUrl).isEqualTo(HTTP_OK);
        return new AdminSession(response.getCookies(), response.getCookie("XSRF-TOKEN"));
    }

    /** A request spec carrying the session's cookies and XSRF header. */
    static RequestSpecification authed(AdminSession session) {
        return RestAssuredFactory.given()
                .cookies(session.cookies())
                .header("X-XSRF-TOKEN", session.xsrfToken());
    }

    /**
     * Sends a JSON body with the session's credentials; the status is left to the caller. The values in
     * {@code pathParams} replace the {@code {name}} placeholders of {@code url} in order, percent-encoded as path
     * segments.
     */
    static Response sendJson(AdminSession session, Method method, String url, String body, Object... pathParams) {
        return authed(session).header("Content-Type", "application/json").body(body).request(method, url, pathParams);
    }

    /** Sends a JSON body and asserts the status, naming the call and the reply body on a mismatch. */
    static Response sendJson(AdminSession session, Method method, String url, String body, int expectedStatus,
                             String call) {
        return sendJsonExpecting(session, method, url, body, expectedStatus, call);
    }

    /**
     * As {@link #sendJson(AdminSession, Method, String, String, int, String)}, with {@code pathParams} filling the
     * {@code {name}} placeholders of {@code url} as in {@link #sendJson(AdminSession, Method, String, String, Object...)}.
     */
    static Response sendJsonExpecting(AdminSession session, Method method, String url, String body, int expectedStatus,
                                      String call, Object... pathParams) {
        var response = sendJson(session, method, url, body, pathParams);
        assertThat(response.getStatusCode()).as("%s: %s", call, response.getBody().asString())
                .isEqualTo(expectedStatus);
        return response;
    }

    /** Finds the id of the service description backing {@code clientId}'s {@code serviceCode} service. */
    static String findServiceDescriptionId(String ss0BaseUrl, AdminSession ss0, String clientId, String serviceCode) {
        var response = authed(ss0).get(ss0BaseUrl + CLIENT_SERVICE_DESCRIPTIONS_PATH, clientId);
        assertThat(response.getStatusCode()).as("list service descriptions for %s", clientId).isEqualTo(HTTP_OK);

        var id = response.jsonPath().getString(
                "find { it.services.find { s -> s.service_code == '" + serviceCode + "' } != null }.id");
        assertThat(id)
                .as("a service description for %s exposing service code %s", clientId, serviceCode)
                .isNotBlank();
        return id;
    }

    /**
     * Enables the service description. {@code ServiceDescriptionService.toggleServices} has no
     * already-enabled check and unconditionally flips the disabled flag, so calling it again on an
     * already-enabled description is a plain, idempotent 200.
     */
    static void enableServiceDescription(String ss0BaseUrl, AdminSession ss0, String serviceDescriptionId) {
        var response = authed(ss0).put(ss0BaseUrl + "/api/v1/service-descriptions/" + serviceDescriptionId + "/enable");
        assertThat(response.getStatusCode())
                .as("enable service description %s", serviceDescriptionId)
                .isEqualTo(HTTP_OK);
    }

    /** Disables the service description, attaching the operator's notice unless it is {@code null}. */
    static void disableServiceDescription(String ss0BaseUrl, AdminSession ss0, String serviceDescriptionId, String notice) {
        var url = ss0BaseUrl + "/api/v1/service-descriptions/" + serviceDescriptionId + "/disable";
        var response = notice == null
                ? authed(ss0).put(url)
                : sendJson(ss0, Method.PUT, url, """
                        {"disabled_notice": "%s"}
                        """.formatted(notice));
        assertThat(response.getStatusCode())
                .as("disable service description %s", serviceDescriptionId)
                .isBetween(HTTP_OK, HTTP_MULT_CHOICE - 1);
    }

    /**
     * Deletes the service description outright, tolerating a rerun where a prior, interrupted attempt
     * already removed it.
     */
    static void deleteServiceDescription(String ss0BaseUrl, AdminSession ss0, String serviceDescriptionId) {
        var response = authed(ss0).delete(ss0BaseUrl + "/api/v1/service-descriptions/" + serviceDescriptionId);
        assertThat(response.getStatusCode())
                .as("delete service description %s (204 first attempt, 404 if a prior attempt already removed it)",
                        serviceDescriptionId)
                .isIn(HTTP_NO_CONTENT, HTTP_NOT_FOUND);
    }

    /** Looks up the backend URL a service is currently configured with. */
    static String discoverBackendUrl(String ss0BaseUrl, AdminSession ss0, String serviceId) {
        var response = authed(ss0).get(ss0BaseUrl + "/api/v1/services/{serviceId}", serviceId);
        assertThat(response.getStatusCode()).as("look up service %s", serviceId).isEqualTo(HTTP_OK);
        return response.jsonPath().getString("url");
    }

    /**
     * Adds a REST service description, tolerating a warm rerun where one with {@code restServiceCode}
     * already exists on this client: {@code ServiceDescriptionService} rejects the duplicate service code
     * with {@code ServiceCodeAlreadyExistsException} (checked ahead of the URL-duplicate case, so a rerun
     * always hits this one), a {@code ConflictException} mapped to 409. Unlike a deterministic client id,
     * the service description's id is not deterministic, so a 409 falls back to
     * {@link #findExistingServiceDescriptionId} instead of returning one.
     */
    static String addRestServiceDescription(String ss0BaseUrl, AdminSession ss0, String clientId, String backendUrl,
                                            String restServiceCode) {
        var body = """
                {
                  "url": "%s",
                  "type": "REST",
                  "rest_service_code": "%s"
                }
                """.formatted(backendUrl, restServiceCode);
        var response = sendJson(ss0, Method.POST, ss0BaseUrl + CLIENT_SERVICE_DESCRIPTIONS_PATH,
                body, clientId);
        if (response.getStatusCode() == HTTP_CONFLICT) {
            log.info("REST service description '{}' already exists for {}; looking up its id instead of adding it again",
                    restServiceCode, clientId);
            return findExistingServiceDescriptionId(ss0BaseUrl, ss0, clientId, backendUrl);
        }
        assertThat(response.getStatusCode()).as("add REST service description for %s", clientId).isEqualTo(HTTP_CREATED);
        return response.jsonPath().getString("id");
    }

    /**
     * Recovers the service description id a 409 from {@link #addRestServiceDescription} could not return:
     * there is no get-by-url endpoint, so the client's service descriptions are listed and matched by the
     * backend URL the caller always uses for that service code.
     */
    static String findExistingServiceDescriptionId(String ss0BaseUrl, AdminSession ss0, String clientId, String backendUrl) {
        var id = findServiceDescriptionIdByUrl(ss0BaseUrl, ss0, clientId, backendUrl);
        assertThat(id)
                .as("an existing service description for %s with backend url %s", clientId, backendUrl)
                .isPresent();
        return id.orElseThrow();
    }

    /** Looks up the id of the client's service description with the given backend URL, if there is one. */
    static Optional<String> findServiceDescriptionIdByUrl(String ss0BaseUrl, AdminSession ss0, String clientId,
                                                         String backendUrl) {
        var response = authed(ss0).get(ss0BaseUrl + CLIENT_SERVICE_DESCRIPTIONS_PATH, clientId);
        assertThat(response.getStatusCode()).as("list service descriptions for %s", clientId).isEqualTo(HTTP_OK);

        return Optional.ofNullable(response.jsonPath().getString("find { it.url == '" + backendUrl + "' }.id"))
                .filter(id -> !id.isBlank());
    }

    /**
     * Grants a consumer access to a provider client's service. Tolerates 409 so this stays safe to run
     * against a substrate where the grant already exists. Returns whether the grant was created.
     */
    static boolean grantConsumerAccessRights(String baseUrl, AdminSession session, String providerClientId,
                                             String subjectId, String serviceCode) {
        var status = requestConsumerAccessGrant(baseUrl, session, providerClientId, subjectId, serviceCode)
                .getStatusCode();
        assertThat(status)
                .as("grant %s access to %s's %s service", subjectId, providerClientId, serviceCode)
                .isIn(HTTP_CREATED, HTTP_CONFLICT);
        return status == HTTP_CREATED;
    }

    /** Asks for the subject to be granted access to a provider client's service and returns the answer. */
    static Response requestConsumerAccessGrant(String baseUrl, AdminSession session, String providerClientId,
                                               String subjectId, String serviceCode) {
        var body = accessRightsBody(serviceCode);
        return sendJson(session, Method.POST,
                baseUrl + "/api/v1/clients/{providerClientId}/service-clients/{subjectId}/access-rights", body,
                providerClientId, subjectId);
    }

    private static String accessRightsBody(String serviceCode) {
        return """
                {
                  "items": [
                    { "service_code": "%s" }
                  ]
                }
                """.formatted(serviceCode);
    }

    /** Removes the subject's access right to one service of a provider client; the subject may be a global group. */
    static void revokeConsumerAccessRights(String baseUrl, AdminSession session, String providerClientId,
                                           String subjectId, String serviceCode) {
        var response = requestConsumerAccessRevoke(baseUrl, session, providerClientId, subjectId, serviceCode);
        assertThat(response.getStatusCode())
                .as("revoke %s access to %s's %s service: %s", subjectId, providerClientId, serviceCode,
                        response.getBody().asString())
                .isEqualTo(HTTP_NO_CONTENT);
    }

    /**
     * Removes the access right like {@link #revokeConsumerAccessRights}, but also accepts 409, the reply of the
     * Security Server for a right that is already absent.
     */
    static void revokeConsumerAccessRightsIfPresent(String baseUrl, AdminSession session, String providerClientId,
                                                    String subjectId, String serviceCode) {
        var response = requestConsumerAccessRevoke(baseUrl, session, providerClientId, subjectId, serviceCode);
        assertThat(response.getStatusCode())
                .as("revoke %s access to %s's %s service (204, or 409 when absent): %s", subjectId, providerClientId,
                        serviceCode, response.getBody().asString())
                .isIn(HTTP_NO_CONTENT, HTTP_CONFLICT);
    }

    private static Response requestConsumerAccessRevoke(String baseUrl, AdminSession session, String providerClientId,
                                                        String subjectId, String serviceCode) {
        return sendJson(session, Method.POST,
                baseUrl + "/api/v1/clients/{providerClientId}/service-clients/{subjectId}/access-rights/delete",
                accessRightsBody(serviceCode), providerClientId, subjectId);
    }

    /** Lists the ids of the service clients that hold an access right to the provider client's service, sorted. */
    static List<String> serviceClientsWithAccess(String ss0BaseUrl, AdminSession ss0, String providerClientId,
                                                 String serviceCode) {
        var clients = authed(ss0).get(ss0BaseUrl + "/api/v1/clients/{providerClientId}/service-clients", providerClientId);
        assertThat(clients.getStatusCode()).as("list service clients of %s", providerClientId).isEqualTo(HTTP_OK);
        return clients.jsonPath().getList("id", String.class).stream()
                .filter(consumerId -> holdsAccessRight(ss0BaseUrl, ss0, providerClientId, consumerId, serviceCode))
                .sorted()
                .toList();
    }

    private static boolean holdsAccessRight(String ss0BaseUrl, AdminSession ss0, String providerClientId,
                                            String consumerId, String serviceCode) {
        var rights = authed(ss0).get(
                ss0BaseUrl + "/api/v1/clients/{providerClientId}/service-clients/{consumerId}/access-rights",
                providerClientId, consumerId);
        assertThat(rights.getStatusCode())
                .as("list access rights of %s to %s", consumerId, providerClientId)
                .isEqualTo(HTTP_OK);
        return rights.jsonPath().getList("service_code", String.class).contains(serviceCode);
    }

    /**
     * Adds the client {@code clientId} ({@code INSTANCE:CLASS:CODE:SUBSYSTEM}, or {@code INSTANCE:CLASS:CODE} for
     * a member) as a local client, tolerating a warm rerun where it already exists: {@code ClientService}
     * rejects a duplicate with {@code ClientAlreadyExistsException}, a {@code ConflictException} mapped to 409.
     * The client id is deterministic, so it is returned on either status.
     */
    static String addLocalClient(String baseUrl, AdminSession session, String clientId) {
        var parts = clientId.split(":", -1);
        assertThat(parts).as("member or subsystem client id %s", clientId).hasSizeBetween(MEMBER_ID_PARTS, CLIENT_ID_PARTS);
        var subsystemField = parts.length == CLIENT_ID_PARTS
                ? "\"subsystem_code\": \"%s\",".formatted(parts[CLIENT_ID_PARTS - 1]) : "";
        var body = """
                {
                  "ignore_warnings": true,
                  "client": {
                    "member_class": "%s",
                    "member_code": "%s",
                    %s
                    "connection_type": "HTTP"
                  }
                }
                """.formatted(parts[1], parts[2], subsystemField);
        var response = sendJson(session, Method.POST, baseUrl + "/api/v1/clients", body);
        assertThat(response.getStatusCode())
                .as("add local client %s (201 first run, 409 if it already exists on a warm rerun)", clientId)
                .isIn(HTTP_CREATED, HTTP_CONFLICT);
        return clientId;
    }

    /** Sets the client's internal connection type ({@code HTTP}, {@code HTTPS} or {@code HTTPS_NO_AUTH}). */
    static void setConnectionType(String baseUrl, AdminSession session, String clientId, String connectionType) {
        sendJsonExpecting(session, Method.PATCH, baseUrl + CLIENT_PATH,
                "{\"connection_type\": \"%s\"}".formatted(connectionType), HTTP_OK,
                "set connection type of %s to %s".formatted(clientId, connectionType), clientId);
    }

    /** Reads the client's internal connection type ({@code HTTP}, {@code HTTPS} or {@code HTTPS_NO_AUTH}). */
    static String getConnectionType(String baseUrl, AdminSession session, String clientId) {
        var response = authed(session).get(baseUrl + CLIENT_PATH, clientId);
        assertThat(response.getStatusCode()).as("GET /clients/%s", clientId).isEqualTo(HTTP_OK);
        return response.jsonPath().getString("connection_type");
    }

    /**
     * Runs the diagnostics connection test from {@code clientId} to {@code targetClientId} on the Security
     * Server {@code securityServerId}, for the {@code SOAP} or {@code REST} protocol, and returns the reply.
     */
    static Response getOtherSecurityServerStatus(String baseUrl, AdminSession session, String protocolType,
                                                 String clientId, String targetClientId, String securityServerId) {
        return authed(session)
                .queryParam("protocol_type", protocolType)
                .queryParam("client_id", clientId)
                .queryParam("target_client_id", targetClientId)
                .queryParam("security_server_id", securityServerId)
                .get(baseUrl + "/api/v1/diagnostics/other-security-server-status");
    }

    /** Downloads the internal TLS certificate as a gzip-compressed tar archive. */
    static byte[] exportInternalTlsCertificate(String baseUrl, AdminSession session) {
        var response = authed(session).get(baseUrl + "/api/v1/system/certificate/export");
        assertThat(response.getStatusCode()).as("export internal TLS certificate").isEqualTo(HTTP_OK);
        return response.asByteArray();
    }

    /** Generates a PEM certificate request for the internal TLS key and returns its bytes. */
    static byte[] generateInternalTlsCsr(String baseUrl, AdminSession session, String distinguishedName) {
        var response = sendJson(session, Method.POST, baseUrl + "/api/v1/system/certificate/csr",
                "{\"name\": \"%s\"}".formatted(distinguishedName), HTTP_OK, "generate internal TLS CSR");
        return response.asByteArray();
    }

    /** Reads the common name of the issuer of the stored internal TLS certificate. */
    static String getInternalTlsCertificateIssuerCommonName(String baseUrl, AdminSession session) {
        var response = authed(session).get(baseUrl + "/api/v1/system/certificate");
        assertThat(response.getStatusCode()).as("GET /system/certificate").isEqualTo(HTTP_OK);
        return response.jsonPath().getString("issuer_common_name");
    }

    /** Imports a signed certificate (PEM or DER bytes) as the internal TLS certificate; the status is left to the caller. */
    static Response importInternalTlsCertificate(String baseUrl, AdminSession session, byte[] certificate) {
        return authed(session)
                .multiPart("certificate", "certificate.pem", certificate, "application/octet-stream")
                .post(baseUrl + "/api/v1/system/certificate/import");
    }

    /** Regenerates the internal TLS key and certificate; the status is left to the caller. */
    static Response regenerateInternalTlsCertificate(String baseUrl, AdminSession session) {
        return authed(session).post(baseUrl + "/api/v1/system/certificate");
    }

    /**
     * Submits the client registration request, tolerating a warm rerun where the client is already past
     * {@code SAVED} status: {@code ClientService.registerClient} rejects that with
     * {@code ActionNotPossibleException}, a {@code ConflictException} mapped to 409. Either status leaves
     * {@link #awaitClientRegistered} to confirm the actual outcome.
     */
    static void registerClient(String baseUrl, AdminSession session, String clientId) {
        var response = authed(session).put(baseUrl + "/api/v1/clients/{clientId}/register", clientId);
        assertThat(response.getStatusCode())
                .as("submit client registration for %s (204 first run, 409 if it is no longer SAVED on a warm rerun)", clientId)
                .isIn(HTTP_NO_CONTENT, HTTP_CONFLICT);
    }

    /**
     * Unregisters the client. {@code ClientService.unregisterClient} flips the client straight to
     * {@code DELINPROG} in the same call (no Central Server approval to wait for, unlike registration), so
     * {@link #deleteClient} can follow immediately.
     */
    static void unregisterClient(String baseUrl, AdminSession session, String clientId) {
        var response = authed(session).put(baseUrl + "/api/v1/clients/{clientId}/unregister", clientId);
        assertThat(response.getStatusCode())
                .as("unregister %s (204 first run, 409 if a prior run already unregistered it)", clientId)
                .isIn(HTTP_NO_CONTENT, HTTP_CONFLICT);
    }

    /** Deletes the unregistered client, tolerating a rerun where a prior attempt already removed it. */
    static void deleteClient(String baseUrl, AdminSession session, String clientId) {
        var response = authed(session).delete(baseUrl + CLIENT_PATH, clientId);
        assertThat(response.getStatusCode())
                .as("delete %s (204 first run, 404 if a prior run already deleted it)", clientId)
                .isIn(HTTP_NO_CONTENT, HTTP_NOT_FOUND);
    }

    /** Waits until the Security Server reports {@code clientId} as REGISTERED, see {@link #awaitClientsRegistered}. */
    static void awaitClientRegistered(String baseUrl, AdminSession session, String csBaseUrl, AdminSession cs,
                                      String clientId) {
        awaitClientsRegistered(baseUrl, session, csBaseUrl, cs, List.of(clientId), REGISTRATION_POLL_TIMEOUT);
    }

    /**
     * Waits until the Security Server reports every client in {@code clientIds} as REGISTERED, approving the
     * Central Server's pending registration requests within the same loop. Environments differ: k8s
     * auto-approves, so a request never surfaces as WAITING; LXD and compose require an explicit approval,
     * and the request may take a moment to appear as WAITING, then several globalconf-distribution cycles to
     * propagate back as REGISTERED. Approving on each tick, rather than once up front, covers all of them.
     */
    static void awaitClientsRegistered(String baseUrl, AdminSession session, String csBaseUrl, AdminSession cs,
                                       List<String> clientIds, Duration timeout) {
        Awaitility.await()
                .pollInterval(REGISTRATION_POLL_INTERVAL)
                .timeout(timeout)
                .untilAsserted(() -> {
                    CentralServerApi.approvePendingClientRegistrations(csBaseUrl, cs, clientIds);
                    for (var clientId : clientIds) {
                        var response = authed(session).get(baseUrl + CLIENT_PATH, clientId);
                        assertThat(response.getStatusCode()).as("GET /clients/%s", clientId).isEqualTo(HTTP_OK);
                        assertThat(response.jsonPath().getString("status"))
                                .as("status of client %s", clientId)
                                .isEqualTo(REGISTERED_STATUS);
                    }
                });
    }

    /**
     * Waits until the Security Server's provisioning status reports the MEMBER participant context
     * {@code memberCtxId} ({@code INSTANCE:CLASS:CODE}) with an ISSUED membership credential.
     */
    static void awaitMemberCredentialIssued(String baseUrl, AdminSession session, String memberCtxId) {
        awaitMemberContext(baseUrl, session, memberCtxId, "membership credential of %s is ISSUED".formatted(memberCtxId),
                hasCredentialStatus(ISSUED_CREDENTIAL_STATUS));
    }

    /** Matches a provisioning status entry whose {@code credential_status} is {@code status}. */
    static Predicate<Map<String, Object>> hasCredentialStatus(String status) {
        return context -> status.equals(context.get(CREDENTIAL_STATUS_KEY));
    }

    /** Matches a provisioning status entry whose participant context exists. */
    static Predicate<Map<String, Object>> isContextCreated() {
        return context -> Boolean.TRUE.equals(context.get(CONTEXT_CREATED_KEY));
    }

    /**
     * Waits until the provisioning status entry of the MEMBER participant context {@code memberCtxId}
     * satisfies {@code done}, and returns that entry. The entry is the context's fields as the admin API
     * reports them, for example {@code credential_status}, {@code publication_state} and
     * {@code publication_reason}.
     */
    static Map<String, Object> awaitMemberContext(String baseUrl, AdminSession session, String memberCtxId,
                                                  String alias, Predicate<Map<String, Object>> done) {
        return awaitMemberContext(baseUrl, session, memberCtxId, alias, CREDENTIAL_STATUS_POLL_TIMEOUT, done);
    }
    /**
     * As {@link #awaitMemberContext(String, AdminSession, String, String, Predicate)}, with the poll bound given.
     */
    static Map<String, Object> awaitMemberContext(String baseUrl, AdminSession session, String memberCtxId,
                                                  String alias, Duration timeout,
                                                  Predicate<Map<String, Object>> done) {
        return awaitParticipantContext(baseUrl, session,
                "participant_contexts.find { it." + KIND_KEY + " == '" + MEMBER_KIND + "' && it.participant_id == '" + memberCtxId + "' }",
                alias, timeout, done);
    }
    /**
     * Waits until the publication of the MEMBER participant context {@code memberCtxId} satisfies {@code done}, and
     * returns its provisioning status entry. Fails at once, naming the state and reason, when the member is REJECTED.
     */
    static Map<String, Object> awaitMemberPublication(String baseUrl, AdminSession session, String memberCtxId,
                                                      String alias, Predicate<Map<String, Object>> done) {
        var context = awaitMemberContext(baseUrl, session, memberCtxId, alias, PUBLICATION_POLL_TIMEOUT,
                candidate -> REJECTED_STATE.equals(candidate.get("publication_state")) || done.test(candidate));
        assertThat(context.get("publication_state"))
                .as("publication state of member %s, reason: %s", memberCtxId, context.get("publication_reason"))
                .isNotEqualTo(REJECTED_STATE);
        return context;
    }

    /**
     * Waits until the MEMBER participant context {@code memberCtxId} has an ISSUED membership credential and a
     * PUBLISHED member DID, and returns its provisioning status entry. Only a REJECTED publication is final: the
     * provisioning worker retries a credential {@code ERROR}.
     */
    static Map<String, Object> awaitMemberCredentialIssuedAndDidPublished(String baseUrl, AdminSession session,
                                                                         String memberCtxId) {
        return awaitMemberPublication(baseUrl, session, memberCtxId,
                "credential of %s is %s and its DID is %s".formatted(memberCtxId, ISSUED_CREDENTIAL_STATUS,
                        PUBLISHED_STATE),
                member -> ISSUED_CREDENTIAL_STATUS.equals(member.get(CREDENTIAL_STATUS_KEY))
                        && PUBLISHED_STATE.equals(member.get("publication_state")));
    }

    /**
     * Waits until the Security Server's provisioning status lists the MEMBER participant contexts and none is
     * {@code memberCtxId} ({@code INSTANCE:CLASS:CODE}). A reply without the list does not end the wait.
     */
    static void awaitMemberContextAbsent(String baseUrl, AdminSession session, String memberCtxId, Duration timeout) {
        Awaitility.await()
                .alias("member %s is gone from the provisioning status".formatted(memberCtxId))
                .pollInterval(PUBLICATION_POLL_INTERVAL)
                .timeout(timeout)
                .ignoreExceptions()
                .until(() -> {
                    var lookup = memberContext(baseUrl, session, memberCtxId);
                    return lookup.listed() && lookup.context() == null;
                });
    }

    /**
     * The provisioning status entry of a MEMBER context. {@code listed} tells whether the reply carried the list;
     * {@code outcome} describes the poll for a failure message.
     */
    private record MemberLookup(boolean listed, Map<String, Object> context, String outcome) {
    }

    private static MemberLookup memberContext(String baseUrl, AdminSession session, String memberCtxId) {
        var response = authed(session).get(baseUrl + "/api/v1/dataspace/provisioning-status");
        if (response.getStatusCode() != HTTP_OK) {
            return new MemberLookup(false, null, "HTTP status " + response.getStatusCode());
        }
        if (response.jsonPath().getList("participant_contexts") == null) {
            return new MemberLookup(false, null, "reply without participant_contexts list");
        }
        Map<String, Object> context = response.jsonPath().getMap(
                "participant_contexts.find { it.kind == 'MEMBER' && it.participant_id == '" + memberCtxId + "' }");
        return new MemberLookup(true, context, context == null ? "member not listed" : "entry " + context);
    }

    /**
     * Waits until the Security Server's provisioning status reports the server-level SYSTEM values (SYSTEM DID and
     * DSP base URL) as PUBLISHED. {@code serverName} only labels the timeout message, which carries the last
     * server entry observed.
     */
    static void awaitSystemValuesPublished(String baseUrl, AdminSession session, String serverName) {
        var lastSeen = new AtomicReference<Map<String, ?>>(null);
        try {
            Awaitility.await()
                    .pollInterval(PUBLICATION_POLL_INTERVAL)
                    .timeout(PUBLICATION_POLL_TIMEOUT)
                    .ignoreExceptions()
                    .until(() -> {
                        Map<String, ?> server = provisioningStatus(baseUrl, session).getMap("server");
                        lastSeen.set(server);
                        return server != null && PUBLISHED_STATE.equals(server.get("publication_state"));
                    });
        } catch (ConditionTimeoutException e) {
            throw new ConditionTimeoutException(
                    ("Timed out waiting for %s's SYSTEM values to reach publication_state=%s; last observed "
                            + "provisioning status server entry: %s").formatted(serverName, PUBLISHED_STATE, lastSeen.get()), e);
        }
    }

    /**
     * Waits until the provisioning status entry of the SYSTEM participant context satisfies {@code done}, and
     * returns that entry, with the same fields as {@link #awaitMemberContext}.
     */
    static Map<String, Object> awaitSystemContext(String baseUrl, AdminSession session, String alias,
                                                  Predicate<Map<String, Object>> done) {
        return awaitParticipantContext(baseUrl, session,
                "participant_contexts.find { it." + KIND_KEY + " == '" + SYSTEM_KIND + "' }", alias,
                CREDENTIAL_STATUS_POLL_TIMEOUT, done);
    }

    /**
     * Waits until every participant context of the provisioning status, the SYSTEM one and each member's, satisfies
     * {@code done}, and returns the entries.
     */
    static List<Map<String, Object>> awaitAllParticipantContexts(String baseUrl, AdminSession session, String alias,
                                                                 Predicate<Map<String, Object>> done) {
        return awaitProvisioningStatus(baseUrl, session, alias,
                CREDENTIAL_STATUS_POLL_TIMEOUT, status -> status.<Map<String, Object>>getList("participant_contexts"),
                contexts -> contexts != null && !contexts.isEmpty() && contexts.stream().allMatch(done));
    }

    private static Map<String, Object> awaitParticipantContext(String baseUrl, AdminSession session, String selector,
                                                               String alias, Duration timeout,
                                                               Predicate<Map<String, Object>> done) {
        return awaitProvisioningStatus(baseUrl, session, alias, timeout, status -> status.<String, Object>getMap(selector),
                context -> context != null && done.test(context));
    }

    private static <T> T awaitProvisioningStatus(String baseUrl, AdminSession session, String alias, Duration timeout,
                                                 Function<JsonPath, T> select, Predicate<T> done) {
        var observed = new AtomicReference<T>();
        var lastHttpStatus = new AtomicInteger();
        try {
            Awaitility.await()
                    .alias(alias)
                    .pollDelay(Duration.ZERO)
                    .pollInterval(CREDENTIAL_STATUS_POLL_INTERVAL)
                    .timeout(timeout)
                    .ignoreExceptions()
                    .until(() -> {
                        var response = authed(session).get(baseUrl + "/api/v1/dataspace/provisioning-status");
                        lastHttpStatus.set(response.getStatusCode());
                        if (response.getStatusCode() != HTTP_OK) {
                            return false;
                        }
                        var selected = select.apply(response.jsonPath());
                        observed.set(selected);
                        return done.test(selected);
                    });
        } catch (ConditionTimeoutException e) {
            throw new ConditionTimeoutException("%s; %s".formatted(e.getMessage(),
                    describeLastPoll(lastHttpStatus.get(), observed.get())), e);
        }
        return observed.get();
    }

    private static String describeLastPoll(int lastHttpStatus, Object observed) {
        if (lastHttpStatus != HTTP_OK) {
            return lastHttpStatus == 0
                    ? "the status endpoint never answered"
                    : "the status endpoint last answered HTTP %d, last observed: %s".formatted(lastHttpStatus, observed);
        }
        return observed == null ? "no participant context found (status endpoint answered HTTP 200)"
                : "last observed: " + observed;
    }

    /** Reads the Security Server's data space provisioning status, which must answer HTTP 200, and returns its body. */
    static JsonPath provisioningStatus(String baseUrl, AdminSession session) {
        var response = authed(session).get(baseUrl + "/api/v1/dataspace/provisioning-status");
        assertThat(response.getStatusCode()).as("GET /dataspace/provisioning-status of %s", baseUrl).isEqualTo(HTTP_OK);
        return response.jsonPath();
    }

    /** Whether the Security Server's provisioning status reports {@code server.dataspace_ready}. */
    static boolean dataspaceReady(String baseUrl, AdminSession session) {
        return provisioningStatus(baseUrl, session).getBoolean("server.dataspace_ready");
    }

    /** The DSP base URL the Security Server's provisioning status reports for the server itself. */
    static String dspBaseUrl(String baseUrl, AdminSession session) {
        var dspBaseUrl = provisioningStatus(baseUrl, session).getString("server.dsp_base_url");
        assertThat(dspBaseUrl).as("server.dsp_base_url of %s", baseUrl).isNotBlank();
        return dspBaseUrl;
    }

    /**
     * Whether the Security Server's global client search, which reads global configuration members, returns
     * {@code clientId} ({@code INSTANCE:CLASS:CODE:SUBSYSTEM}, or {@code INSTANCE:CLASS:CODE} for a member). The
     * search matches by substring, so the returned ids are compared exactly.
     */
    static boolean globalClientKnown(String baseUrl, AdminSession session, String clientId) {
        var parts = clientId.split(":", -1);
        assertThat(parts).as("member or subsystem client id %s", clientId).hasSizeBetween(MEMBER_ID_PARTS, CLIENT_ID_PARTS);
        var isSubsystem = parts.length == CLIENT_ID_PARTS;
        var search = authed(session)
                .queryParam("instance", parts[0])
                .queryParam("member_class", parts[1])
                .queryParam("member_code", parts[2])
                .queryParam("internal_search", false)
                .queryParam("show_members", !isSubsystem);
        if (isSubsystem) {
            search.queryParam("subsystem_code", parts[CLIENT_ID_PARTS - 1]);
        }
        var response = search.get(baseUrl + "/api/v1/clients");
        return response.getStatusCode() == HTTP_OK && response.jsonPath().getList("id", String.class).contains(clientId);
    }

    /** Reads the external RPC CA details. */
    static Response getExternalRpcCa(String baseUrl, AdminSession session) {
        return authed(session).get(baseUrl + "/api/v1/system/external-rpc-ca");
    }

    /** Downloads the external RPC CA as a PEM file. */
    static Response downloadExternalRpcCa(String baseUrl, AdminSession session) {
        return authed(session).get(baseUrl + "/api/v1/system/external-rpc-ca/download");
    }

    /** Reads the op-monitor CA details; the API answers 204 when none is stored. */
    static Response getOpMonitorCa(String baseUrl, AdminSession session) {
        return authed(session).get(baseUrl + "/api/v1/system/op-monitor-ca");
    }

    /** Uploads {@code certificateFile} (PEM or DER bytes) as the op-monitor CA. */
    static Response uploadOpMonitorCa(String baseUrl, AdminSession session, byte[] certificateFile) {
        return authed(session)
                .multiPart("certificate", "op-monitor-ca.pem", certificateFile, "application/octet-stream")
                .post(baseUrl + "/api/v1/system/op-monitor-ca");
    }

    /** Deletes the op-monitor CA; the API answers 204 also when none is stored. */
    static Response deleteOpMonitorCa(String baseUrl, AdminSession session) {
        return authed(session).delete(baseUrl + "/api/v1/system/op-monitor-ca");
    }

    /**
     * Reads the op-monitor CA baseline: empty when none is stored (204), otherwise the stored certificate's
     * lower-case SHA-256 hash (200).
     */
    static Optional<String> opMonitorCaHash(String baseUrl, AdminSession session) {
        var response = getOpMonitorCa(baseUrl, session);
        if (response.getStatusCode() == HTTP_NO_CONTENT) {
            return Optional.empty();
        }
        assertThat(response.getStatusCode()).as("op-monitor CA details: %s", response.getBody().asString())
                .isEqualTo(HTTP_OK);
        return Optional.of(response.jsonPath().getString("hash").toLowerCase(Locale.ROOT));
    }

    /**
     * Lists the configurable-property entries by name; the value is the stored row value, or null when the
     * property has no row.
     */
    static Map<String, String> listConfigurableProperties(String baseUrl, AdminSession session) {
        var response = authed(session).get(baseUrl + "/api/v1/system/property");
        assertThat(response.getStatusCode()).as("list properties: %s", response.getBody().asString())
                .isEqualTo(HTTP_OK);
        var result = new LinkedHashMap<String, String>();
        response.jsonPath().getList("$", Map.class)
                .forEach(entry -> result.put((String) entry.get("property_name"), (String) entry.get("current_value")));
        return result;
    }

    /** Updates the value of a configurable property and answers 204; the dev environment seeds the rows the tests update. */
    static Response patchConfigurableProperty(String baseUrl, AdminSession session, String name, String value) {
        return sendJson(session, Method.PATCH, baseUrl + "/api/v1/system/property",
                "{\"property_name\":\"%s\",\"property_value\":\"%s\"}".formatted(name, value));
    }

    /**
     * Sums the success and failure counts the Diagnostics operational-monitoring view reports for the
     * Security Server's own records between {@code from} and {@code to}, in one interval.
     */
    static long operationalMonitoringTrafficTotal(String baseUrl, AdminSession session, Instant from,
                                                  Instant to) {
        var minutes = Math.max(1, Math.min(MAX_TRAFFIC_INTERVAL_MINUTES, Duration.between(from, to).toMinutes() + 1));
        var response = authed(session)
                .queryParam("records_from", from.toString())
                .queryParam("records_to", to.toString())
                .queryParam("interval", minutes)
                .get(baseUrl + "/api/v1/diagnostics/operational-monitoring");
        assertThat(response.getStatusCode()).as("operational monitoring traffic: %s", response.getBody().asString())
                .isEqualTo(HTTP_OK);
        return response.jsonPath().getList("$", Map.class).stream()
                .mapToLong(entry -> number(entry.get("success_count")) + number(entry.get("failure_count")))
                .sum();
    }

    private static long number(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    /** Reads the agreement-token signing key status of the proxy behind this admin API. */
    static Response getAgreementTokenKeyStatus(String baseUrl, AdminSession session) {
        return authed(session).get(baseUrl + "/api/v1/dataspace/agreement-token-key");
    }

    /** Rotates the agreement-token signing key; the 200 body carries the new key id. */
    static Response rotateAgreementTokenKey(String baseUrl, AdminSession session) {
        return authed(session).post(baseUrl + "/api/v1/dataspace/agreement-token-key/rotate");
    }

    /** One logged-in admin session: the cookies to replay and the XSRF token to echo back. */
    record AdminSession(Map<String, String> cookies, String xsrfToken) {
    }
}
