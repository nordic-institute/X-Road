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

import lombok.SneakyThrows;
import org.niis.xroad.ss.test.api.Port;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Optional;

/**
 * Reads back a holder's credential request outcome from the Identity Hub database, the sanctioned JDBC
 * read for this stack (the Issuer Service's own database is off-limits). Same connection pattern as
 * {@link IssuerBindingSupport}.
 */
@SuppressWarnings("checkstyle:magicnumber")
final class IdentityHubDatabase {

    private static final String DB_USER = "postgres";
    private static final String DB_PASSWORD = "ds_identity_hub_admin_secret";
    private static final String DB_NAME = "ds-identity-hub";
    private static final String ERROR_DETAIL_QUERY =
            "SELECT error_detail FROM ds_identity_hub.edc_holder_credentialrequest WHERE id = ?";

    private IdentityHubDatabase() {
    }

    /**
     * Returns the error detail Identity Hub recorded on the given holder request, or empty when the
     * request is unknown or carries none.
     */
    @SneakyThrows
    static Optional<String> requestErrorDetail(SsApiTestContainerSetup stack, String holderPid) {
        try (Connection connection = openConnection(stack);
                PreparedStatement statement = connection.prepareStatement(ERROR_DETAIL_QUERY)) {
            statement.setString(1, holderPid);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.ofNullable(resultSet.getString("error_detail")) : Optional.empty();
            }
        }
    }

    @SneakyThrows
    private static Connection openConnection(SsApiTestContainerSetup stack) {
        var mapping = stack.getContainerMapping(SsApiTestContainerSetup.DB_DS_IDENTITY_HUB, Port.DB);
        var url = "jdbc:postgresql://%s:%d/%s".formatted(mapping.host(), mapping.port(), DB_NAME);
        return DriverManager.getConnection(url, DB_USER, DB_PASSWORD);
    }
}
