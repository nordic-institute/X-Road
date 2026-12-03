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
package org.niis.xroad.ss.test.api.platform;

import io.restassured.response.Response;
import lombok.SneakyThrows;
import org.niis.xroad.ss.test.api.Port;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

/**
 * Binds and unbinds the Issuer Service's identity in the api-test stack's centerui stub database, and reads
 * back its statuslist endpoint over HTTP. The stub only ever holds the one {@code issuer_dids} row this
 * helper writes, rebuilt from the same host and DID port the stub seeds into {@code system_parameters} and
 * {@code configuration_properties}.
 */
@SuppressWarnings("checkstyle:magicnumber")
final class IssuerBindingSupport {

    /**
     * The {@code @ResourceLock} name every test that binds or unbinds the Issuer Service's identity must
     * share, so no two such tests ever touch the single {@code issuer_dids} row at once.
     */
    static final String RESOURCE_LOCK = "ds-issuer-service-identity";

    private static final String DB_USER = "postgres";
    private static final String DB_PASSWORD = "centerui_stub_admin_secret";
    private static final String DB_NAME = "postgres";

    static final String HOST = "ds-issuer-service";
    private static final int DID_PORT = Port.DS_ISSUER_SERVICE_DID;
    static final String DID = "did:web:" + HOST + "%3A" + DID_PORT + ":issuer";
    private static final String ISSUANCE_URL = "https://" + HOST + ":6185";
    private static final String STATUSLIST_BASE_URL = "https://" + HOST + ":" + Port.STATUSLIST;
    private static final String STATUSLIST_PATH = "/statuslist/tracer";
    private static final String DID_DOCUMENT_PATH = "/issuer/did.json";

    private IssuerBindingSupport() {
    }

    /**
     * Inserts the {@code issuer_dids} row the bound-identity reader matches against the DID it rebuilds from
     * the stub's seeded host and DID port.
     */
    @SneakyThrows
    static void bindIssuer(SsApiTestContainerSetup stack) {
        try (Connection connection = openConnection(stack);
                PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO centerui.issuer_dids (did, host, did_port, issuance_url, statuslist_base_url, "
                                + "created_at, updated_at) VALUES (?, ?, ?, ?, ?, now(), now())")) {
            statement.setString(1, DID);
            statement.setString(2, HOST);
            statement.setInt(3, DID_PORT);
            statement.setString(4, ISSUANCE_URL);
            statement.setString(5, STATUSLIST_BASE_URL);
            statement.executeUpdate();
        }
    }

    /**
     * Removes the row {@link #bindIssuer} inserted, restoring the stub to its unbound starting state.
     */
    @SneakyThrows
    static void unbindIssuer(SsApiTestContainerSetup stack) {
        try (Connection connection = openConnection(stack);
                PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM centerui.issuer_dids WHERE did = ?")) {
            statement.setString(1, DID);
            statement.executeUpdate();
        }
    }

    /**
     * {@code GET}s the Issuer Service's statuslist endpoint on its public port with
     * {@code Accept: application/json}: 503 while unbound, 404 once bound with no list created yet.
     */
    static Response getStatusList(SsApiTestContainerSetup stack) {
        return RestAssuredFactory.given().accept("application/json").get(issuerUrl(stack, Port.STATUSLIST, STATUSLIST_PATH));
    }

    /**
     * {@code GET}s the DID document {@link #DID} resolves to, on the Issuer Service's DID port: 404 until
     * the issuer's participant context has been provisioned, whatever the binding state. The {@code Host}
     * header carries the in-network host and port, since the Issuer Service rebuilds the DID to look up
     * from the request URL and the stack's mapped host port would name a different DID.
     */
    static Response getDidDocument(SsApiTestContainerSetup stack) {
        return RestAssuredFactory.given()
                .header("Host", HOST + ":" + DID_PORT)
                .get(issuerUrl(stack, Port.DS_ISSUER_SERVICE_DID, DID_DOCUMENT_PATH));
    }

    private static String issuerUrl(SsApiTestContainerSetup stack, int port, String path) {
        var mapping = stack.getContainerMapping(SsApiTestContainerSetup.DS_ISSUER_SERVICE, port);
        return "https://%s:%d%s".formatted(mapping.host(), mapping.port(), path);
    }

    @SneakyThrows
    private static Connection openConnection(SsApiTestContainerSetup stack) {
        var mapping = stack.getContainerMapping(SsApiTestContainerSetup.DB_CENTERUI_STUB, Port.DB);
        var url = "jdbc:postgresql://%s:%d/%s".formatted(mapping.host(), mapping.port(), DB_NAME);
        return DriverManager.getConnection(url, DB_USER, DB_PASSWORD);
    }
}
