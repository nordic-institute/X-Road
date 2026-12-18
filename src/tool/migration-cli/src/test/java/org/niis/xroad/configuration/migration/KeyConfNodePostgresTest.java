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
package org.niis.xroad.configuration.migration;

import liquibase.Scope;
import liquibase.command.CommandScope;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.properties.config.impl.XRoadConfigBuilder;
import org.niis.xroad.signer.common.config.SignerConfigKeys;
import org.niis.xroad.signer.core.config.SoftwarePinHasherProperties;
import org.niis.xroad.signer.core.tokenmanager.token.SoftwarePinHasher;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs {@code keyconf} through the CLI against a real PostgreSQL database that holds the schema of the real
 * {@code serverconf-changelog.xml}. The signer repository uses {@code RETURNING}, so an in-memory database
 * cannot stand in.
 */
@ExtendWith(SystemStubsExtension.class)
class KeyConfNodePostgresTest {

    private static final String TEMPLATE_DATABASE = "keyconf_template";
    private static final String SOFT_TOKEN_PIN = "Secret1234";
    private static final String SOFT_TOKEN_PIN_ENV = "XROAD_MIGRATION_SOFTTOKEN_PIN";
    private static final String SOFT_TOKEN_DIR = "softtoken";
    private static final String SOFT_TOKEN_FILE = ".softtoken.p12";
    private static final String SIGNER_FIXTURE = "signer/";
    private static final String DEFAULT_NODE = "node_0";
    private static final int PIN_HASH_LENGTH = 48;
    private static final List<String> SIGNER_TABLES = List.of(
            "signer_tokens", "signer_keys", "signer_certificates", "signer_certificate_requests");

    private static final SoftwarePinHasher PIN_HASHER = new SoftwarePinHasher(new SoftwarePinHasherProperties(
            XRoadConfigBuilder.create().register(SignerConfigKeys.instance()).build()));

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    private static final AtomicInteger DATABASE_COUNTER = new AtomicInteger();

    @SystemStub
    private final EnvironmentVariables envVars = new EnvironmentVariables();

    @TempDir
    Path tempDir;

    private String database;
    private String keyconfDir;
    private String dbProperties;

    @BeforeAll
    static void startDatabase() throws Exception {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable(),
                "Docker is not available, skipping the Postgres-backed test");
        POSTGRES.start();
        execute(POSTGRES.getDatabaseName(), "CREATE DATABASE " + TEMPLATE_DATABASE);
        migrateSchema(TEMPLATE_DATABASE);
    }

    @AfterAll
    static void stopDatabase() {
        if (POSTGRES.isRunning()) {
            POSTGRES.stop();
        }
    }

    @BeforeEach
    void createFreshDatabase() throws Exception {
        envVars.set(SOFT_TOKEN_PIN_ENV, SOFT_TOKEN_PIN);
        database = "keyconf_" + DATABASE_COUNTER.incrementAndGet();
        execute(POSTGRES.getDatabaseName(), "CREATE DATABASE " + database + " TEMPLATE " + TEMPLATE_DATABASE);

        keyconfDir = Paths.get(getClass().getClassLoader().getResource(SIGNER_FIXTURE).toURI()).toString();
        dbProperties = writeDbProperties("xroad.db.serverconf");
    }

    private String writeDbProperties(String keyPrefix) throws Exception {
        Path propertiesFile = tempDir.resolve("db.properties");
        Files.writeString(propertiesFile, """
                %1$s.hibernate.connection.url=%2$s
                %1$s.hibernate.connection.username=%3$s
                %1$s.hibernate.connection.password=%4$s
                """.formatted(keyPrefix, url(database), POSTGRES.getUsername(), POSTGRES.getPassword()));
        return propertiesFile.toString();
    }

    @Test
    void shouldWriteAllRowsUnderTheNodeGiven() {
        runKeyconf("--node", "node_b");

        assertThat(rowCountsByNode("node_b")).containsExactly(2, 3, 3, 1);
        assertThat(rowCountsByNode(DEFAULT_NODE)).containsExactly(0, 0, 0, 0);
    }

    @Test
    void shouldStorePinHashThatTheSignerVerifiesOnNewSoftTokenRow() {
        runKeyconf("--node", "node_b");

        assertThat(PIN_HASHER.verifyPin(SOFT_TOKEN_PIN.toCharArray(), tokenPin("node_b", "0"))).isTrue();
    }

    @Test
    void shouldWriteUnderNode0WhenNoNodeIsGiven() {
        runKeyconf();

        assertThat(rowCountsByNode(DEFAULT_NODE)).containsExactly(2, 3, 3, 1);
    }

    @Test
    void shouldChangeNothingWhenRunAgainForTheSameNode() {
        runKeyconf("--node", "node_b");
        List<String> afterFirstRun = snapshot();

        runKeyconf("--node", "node_b");

        assertThat(afterFirstRun).hasSize(9);
        assertThat(snapshot()).isEqualTo(afterFirstRun);
    }

    @Test
    void shouldKeepEachNodesRowsApartWhenTheTokenIdentifiersAreTheSame() {
        runKeyconf("--node", "node_a");
        List<String> nodeARows = snapshotOf("node_a");

        runKeyconf("--node", "node_b");

        assertThat(rowCountsByNode("node_a")).containsExactly(2, 3, 3, 1);
        assertThat(rowCountsByNode("node_b")).containsExactly(2, 3, 3, 1);
        assertThat(snapshotOf("node_a")).isEqualTo(nodeARows);
    }

    @Test
    void shouldSetPinHashAndAttachKeysWhenSignerCreatedTheSoftTokenRow() throws Exception {
        insertSignerCreatedSoftToken("node_b");
        long tokenId = tokenId("node_b", "0");

        runKeyconf("--node", "node_b");

        assertThat(tokenHasPin("node_b", "0")).isTrue();
        assertThat(pinLength("node_b", "0")).isEqualTo(PIN_HASH_LENGTH);
        assertThat(PIN_HASHER.verifyPin(SOFT_TOKEN_PIN.toCharArray(), tokenPin("node_b", "0"))).isTrue();
        assertThat(rowCountsByNode("node_b")).containsExactly(2, 3, 3, 1);
        assertThat(queryInt("SELECT count(*) FROM signer_keys WHERE token_id = " + tokenId)).isEqualTo(2);
        assertThat(queryStrings("SELECT friendly_name FROM signer_tokens WHERE id = " + tokenId))
                .containsExactly("signer-default-name");
        assertThat(tokenHasPin("node_b", "2")).isFalse();
    }

    @Test
    void shouldChangeNothingWhenRunAgainAfterRepairingTheSignerCreatedToken() throws Exception {
        insertSignerCreatedSoftToken("node_b");
        runKeyconf("--node", "node_b");
        assertThat(tokenHasPin("node_b", "0")).isTrue();
        List<String> afterRepair = snapshot();

        runKeyconf("--node", "node_b");

        assertThat(afterRepair).hasSize(9);
        assertThat(snapshot()).isEqualTo(afterRepair);
    }

    @Test
    void shouldRepairOnlyTheGivenNodesTokenRow() throws Exception {
        insertSignerCreatedSoftToken("node_a");
        insertSignerCreatedSoftToken("node_b");
        List<String> nodeARows = snapshotOf("node_a");

        runKeyconf("--node", "node_b");

        assertThat(tokenHasPin("node_b", "0")).isTrue();
        assertThat(tokenHasPin("node_a", "0")).isFalse();
        assertThat(snapshotOf("node_a")).isEqualTo(nodeARows);
    }

    @Test
    void shouldLeaveAnExistingPinHashUntouchedWhenTheRowAlreadyHasOne() throws Exception {
        execute(database, "INSERT INTO signer_tokens(ha_node_name, external_id, type, pin) "
                + "VALUES ('node_b', '0', 'softToken', decode('abcdef', 'hex'))");

        runKeyconf("--node", "node_b");

        assertThat(queryStrings("SELECT encode(pin, 'hex') FROM signer_tokens "
                + "WHERE ha_node_name = 'node_b' AND external_id = '0'")).containsExactly("abcdef");
    }

    @Test
    void shouldRepairARowWithAnEmptyPinLikeOneWithNoPin() throws Exception {
        execute(database, "INSERT INTO signer_tokens(ha_node_name, external_id, type, pin) "
                + "VALUES ('node_b', '0', 'softToken', ''::bytea)");

        runKeyconf("--node", "node_b");

        assertThat(pinLength("node_b", "0")).isEqualTo(PIN_HASH_LENGTH);
    }

    @Test
    void shouldLeaveThePinEmptyAndAttachKeysWhenThereIsNoSevenPointEightKeystoreAndNoPin() throws Exception {
        insertSignerCreatedSoftToken("node_b");
        keyconfDir = copyKeyconfWithoutSoftTokenKeystore();
        envVars.remove(SOFT_TOKEN_PIN_ENV);

        runKeyconf("--node", "node_b");

        assertThat(tokenHasPin("node_b", "0")).isFalse();
        assertThat(rowCountsByNode("node_b")).containsExactly(2, 3, 3, 1);
        assertThat(queryInt("SELECT count(*) FROM signer_keys WHERE token_id = " + tokenId("node_b", "0")))
                .isEqualTo(2);
    }

    @Test
    void shouldWriteNothingWhenTheNodeNameIsInvalid() {
        assertThatThrownBy(() -> runKeyconf("--node", "_bad"))
                .isInstanceOf(MigrationException.class)
                .cause()
                .isInstanceOf(XrdRuntimeException.class);

        assertThat(totalRowCount()).isZero();
    }

    @Test
    void shouldStoreNullUsageWhenTheKeyHasNoUsageAndNoCertificate() throws Exception {
        keyconfDir = keyconfFromFixture("signer-key-without-usage");

        runKeyconf();

        assertThat(rowCountsByNode(DEFAULT_NODE)).containsExactly(1, 1, 0, 0);
        assertThat(queryInt("SELECT count(*) FROM signer_keys WHERE ha_node_name = 'node_0' AND usage IS NULL"))
                .isEqualTo(1);
    }

    @Test
    void shouldStoreTheSigningKeyAndTheMemberlessCertificateOfAConfigurationProxy() throws Exception {
        keyconfDir = keyconfFromFixture("signer-configuration-proxy");
        dbProperties = writeDbProperties("xroad.db.confproxy");

        runKeyconf("--installation=cp");

        assertThat(rowCountsByNode(DEFAULT_NODE)).containsExactly(1, 1, 1, 0);
        assertThat(queryStrings("SELECT usage || '/' || type FROM signer_keys WHERE ha_node_name = 'node_0'"))
                .containsExactly("SIGNING/SOFTWARE");
        assertThat(queryStrings("SELECT c.status || '/' || c.active || '/' || coalesce(c.member_id::text, 'null')"
                + " FROM signer_certificates c JOIN signer_keys k ON k.id = c.key_id"
                + " WHERE k.ha_node_name = 'node_0'"))
                .containsExactly("registered/true/null");
    }

    private String keyconfFromFixture(String fixtureDirectory) throws Exception {
        Path fixture = Paths.get(getClass().getClassLoader().getResource(fixtureDirectory + "/").toURI());
        Path signer = Paths.get(getClass().getClassLoader().getResource(SIGNER_FIXTURE).toURI());
        Path target = tempDir.resolve(fixtureDirectory);
        Path softtoken = Files.createDirectories(target.resolve(SOFT_TOKEN_DIR));
        Files.copy(fixture.resolve("keyconf.xml"), target.resolve("keyconf.xml"));
        Files.copy(signer.resolve(SOFT_TOKEN_DIR).resolve(SOFT_TOKEN_FILE), softtoken.resolve(SOFT_TOKEN_FILE));
        String keyFile = "E67CCA8E9B3DA52DB740CDCDC0926F356F431063.p12";
        Files.copy(signer.resolve(SOFT_TOKEN_DIR).resolve(keyFile), softtoken.resolve(keyFile));
        return target.toString();
    }

    private void insertSignerCreatedSoftToken(String node) throws SQLException {
        execute(database, "INSERT INTO signer_tokens(ha_node_name, external_id, type, friendly_name) "
                + "VALUES ('" + node + "', '0', 'softToken', 'signer-default-name')");
    }

    private long tokenId(String node, String externalId) {
        return queryInt("SELECT id FROM signer_tokens WHERE ha_node_name = '" + node
                + "' AND external_id = '" + externalId + "'");
    }

    private boolean tokenHasPin(String node, String externalId) {
        return queryInt("SELECT count(*) FROM signer_tokens WHERE ha_node_name = '" + node
                + "' AND external_id = '" + externalId + "' AND pin IS NOT NULL") == 1;
    }

    private int pinLength(String node, String externalId) {
        return queryInt("SELECT length(pin) FROM signer_tokens WHERE ha_node_name = '" + node
                + "' AND external_id = '" + externalId + "'");
    }

    private byte[] tokenPin(String node, String externalId) {
        return HexFormat.of().parseHex(queryStrings("SELECT encode(pin, 'hex') FROM signer_tokens "
                + "WHERE ha_node_name = '" + node + "' AND external_id = '" + externalId + "'").get(0));
    }

    private String copyKeyconfWithoutSoftTokenKeystore() throws Exception {
        Path source = Paths.get(getClass().getClassLoader().getResource(SIGNER_FIXTURE).toURI());
        Path target = tempDir.resolve("keyconf-without-keystore");
        try (var paths = Files.walk(source)) {
            for (Path path : paths.toList()) {
                Path copy = target.resolve(source.relativize(path).toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(copy);
                } else {
                    Files.copy(path, copy);
                }
            }
        }
        Files.delete(target.resolve(SOFT_TOKEN_DIR).resolve(SOFT_TOKEN_FILE));
        return target.toString();
    }

    private void runKeyconf(String... options) {
        List<String> args = new ArrayList<>(List.of("keyconf"));
        args.addAll(List.of(options));
        args.addAll(List.of(keyconfDir, dbProperties));
        LegacyConfigMigrationCLI.main(args.toArray(new String[0]));
    }

    private List<Integer> rowCountsByNode(String node) {
        return SIGNER_TABLES.stream()
                .map(table -> queryInt("SELECT count(*) FROM " + table + " WHERE ha_node_name = '" + node + "'"))
                .toList();
    }

    private int totalRowCount() {
        return SIGNER_TABLES.stream().mapToInt(table -> queryInt("SELECT count(*) FROM " + table)).sum();
    }

    private List<String> snapshot() {
        List<String> rows = new ArrayList<>();
        SIGNER_TABLES.forEach(table -> rows.addAll(
                queryStrings("SELECT to_jsonb(t)::text FROM " + table + " t ORDER BY id")));
        return rows;
    }

    private List<String> snapshotOf(String node) {
        List<String> rows = new ArrayList<>();
        SIGNER_TABLES.forEach(table -> rows.addAll(queryStrings(
                "SELECT to_jsonb(t)::text FROM " + table + " t WHERE ha_node_name = '" + node + "' ORDER BY id")));
        return rows;
    }

    private int queryInt(String sql) {
        return Integer.parseInt(queryStrings(sql).get(0));
    }

    private List<String> queryStrings(String sql) {
        try (var connection = DriverManager.getConnection(
                url(database), POSTGRES.getUsername(), POSTGRES.getPassword());
                var statement = connection.createStatement();
                var resultSet = statement.executeQuery(sql)) {
            List<String> values = new ArrayList<>();
            while (resultSet.next()) {
                values.add(resultSet.getString(1));
            }
            return values;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void execute(String targetDatabase, String sql) throws SQLException {
        try (var connection = DriverManager.getConnection(
                url(targetDatabase), POSTGRES.getUsername(), POSTGRES.getPassword());
                var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static String url(String targetDatabase) {
        return "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)
                + "/" + targetDatabase;
    }

    private static void migrateSchema(String targetDatabase) throws Exception {
        Scope.child(Scope.Attr.resourceAccessor, new ClassLoaderResourceAccessor(), () -> {
            var update = new CommandScope("update");
            update.addArgumentValue("changelogFile", "liquibase/serverconf-changelog.xml");
            update.addArgumentValue("url", url(targetDatabase));
            update.addArgumentValue("username", POSTGRES.getUsername());
            update.addArgumentValue("password", POSTGRES.getPassword());
            update.addArgumentValue("contexts", "!admin");
            update.execute();
        });
    }
}
