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

import io.restassured.http.Method;
import lombok.experimental.UtilityClass;
import org.niis.xroad.e2e.AdminApi.AdminSession;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static java.net.HttpURLConnection.HTTP_CONFLICT;
import static java.net.HttpURLConnection.HTTP_CREATED;
import static java.net.HttpURLConnection.HTTP_NO_CONTENT;
import static java.net.HttpURLConnection.HTTP_OK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.e2e.AdminApi.authed;
import static org.niis.xroad.e2e.AdminApi.sendJson;

/**
 * Central Server admin REST API access: approval of pending client registration requests, global groups,
 * trusted issuers, and issuer keys.
 */
@UtilityClass
class CentralServerApi {

    static final String CS_ENV = "aux";

    private static final String CLIENT_REGISTRATION_REQUEST = "CLIENT_REGISTRATION_REQUEST";

    /** The mapped {@code https://host:port} of the Central Server admin UI. */
    static String baseUrl(E2eEnvironment env) {
        return AdminApi.adminBaseUrl(env, CS_ENV);
    }

    /** Whether the Central Server reports its Issuer Service identity as bound. */
    static boolean issuerServiceBound(String csBaseUrl, AdminSession cs) {
        var response = authed(cs).get(csBaseUrl + "/api/v1/issuer-service");
        assertThat(response.getStatusCode()).as("GET /issuer-service").isEqualTo(HTTP_OK);
        return response.jsonPath().getBoolean("bound");
    }

    /**
     * Approves the WAITING client registration requests of {@code clientIds}, matched by request type and
     * the client's encoded id, so a warm shared environment's unrelated pending requests are never touched.
     * No match means either the environment auto-approved the request or it has not surfaced yet; the
     * caller's registration-status poll handles both, so this returns quietly rather than asserting.
     */
    static void approvePendingClientRegistrations(String csBaseUrl, AdminSession cs, Collection<String> clientIds) {
        var response = authed(cs).get(csBaseUrl + "/api/v1/management-requests?sort=id&desc=true&status=WAITING");
        assertThat(response.getStatusCode()).as("list WAITING management requests").isEqualTo(HTTP_OK);

        List<Map<String, Object>> items = response.jsonPath().getList("items");
        if (items == null) {
            return;
        }
        for (var item : items) {
            var encodedId = encodedClientId(item);
            if (CLIENT_REGISTRATION_REQUEST.equals(item.get("type")) && encodedId != null && clientIds.contains(encodedId)) {
                approve(csBaseUrl, cs, item.get("id"));
            }
        }
    }

    private static String encodedClientId(Map<String, Object> request) {
        return request.get("client_id") instanceof Map<?, ?> clientId ? String.valueOf(clientId.get("encoded_id")) : null;
    }

    private static void approve(String csBaseUrl, AdminSession cs, Object requestId) {
        var approval = authed(cs).post(csBaseUrl + "/api/v1/management-requests/" + requestId + "/approval");
        assertThat(approval.getStatusCode())
                .as("approve client registration request %s (409 if a prior tick already approved it)", requestId)
                .isIn(HTTP_OK, HTTP_CONFLICT);
    }

    /** Creates the global group. */
    static void createGlobalGroup(String csBaseUrl, AdminSession cs, String code) {
        var body = """
                {
                  "code": "%s",
                  "description": "acl parity"
                }
                """.formatted(code);
        sendJson(cs, Method.POST, csBaseUrl + "/api/v1/global-groups", body, HTTP_CREATED,
                "create global group " + code);
    }

    /** Adds the member or subsystem to the global group. */
    static void addGlobalGroupMember(String csBaseUrl, AdminSession cs, String code, String memberId) {
        var body = """
                {
                  "items": [ "%s" ]
                }
                """.formatted(memberId);
        sendJson(cs, Method.POST, csBaseUrl + "/api/v1/global-groups/" + code + "/members/add", body, HTTP_CREATED,
                "add %s to global group %s".formatted(memberId, code));
    }

    /** Removes the member or subsystem from the global group. */
    static void removeGlobalGroupMember(String csBaseUrl, AdminSession cs, String code, String memberId) {
        var response = authed(cs).delete(csBaseUrl + "/api/v1/global-groups/" + code + "/members/" + memberId);
        assertThat(response.getStatusCode())
                .as("remove %s from global group %s: %s", memberId, code, response.getBody().asString())
                .isEqualTo(HTTP_NO_CONTENT);
    }

    /** Deletes the global group and returns the HTTP status of the call without asserting it. */
    static int requestGlobalGroupDeletion(String csBaseUrl, AdminSession cs, String code) {
        return authed(cs).delete(csBaseUrl + "/api/v1/global-groups/" + code).getStatusCode();
    }

    /** Lists the ids of the Central Server's trusted issuers. */
    static List<Integer> listTrustedIssuers(String csBaseUrl, AdminSession cs) {
        var response = authed(cs).get(csBaseUrl + "/api/v1/trusted-issuers");
        assertThat(response.getStatusCode()).as("list trusted issuers").isEqualTo(HTTP_OK);
        return response.jsonPath().getList("id", Integer.class);
    }

    /** Lists the ids of the key stores that can hold an issuer key. */
    static List<String> listKeyStoreIds(String csBaseUrl, AdminSession cs) {
        var response = authed(cs).get(csBaseUrl + "/api/v1/key-stores");
        assertThat(response.getStatusCode()).as("list key stores").isEqualTo(HTTP_OK);
        return response.jsonPath().getList("id", String.class);
    }

    /** Lists the keys of the issuer {@code participantId} with their states. */
    static List<IssuerKey> listIssuerKeys(String csBaseUrl, AdminSession cs, String participantId) {
        var response = authed(cs).get(csBaseUrl + "/api/v1/issuers/" + participantId + "/keys");
        assertThat(response.getStatusCode()).as("list keys of issuer %s: %s", participantId, response.getBody().asString())
                .isEqualTo(HTTP_OK);
        List<Map<String, Object>> keys = response.jsonPath().getList("");
        return keys.stream()
                .map(key -> new IssuerKey((String) key.get("key_id"), (String) key.get("state")))
                .toList();
    }

    /** Adds a key to the issuer {@code participantId} and returns it as the Central Server reports it. */
    static IssuerKey addIssuerKey(String csBaseUrl, AdminSession cs, String participantId, String keyStoreId) {
        var body = """
                {
                  "key_store_id": "%s"
                }
                """.formatted(keyStoreId);
        var response = sendJson(cs, Method.POST, csBaseUrl + "/api/v1/issuers/" + participantId + "/keys", body,
                HTTP_CREATED, "add a key to issuer " + participantId);
        return new IssuerKey(response.jsonPath().getString("key_id"), response.jsonPath().getString("state"));
    }

    /** An issuer key as the Central Server lists it. */
    record IssuerKey(String keyId, String state) {
    }

    /** Removes the trusted issuer, which is permanent: it cannot be set up again. */
    static void deleteTrustedIssuer(String csBaseUrl, AdminSession cs, int id) {
        var response = authed(cs).delete(csBaseUrl + "/api/v1/trusted-issuers/" + id);
        assertThat(response.getStatusCode()).as("delete trusted issuer %d", id).isEqualTo(HTTP_NO_CONTENT);
    }
}
