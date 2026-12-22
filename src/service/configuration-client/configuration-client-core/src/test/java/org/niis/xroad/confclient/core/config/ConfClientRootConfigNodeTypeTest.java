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
package org.niis.xroad.confclient.core.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.confclient.common.config.ConfigurationAnchorProvider;
import org.niis.xroad.confclient.common.repository.GlobalConfSourceLocationRepository.GlobalConfSourceLocation;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import javax.sql.DataSource;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.properties.NodeProperties.NODE_TYPE_ENV_VARIABLE;

@ExtendWith(SystemStubsExtension.class)
class ConfClientRootConfigNodeTypeTest {

    private static final String INSTANCE_IDENTIFIER = "DEV";
    private static final String PRIMARY = "primary";
    private static final String SECONDARY = "secondary";

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    @Test
    void secondarySavesNoSourceLocationsAndOpensNoConnection() throws SQLException {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY);
        var dataSource = refusingDataSource();
        var location = sourceLocation();
        var repository = new ConfClientRootConfig().globalConfSourceLocationRepository(() -> dataSource);

        assertDoesNotThrow(() -> repository.saveGlobalConfLocation(location));

        verifyNoInteractions(dataSource);
    }

    @Test
    void primarySavesSourceLocationsThroughTheDataSource() throws SQLException {
        variables.set(NODE_TYPE_ENV_VARIABLE, PRIMARY);
        var dataSource = refusingDataSource();
        var location = sourceLocation();
        var repository = new ConfClientRootConfig().globalConfSourceLocationRepository(() -> dataSource);

        assertThrows(XrdRuntimeException.class, () -> repository.saveGlobalConfLocation(location));

        verify(dataSource).getConnection();
    }

    @Test
    void standaloneSavesSourceLocationsThroughTheDataSource() throws SQLException {
        variables.remove(NODE_TYPE_ENV_VARIABLE);
        var dataSource = refusingDataSource();
        var location = sourceLocation();
        var repository = new ConfClientRootConfig().globalConfSourceLocationRepository(() -> dataSource);

        assertThrows(XrdRuntimeException.class, () -> repository.saveGlobalConfLocation(location));

        verify(dataSource).getConnection();
    }

    @Test
    void secondaryRefusesAnchorSaveAndOpensNoConnection() throws SQLException {
        variables.set(NODE_TYPE_ENV_VARIABLE, SECONDARY);
        var dataSource = refusingDataSource();
        var provider = anchorProvider(dataSource);
        var content = new byte[]{1};

        assertThrows(XrdRuntimeException.class, () -> provider.save(content));

        verifyNoInteractions(dataSource);
    }

    @Test
    void primarySavesAnchorThroughTheDataSource() throws SQLException {
        variables.set(NODE_TYPE_ENV_VARIABLE, PRIMARY);
        var dataSource = refusingDataSource();
        var provider = anchorProvider(dataSource);
        var content = new byte[]{1};

        assertThrows(XrdRuntimeException.class, () -> provider.save(content));

        verify(dataSource).getConnection();
    }

    private static ConfigurationAnchorProvider anchorProvider(DataSource dataSource) {
        var xRoadConfig = ConfClientRootConfig.configBuilder().build();
        return new ConfClientRootConfig().configurationAnchorProvider(
                new ConfigurationClientProperties(xRoadConfig), xRoadConfig, () -> dataSource);
    }

    private static DataSource refusingDataSource() throws SQLException {
        var dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));
        return dataSource;
    }

    private static GlobalConfSourceLocation sourceLocation() {
        var location = new GlobalConfSourceLocation();
        location.setInstanceIdentifier(INSTANCE_IDENTIFIER);
        return location;
    }
}
