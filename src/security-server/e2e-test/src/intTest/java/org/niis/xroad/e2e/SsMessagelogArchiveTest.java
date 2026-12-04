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

import ee.ria.xroad.common.asic.AsicContainer;
import ee.ria.xroad.common.asic.AsicContainerVerifier;
import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.message.RestMessage;
import ee.ria.xroad.common.message.RestRequest;
import ee.ria.xroad.common.message.RestResponse;
import ee.ria.xroad.common.message.SoapMessageImpl;
import ee.ria.xroad.common.message.StaxEventSoapParserImpl;
import ee.ria.xroad.common.util.MimeTypes;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.niis.xroad.e2e.container.SsStackSetup;
import org.niis.xroad.globalconf.impl.ocsp.OcspVerifierFactory;
import org.niis.xroad.test.apitest.core.config.ApiTestConfigSource;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;
import org.niis.xroad.test.globalconf.TestGlobalConfFactory;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Runs after {@link SsProxyMessageFlowTest}: the messagelog counts asserted here are the records its
 * traffic produced on ss0 and ss1. Method order matters too: the first test downloads the verificationconf that
 * verifies every archive, and the second produces the {@code mlog-*} files the decryption tests read.
 */
@DisplayName("SS message log - archive, cleanup and encryption-key-scoped decryption")
@Order(200)
@Slf4j
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SuppressWarnings("checkstyle:magicnumber")
class SsMessagelogArchiveTest extends E2eTest {

    private static final String MESSAGELOG_ARCHIVES_FILE = "messagelog-archives.tar.gz";
    private static final String DEFAULT_PASSPHRASE = "secret";
    private static final String SS0_TEST_SERVICE_PROVIDER = "DEV:COM:1234:TestService";
    private static final String SS1_TEST_CLIENT_PREFIX = "mlog-DEV_COM_4321_TestClient-";
    private static final String SS1_TEST_CONSUMER_PREFIX = "mlog-DEV_COM_1234_test-consumer-";
    private static final int SS0_SERVICE_PROVIDER_MESSAGELOG_COUNT = 8;
    private static final int SS1_CLIENT_MESSAGELOG_COUNT = 6;
    private static final int SS1_CONSUMER_MESSAGELOG_COUNT = 2;

    private static final Map<String, String> PRE_ARCHIVE_MESSAGELOG = new ConcurrentHashMap<>();

    @Test
    @Order(1)
    @DisplayName("SS0 Messagelogs are successfully archived and removed from database")
    void ss0MessagelogsAreArchivedAndRemoved(E2eEnvironment env, MessagelogArchiveOps archiveOps, MessagelogDbOps dbOps) {
        given("the environment is initialized", () -> assertThat(env.isInitialized()).isTrue());

        and("ss0 messagelog contents are captured for diagnostics before archiving",
                () -> captureMessagelogSnapshot(dbOps, "ss0"));
        and("message log 'archive DEV' is triggered on ss0", () -> archiveOps.triggerMessageLogCommand("ss0", "archive DEV"));
        and("global configuration is fetched from ss0's proxy for messagelog verification",
                () -> fetchGlobalConfForMessagelogVerification(env, "ss0"));
        and("messagelog archives are downloaded from ss0", () ->
                archiveOps.downloadMessageLogArchives("ss0", resourceDir() + "ss0"));

        then("ss0 has %d messagelogs of service provider '%s' in the archives and all archived messagelogs are cryptographically valid"
                .formatted(SS0_SERVICE_PROVIDER_MESSAGELOG_COUNT, SS0_TEST_SERVICE_PROVIDER), () ->
                assertMessagelogArchivePresent("ss0", "service provider '" + SS0_TEST_SERVICE_PROVIDER + "'",
                        message -> isServiceProvider(message, SS0_TEST_SERVICE_PROVIDER),
                        SS0_SERVICE_PROVIDER_MESSAGELOG_COUNT));

        when("message log 'cleanup' is triggered on ss0", () -> archiveOps.triggerMessageLogCommand("ss0", "cleanup"));
        then("ss0 contains 0 messagelog entries", () -> assertMessagelogEntryCount(dbOps, "ss0", 0));
    }

    @Test
    @Order(2)
    @DisplayName("SS1 messagelog is successfully archived and removed from database")
    void ss1MessagelogIsArchivedAndRemoved(MessagelogArchiveOps archiveOps, MessagelogDbOps dbOps) {
        given("ss1 messagelog contents are captured for diagnostics before archiving",
                () -> captureMessagelogSnapshot(dbOps, "ss1"));
        when("message log 'archive DEV' is triggered on ss1", () -> archiveOps.triggerMessageLogCommand("ss1", "archive DEV"));
        and("message log 'cleanup' is triggered on ss1", () -> archiveOps.triggerMessageLogCommand("ss1", "cleanup"));
        and("messagelog archives are downloaded from ss1", () ->
                archiveOps.downloadMessageLogArchives("ss1", resourceDir() + "ss1"));

        then("ss1 contains 0 messagelog entries", () -> assertMessagelogEntryCount(dbOps, "ss1", 0));
    }

    @Test
    @Order(3)
    @DisplayName("DEV/COM/4321 messagelogs can be decrypted with key 8A4BB80EEE081BDE")
    void dev4321MessagelogsCanBeDecryptedWithKey1(MessagelogArchiveOps archiveOps) {
        then("ss1 messagelog archives 'mlog-DEV_COM_4321' can be decrypted using key '8A4BB80EEE081BDE'", () ->
                assertArchivesCanBeDecrypted(archiveOps, "ss1", "mlog-DEV_COM_4321", "8A4BB80EEE081BDE"));
        and("ss1/8A4BB80EEE081BDE has %d '%s' messagelogs present in the archives and all archived messagelogs are cryptographically valid"
                .formatted(SS1_CLIENT_MESSAGELOG_COUNT, SS1_TEST_CLIENT_PREFIX), () ->
                assertMessagelogArchivePresent("ss1/8A4BB80EEE081BDE", SS1_TEST_CLIENT_PREFIX,
                        SS1_CLIENT_MESSAGELOG_COUNT));
    }

    @Test
    @Order(4)
    @DisplayName("DEV/COM/4321 messagelogs can be decrypted with key E93952B01C2D2EA5")
    void dev4321MessagelogsCanBeDecryptedWithKey2(MessagelogArchiveOps archiveOps) {
        then("ss1 messagelog archives 'mlog-DEV_COM_4321' can be decrypted using key 'E93952B01C2D2EA5'", () ->
                assertArchivesCanBeDecrypted(archiveOps, "ss1", "mlog-DEV_COM_4321", "E93952B01C2D2EA5"));
        and("ss1/E93952B01C2D2EA5 has %d '%s' messagelogs present in the archives and all archived messagelogs are cryptographically valid"
                .formatted(SS1_CLIENT_MESSAGELOG_COUNT, SS1_TEST_CLIENT_PREFIX), () ->
                assertMessagelogArchivePresent("ss1/E93952B01C2D2EA5", SS1_TEST_CLIENT_PREFIX,
                        SS1_CLIENT_MESSAGELOG_COUNT));
    }

    @Test
    @Order(5)
    @DisplayName("DEV/COM/1234 messagelogs can be decrypted with key 3BD9C292C63580F8")
    void dev1234MessagelogsCanBeDecryptedWithKey3(MessagelogArchiveOps archiveOps) {
        when("ss1 messagelog archives 'mlog-DEV_COM_1234_test-consumer' can be decrypted using key '3BD9C292C63580F8'", () ->
                assertArchivesCanBeDecrypted(archiveOps, "ss1", "mlog-DEV_COM_1234_test-consumer", "3BD9C292C63580F8"));
        and("ss1/3BD9C292C63580F8 has %d '%s' messagelogs present in the archives and all archived messagelogs are cryptographically valid"
                .formatted(SS1_CONSUMER_MESSAGELOG_COUNT, SS1_TEST_CONSUMER_PREFIX), () ->
                assertMessagelogArchivePresent("ss1/3BD9C292C63580F8", SS1_TEST_CONSUMER_PREFIX,
                        SS1_CONSUMER_MESSAGELOG_COUNT));
    }

    @Test
    @Order(6)
    @DisplayName("messagelogs decryption with other keys fails")
    void messagelogDecryptionWithOtherKeysFails(MessagelogArchiveOps archiveOps) {
        given("ss1 messagelog archives 'mlog-DEV_COM_4321' can not be decrypted using key '3BD9C292C63580F8'", () ->
                assertArchivesCannotBeDecrypted(archiveOps, "ss1", "mlog-DEV_COM_4321", "3BD9C292C63580F8"));
        and("ss1 messagelog archives 'mlog-DEV_COM_1234_test-consumer' can not be decrypted using key 'E93952B01C2D2EA5'", () ->
                assertArchivesCannotBeDecrypted(archiveOps, "ss1", "mlog-DEV_COM_1234_test-consumer", "E93952B01C2D2EA5"));
        and("ss1 messagelog archives 'mlog-DEV_COM_1234_test-consumer' can not be decrypted using key '8A4BB80EEE081BDE'", () ->
                assertArchivesCannotBeDecrypted(archiveOps, "ss1", "mlog-DEV_COM_1234_test-consumer", "8A4BB80EEE081BDE"));
    }

    @SneakyThrows
    private void fetchGlobalConfForMessagelogVerification(E2eEnvironment env, String envName) {
        var mapping = env.getContainerMapping(envName, SsStackSetup.PROXY, SsStackSetup.Port.PROXY);

        try (var zis = new ZipInputStream(RestAssuredFactory.givenSilent()
                .get("http://%s:%s/verificationconf".formatted(mapping.host(), mapping.port()))
                .asInputStream())) {
            for (var entry = zis.getNextEntry(); entry != null; entry = zis.getNextEntry()) {
                var path = Path.of(resourceDir()).resolve(entry.getName());
                if (!entry.isDirectory()) {
                    Files.createDirectories(path.getParent());
                    Files.copy(zis, path, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private void assertMessagelogArchivePresent(String localEnvDir, String countedFilePrefix, int expectedMessagelogCount) {
        assertMessagelogArchivePresent(localEnvDir, "archive files '" + countedFilePrefix + "*'",
                message -> message.archiveName().startsWith("./" + countedFilePrefix), expectedMessagelogCount);
    }

    private record ArchivedMessage(String archiveName, String entryName, Path asiceContainer) {

        String description() {
            return archiveName + " -> " + entryName;
        }
    }

    private void assertMessagelogArchivePresent(String localEnvDir, String countedDescription,
                                                Predicate<ArchivedMessage> isCounted, int expectedMessagelogCount) {
        var archiveEntries = new ArrayList<String>();
        var countedEntries = new ArrayList<String>();

        forEachVerifiedMessage(localEnvDir, message -> {
            archiveEntries.add(message.description());
            if (isCounted.test(message)) {
                countedEntries.add(message.description());
            }
        });

        assertThat(countedEntries.size())
                .withFailMessage(() -> describeArchiveCountMismatch(
                        localEnvDir, countedDescription, expectedMessagelogCount, countedEntries, archiveEntries))
                .isEqualTo(expectedMessagelogCount);
    }

    @SneakyThrows
    private void forEachVerifiedMessage(String localEnvDir, Consumer<ArchivedMessage> consumer) {
        var localCompressedArchivesPath = resourceDir() + localEnvDir + "/" + MESSAGELOG_ARCHIVES_FILE;
        try (var tis = new TarArchiveInputStream(new GZIPInputStream(new FileInputStream(localCompressedArchivesPath)))) {
            TarArchiveEntry entry;
            while ((entry = tis.getNextTarEntry()) != null) {
                if (entry.getName().equals("./")) {
                    continue;
                }
                assertThat(entry.getName()).matches("\\./mlog-.*\\.zip");
                forEachVerifiedAsice(localEnvDir, entry.getName(), tis.readAllBytes(), consumer);
            }
        }
    }

    @SneakyThrows
    private void forEachVerifiedAsice(String localEnvDir, String archiveName, byte[] archiveZip,
                                      Consumer<ArchivedMessage> consumer) {
        try (var zis = new ZipInputStream(new ByteArrayInputStream(archiveZip))) {
            ZipEntry archiveEntry;
            while ((archiveEntry = zis.getNextEntry()) != null) {
                if (archiveEntry.getName().equals("linkinginfo")) {
                    continue;
                }
                assertThat(archiveEntry.getName()).endsWith(".asice");
                var tmpAsiceContainer = Files.write(
                        Path.of(resourceDir(), localEnvDir, archiveEntry.getName()), zis.readAllBytes());
                verifyMessagelog(tmpAsiceContainer);
                consumer.accept(new ArchivedMessage(archiveName, archiveEntry.getName(), tmpAsiceContainer));
                Files.delete(tmpAsiceContainer);
            }
        }
    }

    private void captureMessagelogSnapshot(MessagelogDbOps dbOps, String env) {
        var countsBySender = dbOps.execMessagelogSql(env,
                "SELECT memberclass, membercode, subsystemcode, response, count(*) FROM logrecord "
                        + "GROUP BY memberclass, membercode, subsystemcode, response "
                        + "ORDER BY memberclass, membercode, subsystemcode, response");
        var records = dbOps.execMessagelogSql(env,
                "SELECT id, time, discriminator, response, memberclass, membercode, subsystemcode, queryid, "
                        + "xrequestid, keyid, archived FROM logrecord ORDER BY time, id");
        var snapshot = String.format(
                "counts (memberclass|membercode|subsystemcode|response|count):%n%s%n%n"
                        + "records (id|time|discriminator|response|memberclass|membercode|subsystemcode|queryid|"
                        + "xrequestid|keyid|archived):%n%s",
                countsBySender, records);
        PRE_ARCHIVE_MESSAGELOG.put(env, snapshot);
        log.info("Pre-archive messagelog snapshot for {}:\n{}", env, snapshot);
    }

    private String describeArchiveCountMismatch(String localEnvDir, String countedDescription, int expectedCount,
                                                List<String> countedEntries, List<String> archiveEntries) {
        var envKey = localEnvDir.startsWith("ss0") ? "ss0" : "ss1";
        return String.format(
                "Expected %d messagelog record(s) in archive '%s' for %s but found %d.%n"
                        + "Counted .asice entries (%d):%n  %s%n%n"
                        + "All verified .asice entries in the archive (%d):%n  %s%n%n"
                        + "Messagelog DB snapshot for '%s' captured before 'archive DEV' "
                        + "(identifies the surplus/missing record):%n%s",
                expectedCount, localEnvDir, countedDescription, countedEntries.size(),
                countedEntries.size(), String.join(String.format("%n  "), countedEntries),
                archiveEntries.size(), String.join(String.format("%n  "), archiveEntries),
                envKey, PRE_ARCHIVE_MESSAGELOG.getOrDefault(envKey, "(snapshot not captured)"));
    }

    @SneakyThrows
    private void verifyMessagelog(Path asiceContainer) {
        new AsicContainerVerifier(
                TestGlobalConfFactory.create(resourceDir() + "verificationconf"),
                new OcspVerifierFactory(),
                asiceContainer.toString()
        ).verify();
    }

    private static boolean isServiceProvider(ArchivedMessage message, String serviceProvider) {
        return readServiceProvider(message.asiceContainer())
                .map(clientId -> clientId.toShortString(':'))
                .filter(serviceProvider::equals)
                .isPresent();
    }

    /**
     * Returns the provider of the called service, or empty for a record that is not a request with a service,
     * such as a SOAP fault.
     */
    @SneakyThrows
    private static Optional<ClientId> readServiceProvider(Path asiceContainer) {
        try (var in = new FileInputStream(asiceContainer.toFile())) {
            var message = AsicContainer.read(in).getMessage();
            var messageBytes = message.getBytes(UTF_8);
            if (message.startsWith("<")) {
                var soap = new StaxEventSoapParserImpl().parse(MimeTypes.TEXT_XML_UTF8, new ByteArrayInputStream(messageBytes));
                if (soap instanceof SoapMessageImpl request && request.getService() != null) {
                    return Optional.of(request.getService().getClientId());
                }
                return Optional.empty();
            }
            return switch (RestMessage.of(messageBytes)) {
                case RestRequest request -> Optional.of(request.getServiceId().getClientId());
                case RestResponse response -> Optional.of(response.getServiceId().getClientId());
                default -> throw new IllegalStateException("Unexpected REST message in " + asiceContainer.getFileName());
            };
        }
    }

    private void assertMessagelogEntryCount(MessagelogDbOps dbOps, String envName, int expectedCount) {
        var recordsCount = Integer.parseInt(dbOps.execMessagelogSql(envName, "SELECT COUNT(id) FROM logrecord"));
        assertThat(recordsCount).isEqualTo(expectedCount);
    }

    private void assertArchivesCanBeDecrypted(MessagelogArchiveOps archiveOps, String envName, String filePrefix, String keyId) {
        var outputDir = resourceDir() + envName + "/" + keyId;
        var processedFilesCount = archiveOps.decryptArchives(envName, filePrefix, keyId, DEFAULT_PASSPHRASE, outputDir);
        var decryptedFilesCount = countTarballEntries(outputDir + "/" + MESSAGELOG_ARCHIVES_FILE);

        assertThat(decryptedFilesCount).isEqualTo(processedFilesCount);
    }

    private void assertArchivesCannotBeDecrypted(MessagelogArchiveOps archiveOps, String envName, String filePrefix, String keyId) {
        var outputDir = resourceDir() + envName + "/" + keyId;
        archiveOps.decryptArchives(envName, filePrefix, keyId, DEFAULT_PASSPHRASE, outputDir);
        var decryptedFilesCount = countTarballEntries(outputDir + "/" + MESSAGELOG_ARCHIVES_FILE);

        assertThat(decryptedFilesCount).isZero();
    }

    @SneakyThrows
    private int countTarballEntries(String tarballPath) {
        try (var tis = new TarArchiveInputStream(new GZIPInputStream(new FileInputStream(tarballPath)))) {
            var count = 0;
            TarArchiveEntry entry;
            while ((entry = tis.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    count++;
                }
            }
            return count;
        }
    }

    private String resourceDir() {
        return ApiTestConfigSource.getInstance().getCoreProperties().resourceDir();
    }
}
