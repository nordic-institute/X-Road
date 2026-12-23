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
package org.niis.xroad.liquibase;

import liquibase.Scope;
import liquibase.changelog.ChangeLogParameters;
import liquibase.changelog.ChangeSet;
import liquibase.command.CommandScope;
import liquibase.parser.ChangeLogParserFactory;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;
import picocli.CommandLine;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Runs the real Issuer Service changelog through {@link LiquibaseExecutor} on PostgreSQL. A database that applied
 * only the baseline, holding a credential definition with a format, must end with a profile column in place of
 * the format column, and must have the same final shape as a database built from an empty schema.
 */
class IssuerCredentialProfileMigrationPostgresTest {

    private static final String CHANGELOG = "ds-issuer-service";
    private static final String PROFILE_CHANGESET = "001-credential-definition-profile";
    private static final String MEMBERSHIP_PROFILE = "vc11-bssl/jwt";
    private static final String RC9_MEMBERSHIP_FORMAT = "VC1_0_JWT";
    private static final String DEFINITIONS_TABLE = "credential_definitions";
    private static final String USAGE_VC_ID_INDEX = "credential_resource_usage_vc_id";
    private static final String USAGE_ISSUANCE_PROCESS_INDEX = "credential_resource_participant_usage_issuance_process";
    private static final AtomicInteger DATABASE_COUNTER = new AtomicInteger();

    private static PostgreSQLContainer postgres;

    @BeforeAll
    static void startDatabase() {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable(),
                "Docker is not available, skipping the Postgres-backed test");
        postgres = new PostgreSQLContainer("postgres:18-alpine");
        postgres.start();
    }

    @AfterAll
    static void stopDatabase() {
        if (postgres != null) {
            postgres.stop();
        }
    }

    @Test
    void upgradeBackfillsTheProfileAndDropsTheFormat() throws Exception {
        var url = createDatabase();
        migrateBeforeProfileChangeset(url);
        seedDefinition(url, RC9_MEMBERSHIP_FORMAT);

        assertThat(runExecutor(url)).isZero();

        assertThat(query(url, "SELECT id, profile FROM credential_definitions")).containsExactly("def-1|" + MEMBERSHIP_PROFILE);
        assertFinalShape(url);
    }

    @Test
    void freshDatabaseReachesTheSameShapeAsTheUpgradedOne() throws Exception {
        var upgraded = createDatabase();
        migrateBeforeProfileChangeset(upgraded);
        seedDefinition(upgraded, RC9_MEMBERSHIP_FORMAT);
        assertThat(runExecutor(upgraded)).isZero();
        var fresh = createDatabase();

        assertThat(runExecutor(fresh)).isZero();

        assertFinalShape(fresh);
        assertThat(shape(fresh)).isNotEmpty().isEqualTo(shape(upgraded));
    }

    @Test
    void runningTheExecutorAgainChangesNothing() throws Exception {
        var url = createDatabase();
        migrateBeforeProfileChangeset(url);
        seedDefinition(url, RC9_MEMBERSHIP_FORMAT);
        assertThat(runExecutor(url)).isZero();
        var appliedChangesets = appliedChangesets(url);
        var shape = shape(url);

        assertThat(runExecutor(url)).isZero();

        assertThat(appliedChangesets(url)).isNotEmpty().isEqualTo(appliedChangesets);
        assertThat(shape(url)).isEqualTo(shape);
        assertThat(query(url, "SELECT id, profile FROM credential_definitions")).containsExactly("def-1|" + MEMBERSHIP_PROFILE);
    }

    private static void assertFinalShape(String url) throws SQLException {
        assertThat(columnNullability(url, "profile")).containsExactly("NO");
        assertThat(columnNullability(url, "format")).isEmpty();
        assertThat(query(url, "SELECT indexname FROM pg_indexes WHERE schemaname = current_schema() "
                + "AND tablename = 'credential_resource' AND indexname IN ('%s', '%s') ORDER BY indexname"
                .formatted(USAGE_VC_ID_INDEX, USAGE_ISSUANCE_PROCESS_INDEX)))
                .containsExactly(USAGE_ISSUANCE_PROCESS_INDEX, USAGE_VC_ID_INDEX);
        var schema = query(url, "SELECT current_schema()").getFirst();
        assertThat(indexDefinition(url, USAGE_VC_ID_INDEX)).isEqualTo(
                "CREATE INDEX %s ON %s.credential_resource USING btree (usage, ((verifiable_credential ->> 'id'::text)))"
                        .formatted(USAGE_VC_ID_INDEX, schema));
        assertThat(indexDefinition(url, USAGE_ISSUANCE_PROCESS_INDEX)).isEqualTo(
                ("CREATE INDEX %s ON %s.credential_resource USING btree "
                        + "(participant_context_id, usage, ((metadata ->> 'issuanceProcessId'::text)))")
                        .formatted(USAGE_ISSUANCE_PROCESS_INDEX, schema));
    }

    private static String indexDefinition(String url, String index) throws SQLException {
        return query(url, "SELECT indexdef FROM pg_indexes WHERE schemaname = current_schema() "
                + "AND indexname = '%s'".formatted(index)).getFirst();
    }

    private static List<String> columnNullability(String url, String column) throws SQLException {
        return query(url, "SELECT is_nullable FROM information_schema.columns WHERE table_schema = current_schema() "
                + "AND table_name = '%s' AND column_name = '%s'".formatted(DEFINITIONS_TABLE, column));
    }

    private static List<String> shape(String url) throws SQLException {
        var shape = new ArrayList<>(query(url, "SELECT column_name, data_type, character_maximum_length, is_nullable, "
                + "column_default FROM information_schema.columns WHERE table_schema = current_schema() "
                + "AND table_name = '%s' ORDER BY column_name".formatted(DEFINITIONS_TABLE)));
        shape.addAll(query(url, "SELECT indexname, indexdef FROM pg_indexes WHERE schemaname = current_schema() "
                + "AND tablename IN ('%s', 'credential_resource') ORDER BY indexname".formatted(DEFINITIONS_TABLE)));
        return shape;
    }

    private static List<String> appliedChangesets(String url) throws SQLException {
        return query(url, "SELECT id, md5sum, orderexecuted, dateexecuted FROM databasechangelog ORDER BY orderexecuted");
    }

    private static void seedDefinition(String url, String format) throws SQLException {
        execute(url, ("INSERT INTO credential_definitions (id, participant_context_id, credential_type, validity, "
                + "format, created_date) VALUES ('def-1', 'ctx-1', 'MembershipCredential', 3600, '%s', 1)").formatted(format));
    }

    private static void migrateBeforeProfileChangeset(String url) throws Exception {
        var changelogFile = "liquibase/" + CHANGELOG + "-changelog.xml";
        var accessor = new ClassLoaderResourceAccessor();
        var parsed = ChangeLogParserFactory.getInstance().getParser(changelogFile, accessor)
                .parse(changelogFile, new ChangeLogParameters(), accessor);
        var ids = parsed.getChangeSets().stream().map(ChangeSet::getId).toList();
        assertThat(ids).contains(PROFILE_CHANGESET);

        Scope.child(Scope.Attr.resourceAccessor, accessor, () -> {
            var update = new CommandScope("updateCount");
            update.addArgumentValue("changelogFile", changelogFile);
            update.addArgumentValue("url", url);
            update.addArgumentValue("username", postgres.getUsername());
            update.addArgumentValue("password", postgres.getPassword());
            update.addArgumentValue("contexts", "!admin");
            update.addArgumentValue("count", ids.indexOf(PROFILE_CHANGESET));
            update.execute();
        });
        assertThat(query(url, "SELECT count(*) FROM databasechangelog WHERE id = '%s'".formatted(PROFILE_CHANGESET)))
                .containsExactly("0");
        assertThat(columnNullability(url, "format")).containsExactly("NO");
    }

    private static int runExecutor(String url) throws Exception {
        var args = new String[] {
            "--changelog=" + CHANGELOG, "--url=" + url, "--username=" + postgres.getUsername(), "--contexts=!admin", "update"};
        return Scope.child(Map.of("liquibase.command.password", postgres.getPassword()),
                () -> new CommandLine(new LiquibaseExecutor()).execute(args));
    }

    private static String createDatabase() throws SQLException {
        var database = "issuer_profile_migration_" + DATABASE_COUNTER.incrementAndGet();
        try (var connection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + database);
        }
        return postgres.getJdbcUrl().replace("/" + postgres.getDatabaseName(), "/" + database);
    }

    private static void execute(String url, String sql) throws SQLException {
        try (var connection = DriverManager.getConnection(url, postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static List<String> query(String url, String sql) throws SQLException {
        var rows = new ArrayList<String>();
        try (var connection = DriverManager.getConnection(url, postgres.getUsername(), postgres.getPassword());
             var statement = connection.createStatement();
             var resultSet = statement.executeQuery(sql)) {
            var columns = resultSet.getMetaData().getColumnCount();
            while (resultSet.next()) {
                var row = new ArrayList<String>();
                for (var i = 1; i <= columns; i++) {
                    row.add(resultSet.getString(i));
                }
                rows.add(String.join("|", row));
            }
        }
        return rows;
    }
}
