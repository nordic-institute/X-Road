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

package org.niis.xroad.migration.utils;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DbPropertiesReaderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldFailWhenRequiredPropertyMissing() throws IOException {
        Path propertiesPath = writeProperties("serverconf", """
            xroad.db.serverconf.hibernate.connection.url=jdbc:postgresql://127.0.0.1:5432/serverconf
            xroad.db.serverconf.hibernate.connection.username=serverconf
            """);

        assertThrows(IllegalStateException.class,
                () -> DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.SECURITY_SERVER));
    }

    @ParameterizedTest
    @EnumSource(InstallationType.class)
    void shouldNameMissingFileExactlyOnce(InstallationType installationType) {
        Path missing = tempDir.resolve("absent.properties");

        var exception = assertThrows(IllegalStateException.class,
                () -> DbPropertiesReader.readForInstallation(missing, installationType));

        assertEquals(1, StringUtils.countMatches(exception.getMessage(), missing.toString()));
    }

    @Test
    void shouldReadCentralServerKeysKeepingSchemaListUnchanged() throws IOException {
        Path propertiesPath = writeProperties("cs", centralServerProperties("""
            spring.datasource.hikari.data-source-properties.currentSchema=centerui,public
            """));

        DbCredentials credentials =
                DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.CENTRAL_SERVER);

        assertEquals("jdbc:postgresql://127.0.0.1:5432/centerui_production", credentials.jdbcUrl());
        assertEquals("centerui", credentials.username());
        assertArrayEquals("cs-secret".toCharArray(), credentials.password());
        assertEquals("centerui,public", credentials.schema());
    }

    @Test
    void shouldReadSecurityServerKeysIncludingSchema() throws IOException {
        Path propertiesPath = writeProperties("ss", securityServerProperties("""
            xroad.db.serverconf.hibernate.hikari.dataSource.currentSchema=serverconf
            """));

        DbCredentials credentials =
                DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.SECURITY_SERVER);

        assertEquals("jdbc:postgresql://127.0.0.1:5432/serverconf", credentials.jdbcUrl());
        assertEquals("serverconf", credentials.username());
        assertArrayEquals("ss-secret".toCharArray(), credentials.password());
        assertEquals("serverconf", credentials.schema());
    }

    @Test
    void shouldReturnNoSchemaWhenCentralServerSchemaKeyIsAbsent() throws IOException {
        Path propertiesPath = writeProperties("cs", centralServerProperties(""));

        DbCredentials credentials =
                DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.CENTRAL_SERVER);

        assertNull(credentials.schema());
    }

    @Test
    void shouldReturnNoSchemaWhenSecurityServerSchemaKeyIsAbsent() throws IOException {
        Path propertiesPath = writeProperties("ss", securityServerProperties(""));

        DbCredentials credentials =
                DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.SECURITY_SERVER);

        assertNull(credentials.schema());
    }

    @ParameterizedTest
    @CsvSource({
        "CENTRAL_SERVER, spring.datasource.url",
        "CENTRAL_SERVER, spring.datasource.username",
        "CENTRAL_SERVER, spring.datasource.password",
        "SECURITY_SERVER, xroad.db.serverconf.hibernate.connection.url",
        "SECURITY_SERVER, xroad.db.serverconf.hibernate.connection.username",
        "SECURITY_SERVER, xroad.db.serverconf.hibernate.connection.password",
        "CONFIGURATION_PROXY, xroad.db.confproxy.hibernate.connection.url",
        "CONFIGURATION_PROXY, xroad.db.confproxy.hibernate.connection.username",
        "CONFIGURATION_PROXY, xroad.db.confproxy.hibernate.connection.password"})
    void shouldNameFileAndKeyWhenKeyIsMissing(InstallationType installationType, String missingKey) throws IOException {
        String contents = switch (installationType) {
            case CENTRAL_SERVER -> centralServerProperties("");
            case SECURITY_SERVER -> securityServerProperties("");
            case CONFIGURATION_PROXY -> configurationProxyProperties("");
        };
        Path propertiesPath = writeProperties("db", contents
                .lines()
                .filter(line -> !line.startsWith(missingKey + "="))
                .collect(Collectors.joining("\n")));

        var exception = assertThrows(IllegalStateException.class,
                () -> DbPropertiesReader.readForInstallation(propertiesPath, installationType));

        assertTrue(exception.getMessage().contains(propertiesPath.toString()));
        assertTrue(exception.getMessage().contains("'" + missingKey + "'"));
    }

    @Test
    void shouldReadConfigurationProxyKeysIncludingSchema() throws IOException {
        Path propertiesPath = writeProperties("cp", configurationProxyProperties("""
            xroad.db.confproxy.hibernate.hikari.dataSource.currentSchema=confproxy
            """));

        DbCredentials credentials =
                DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.CONFIGURATION_PROXY);

        assertEquals("jdbc:postgresql://127.0.0.1:5432/confproxy", credentials.jdbcUrl());
        assertEquals("confproxy", credentials.username());
        assertArrayEquals("cp-secret".toCharArray(), credentials.password());
        assertEquals("confproxy", credentials.schema());
    }

    @Test
    void shouldReturnNoSchemaWhenConfigurationProxySchemaKeyIsAbsent() throws IOException {
        Path propertiesPath = writeProperties("cp", configurationProxyProperties(""));

        DbCredentials credentials =
                DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.CONFIGURATION_PROXY);

        assertNull(credentials.schema());
    }

    @Test
    void shouldFailOnSecurityServerFileInConfigurationProxyMode() throws IOException {
        Path propertiesPath = writeProperties("ss", securityServerProperties(""));

        var exception = assertThrows(IllegalStateException.class,
                () -> DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.CONFIGURATION_PROXY));

        assertTrue(exception.getMessage().contains(propertiesPath.toString()));
        assertTrue(exception.getMessage().contains("'xroad.db.confproxy.hibernate.connection.url'"));
    }

    @Test
    void shouldFailOnSecurityServerFileInCentralServerMode() throws IOException {
        Path propertiesPath = writeProperties("ss", securityServerProperties(""));

        var exception = assertThrows(IllegalStateException.class,
                () -> DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.CENTRAL_SERVER));

        assertTrue(exception.getMessage().contains(propertiesPath.toString()));
        assertTrue(exception.getMessage().contains("'spring.datasource.url'"));
    }

    @Test
    void shouldFailOnCentralServerFileInSecurityServerMode() throws IOException {
        Path propertiesPath = writeProperties("cs", centralServerProperties(""));

        var exception = assertThrows(IllegalStateException.class,
                () -> DbPropertiesReader.readForInstallation(propertiesPath, InstallationType.SECURITY_SERVER));

        assertTrue(exception.getMessage().contains(propertiesPath.toString()));
        assertTrue(exception.getMessage().contains("'xroad.db.serverconf.hibernate.connection.url'"));
    }

    private static String centralServerProperties(String extra) {
        return """
            spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/centerui_production
            spring.datasource.username=centerui
            spring.datasource.password=cs-secret
            """ + extra;
    }

    private static String configurationProxyProperties(String extra) {
        return """
            xroad.db.confproxy.hibernate.connection.url=jdbc:postgresql://127.0.0.1:5432/confproxy
            xroad.db.confproxy.hibernate.connection.username=confproxy
            xroad.db.confproxy.hibernate.connection.password=cp-secret
            """ + extra;
    }

    private static String securityServerProperties(String extra) {
        return """
            xroad.db.serverconf.hibernate.connection.url=jdbc:postgresql://127.0.0.1:5432/serverconf
            xroad.db.serverconf.hibernate.connection.username=serverconf
            xroad.db.serverconf.hibernate.connection.password=ss-secret
            """ + extra;
    }

    private Path writeProperties(String filePrefix, String contents) throws IOException {
        Path propertiesFile = Files.createTempFile(tempDir, filePrefix, ".properties");
        Files.writeString(propertiesFile, contents);
        return propertiesFile;
    }
}


