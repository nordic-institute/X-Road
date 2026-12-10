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

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.e2e.capability.Capability;
import org.niis.xroad.e2e.capability.NativeHostCapabilities;
import org.niis.xroad.e2e.container.SsStackSetup;
import org.niis.xroad.e2e.host.CsDbLeaderProbe;
import org.niis.xroad.e2e.host.HostShell;
import org.niis.xroad.e2e.host.HostShell.ShellResult;
import org.niis.xroad.e2e.host.HostTargets;
import org.niis.xroad.e2e.host.HostTransportException;
import org.niis.xroad.test.apitest.core.config.ApiTestCoreProperties;
import org.niis.xroad.test.apitest.core.container.BaseComposeSetup;
import org.testcontainers.containers.Container;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Base of the e2e environments whose servers are pre-provisioned native hosts (packages installed by
 * Ansible), reached through a {@link HostShell}. Bring-up and teardown are no-ops. Extends
 * {@link BaseComposeSetup} only to satisfy the api-test-core session-listener/extension lifecycle; the
 * inherited compose accessors are overridden to fail loudly — test code must go through
 * {@link E2eEnvironment} and the ops interfaces.
 */
@Slf4j
public abstract class NativeHostEnvSetup extends BaseComposeSetup
        implements E2eEnvironment, MessagelogDbOps, MessagelogArchiveOps, DsControlPlaneDbOps, CsIssuerDbOps, DidResolutionOps,
        OpMonitorHostOps {

    private static final int PROBE_TIMEOUT_MS = 5000;
    private static final String MESSAGELOG_SEARCH_PATH = "--search_path=messagelog,public";
    private static final String DS_CONTROL_PLANE_DB = "ds-control-plane";
    // The schema is named identically to the database, "ds-control-plane" — its dash means it is not a bare SQL
    // identifier, so it must be double-quoted in the search_path GUC value or postgres rejects/misparses it.
    private static final String DS_CONTROL_PLANE_SEARCH_PATH = "--search_path=\"ds-control-plane\",public";
    private static final String CS_ISSUER_DB = "centerui_production";
    private static final String CS_ISSUER_SEARCH_PATH = "--search_path=\"ds-issuer-service\",public";
    private static final String ARCHIVE_DIR = "/var/lib/xroad";
    private static final String ARCHIVER_LOG = "/var/log/xroad/message-log-archiver.log";
    private static final String ARCHIVER_CLI = "/usr/share/xroad/bin/xroad-message-log-archiver";
    private static final String ARCHIVE_SUCCESS_MARKER = "Archival operation completed successfully";
    private static final String CLEANUP_SUCCESS_MARKER = "Cleanup operation completed successfully";
    private static final String ARCHIVES_TARBALL = "/messagelog-archives.tar.gz";
    private static final String TARBALL_PATH_PREFIX = "/tmp/messagelog-archives-";
    private static final String DB_PROPERTY_SCRIPT = "/usr/share/xroad/scripts/db_property.sh";
    private static final int DB_PROPERTY_NOT_SET = 1;
    private static final String SERVERCONF_CACHE_PERIOD_KEY = "xroad.common-server-conf.cache-period";

    private final HostShell hostShell;
    private final HostTargets hostTargets;
    private final String modeName;
    private final CsDbLeaderProbe csDbLeaderProbe;
    private Duration serverConfCachePeriod;
    private final boolean csCluster;
    private Set<Capability> capabilities;

    protected NativeHostEnvSetup(HostShell hostShell, HostTargets hostTargets, String modeName,
                                 NativeHostTopologyProperties topology, ApiTestCoreProperties coreProperties) {
        super(coreProperties);
        this.hostShell = hostShell;
        this.hostTargets = hostTargets;
        this.modeName = modeName;
        this.csCluster = topology.csCluster();
        this.csDbLeaderProbe = topology.csDbHosts()
                .filter(hosts -> !hosts.isEmpty())
                .map(hosts -> new CsDbLeaderProbe(hostShell, hosts))
                .orElse(null);
    }

    /**
     * Returns the address the test JVM reaches the logical host by, for ports the hosts expose.
     */
    protected abstract String resolveHost(String env);

    /**
     * Returns the proxy port, the same on all Security Server hosts.
     */
    protected abstract int proxyPort();

    @Override
    public void start() {
        log.info("Using pre-provisioned {} environment (ss0={}, ss1={}); bring-up is externally managed",
                modeName, resolveHost("ss0"), resolveHost("ss1"));
        capabilities = NativeHostCapabilities.of(hasHost(OPMON), csCluster);
        log.info("{} environment capabilities: {}", modeName, capabilities);
    }

    @Override
    public Set<Capability> capabilities() {
        return capabilities;
    }

    @Override
    public void stop() {
        log.info("Leaving {} environment running; teardown is externally managed", modeName);
    }

    @Override
    public ContainerMapping getContainerMapping(String env, String service, int port) {
        return new ContainerMapping(resolveHost(env), port == SsStackSetup.Port.PROXY ? proxyPort() : port);
    }

    @Override
    public boolean isInitialized() {
        return probePort(resolveHost("ss0"), proxyPort()) && probePort(resolveHost("ss1"), proxyPort());
    }

    @Override
    public String securityServerAddress(String env) {
        return resolveHost(env);
    }

    /** The longest cache period stored on ss0 and ss1, read once, so a wait covers both servers. */
    @Override
    public synchronized Duration serverConfCachePeriod() {
        if (serverConfCachePeriod == null) {
            serverConfCachePeriod = Stream.of("ss0", "ss1")
                    .map(this::readServerConfCachePeriod)
                    .max(Comparator.naturalOrder())
                    .orElseThrow();
        }
        return serverConfCachePeriod;
    }

    private Duration readServerConfCachePeriod(String env) {
        var result = exec(env, DB_PROPERTY_SCRIPT, "get", SERVERCONF_CACHE_PERIOD_KEY);
        return switch (result.exitCode()) {
            case 0 -> Duration.ofSeconds(Long.parseLong(result.stdout().trim()));
            case DB_PROPERTY_NOT_SET -> E2eEnvironment.super.serverConfCachePeriod();
            default -> throw new IllegalStateException("reading %s on %s failed (exit %d): %s"
                    .formatted(SERVERCONF_CACHE_PERIOD_KEY, env, result.exitCode(), result.stderr()));
        };
    }

    @Override
    public String execMessagelogSql(String env, String sql) {
        return execPsql(hostTargets.target(env), "messagelog", sql, "PGOPTIONS=" + MESSAGELOG_SEARCH_PATH);
    }

    /** Fetched from the Security Server host itself, which reaches its own identity hub at its own host name. */
    @Override
    public DidDocumentResponse resolveDidDocument(String env, String url) {
        var result = execChecked(hostTargets.target(env), DidDocumentResponse.curlCommand(url));
        return DidDocumentResponse.fromCurlOutput(result.stdout());
    }

    @Override
    public boolean hasHost(String env) {
        return hostTargets.reachable(env, hostShell);
    }

    @Override
    public ShellResult exec(String env, String... command) {
        return hostShell.exec(hostTargets.target(env), command);
    }

    @Override
    public ShellResult systemctl(String env, String... arguments) {
        var command = new ArrayList<String>(List.of("systemctl"));
        command.addAll(List.of(arguments));
        return exec(env, command.toArray(String[]::new));
    }

    @Override
    public void pullFile(String env, String remotePath, Path localPath) {
        hostShell.pull(hostTargets.target(env), remotePath, localPath);
    }

    @Override
    public String execDsControlPlaneSql(String env, String sql) {
        return execPsql(hostTargets.target(env), DS_CONTROL_PLANE_DB, sql, "PGOPTIONS=" + DS_CONTROL_PLANE_SEARCH_PATH);
    }

    /**
     * The issuer's credential store lives inside the Central Server's own database, so every call
     * targets the Central Server database regardless of which Security Server the caller is investigating.
     * With database hosts configured the call goes to the host that is writable at that moment, found
     * again on every call; otherwise it goes to the {@code aux} host.
     */
    @Override
    public String execCsIssuerSql(String env, String sql) {
        var target = csDbLeaderProbe != null ? csDbLeaderProbe.leader() : hostTargets.target(env);
        return execPsql(target, CS_ISSUER_DB, sql, "PGOPTIONS=" + CS_ISSUER_SEARCH_PATH);
    }

    /**
     * Runs a query against the given database's local postgres instance on the target. {@code extraEnv}
     * carries any {@code KEY=value} pairs the {@code sudo} invocation should forward — messagelog's,
     * ds-control-plane's and the Central Server's ds-issuer-service tables all live in a non-default
     * schema, so each needs its own search path.
     */
    private String execPsql(String target, String database, String sql, String... extraEnv) {
        var command = new ArrayList<String>(List.of("sudo", "-u", "postgres"));
        command.addAll(List.of(extraEnv));
        command.addAll(List.of("psql", "-d", database, "-tAX", "-c", sql));

        // The sudoers noise some hosts emit on stderr on every call must not be mistaken for failure.
        var result = hostShell.exec(target, command.toArray(String[]::new));
        if (result.exitCode() != 0) {
            throw new IllegalStateException(
                    "psql query on %s failed (exit %d): %s".formatted(database, result.exitCode(), result.stderr()));
        }
        return result.stdout();
    }

    @Override
    public void triggerMessageLogCommand(String env, String command) {
        var target = hostTargets.target(env);
        var archiverCommand = new ArrayList<String>(List.of("sudo", "-u", "xroad", ARCHIVER_CLI));
        archiverCommand.addAll(List.of(command.trim().split("\\s+")));

        var result = hostShell.exec(target, archiverCommand.toArray(String[]::new));

        // The CLI exits non-zero on an operation failure, but its output goes to the log file —
        // the %native Quarkus profile disables console logging in favor of
        // /var/log/xroad/message-log-archiver.log — so the success marker is verified there and
        // the log tail carries an operation failure's cause. Only a startup-level failure
        // (JVM/config/connection) surfaces on the process streams.
        var successMarker = command.startsWith("archive") ? ARCHIVE_SUCCESS_MARKER : CLEANUP_SUCCESS_MARKER;
        var logTail = hostShell.exec(target, "tail", "-n", "50", ARCHIVER_LOG).stdout();
        if (result.exitCode() != 0 || !logTail.contains(successMarker)) {
            throw new IllegalStateException(
                    "message log %s on %s did not report success (exit %d); stderr: %s; stdout: %s; log tail:\n%s"
                            .formatted(command, env, result.exitCode(), result.stderr(), result.stdout(), logTail));
        }
    }

    @Override
    public void downloadMessageLogArchives(String env, String localDir) {
        downloadArchivesTarball(hostTargets.target(env), ARCHIVE_DIR, localDir);
    }

    @Override
    public int decryptArchives(String env, String filePrefix, String keyId, String passphrase, String outputDir) {
        var target = hostTargets.target(env);
        var keyFile = Path.of(coreProperties.resourceDir() + "gpg_keys/" + keyId + ".asc");
        var workDir = "/tmp/decrypt-" + UUID.randomUUID();
        var gnupgHome = workDir + "/gnupg";
        var decryptedDir = workDir + "/out";

        try {
            // Decryption happens on the host, using its own gpg, rather than on the test
            // host: the fixture keys carry no encryption capability, which gpg 2.4.x tolerates and
            // 2.5+ refuses, so a test-host decrypt makes the outcome depend on the test host's gpg
            // version. Only the recipient private key ever leaves the test host, piped in over
            // the shell's stdin; nothing is written to a container image or left behind on disk.
            var listResult = execChecked(target,
                    "find", ARCHIVE_DIR, "-maxdepth", "1", "-type", "f", "-name", filePrefix + "*.gpg");
            var remoteFiles = listResult.stdout().lines().filter(line -> !line.isBlank()).toList();

            execChecked(target, "mkdir", "-p", "-m", "700", gnupgHome);
            execChecked(target, "mkdir", "-p", decryptedDir);
            importKey(target, gnupgHome, keyFile);

            for (var remoteFile : remoteFiles) {
                decryptOneOnHost(target, gnupgHome, remoteFile, passphrase, decryptedDir);
            }

            downloadDecryptedTarball(target, decryptedDir, outputDir);
            return remoteFiles.size();
        } finally {
            removeWorkDir(target, workDir);
        }
    }

    private void removeWorkDir(String target, String workDir) {
        try {
            hostShell.exec(target, "rm", "-rf", workDir);
        } catch (HostTransportException e) {
            log.warn("Could not remove {} on {}: {}", workDir, target, e.getMessage());
        }
    }

    @SneakyThrows
    private void downloadArchivesTarball(String target, String remoteDir, String localDir) {
        Files.createDirectories(Path.of(localDir));
        var remoteTarball = TARBALL_PATH_PREFIX + UUID.randomUUID() + ".tar.gz";

        // Native SS hosts have other content under /var/lib/xroad (a "backup" directory, dotfiles)
        // that compose's stripped-down message-log-cli image never has; only mlog-* archive files
        // belong in the tarball the archive assertions later read entry-by-entry.
        execChecked(target, "sh", "-c", "cd %s && find . -maxdepth 1 -type f -name 'mlog-*' | tar czf %s -T -"
                .formatted(remoteDir, remoteTarball));
        execChecked(target, "chmod", "0644", remoteTarball);
        pullAndRemove(target, remoteTarball, localDir);
    }

    /**
     * Tars up the host's decrypted-files directory and downloads it, mirroring
     * {@link #downloadArchivesTarball}. An empty {@code remoteDecryptedDir} still yields a readable
     * tarball containing only its own directory entry, so a wrong key/passphrase produces zero file
     * entries rather than a missing or broken tarball.
     */
    @SneakyThrows
    private void downloadDecryptedTarball(String target, String remoteDecryptedDir, String localDir) {
        Files.createDirectories(Path.of(localDir));
        var remoteTarball = TARBALL_PATH_PREFIX + UUID.randomUUID() + ".tar.gz";
        execChecked(target, "sh", "-c", "cd %s && tar czf %s .".formatted(remoteDecryptedDir, remoteTarball));
        pullAndRemove(target, remoteTarball, localDir);
    }

    private void pullAndRemove(String target, String remoteTarball, String localDir) {
        hostShell.pull(target, remoteTarball, Path.of(localDir + ARCHIVES_TARBALL));
        execChecked(target, "rm", "-f", remoteTarball);
    }

    /**
     * Imports the recipient private key into a gpg homedir on the host, piping the key material in over
     * stdin so it never touches an intermediate file or the container image.
     */
    private void importKey(String target, String gnupgHome, Path keyFile) {
        var result = hostShell.execWithStdin(target, keyFile,
                "gpg", "--homedir", gnupgHome, "--batch", "--yes", "--import", "-");
        if (result.exitCode() != 0) {
            throw new IllegalStateException("Importing key %s into %s failed (exit %d): %s%s"
                    .formatted(keyFile, target, result.exitCode(), result.stdout(), result.stderr()));
        }
    }

    /**
     * Decrypts a single archive in place on the host. gpg's exit code cannot be trusted
     * here: these archives are signed by a key the fixture keyring doesn't hold, so gpg reports
     * "Can't check signature: No public key" and exits non-zero even after writing a complete,
     * correctly decrypted output file. A wrong key/passphrase, by contrast, never writes the output
     * file at all. So success is judged by the output file existing and being non-empty
     * ({@code test -s}), not by gpg's exit status; a failed decrypt is logged at WARN with gpg's
     * stderr and leaves no (or an empty) file behind, keeping it out of the resulting tarball.
     */
    private void decryptOneOnHost(String target, String gnupgHome, String remoteFile, String passphrase, String decryptedDir) {
        var outFileName = remoteFile.substring(remoteFile.lastIndexOf('/') + 1).replaceFirst("\\.gpg$", "");
        var outPath = decryptedDir + "/" + outFileName;

        var decryptResult = hostShell.exec(target,
                "gpg", "--homedir", gnupgHome, "--batch", "--no-tty", "--pinentry-mode", "loopback",
                "--passphrase", passphrase, "--output", outPath, "--decrypt", remoteFile);
        var sizeCheck = hostShell.exec(target, "test", "-s", outPath);
        if (sizeCheck.exitCode() != 0) {
            log.warn("Decryption of {} on {} did not produce output (gpg exit {}): {}",
                    remoteFile, target, decryptResult.exitCode(), decryptResult.stderr());
            hostShell.exec(target, "rm", "-f", outPath);
        }
    }

    private ShellResult execChecked(String target, String... command) {
        var result = hostShell.exec(target, command);
        if (result.exitCode() != 0) {
            throw new IllegalStateException("%s in %s failed (exit %d): %s%s"
                    .formatted(List.of(command), target, result.exitCode(), result.stdout(), result.stderr()));
        }
        return result;
    }

    private boolean probePort(String host, int port) {
        try (var socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), PROBE_TIMEOUT_MS);
            log.debug("Probe {}:{} reachable", host, port);
            return true;
        } catch (IOException e) {
            log.warn("Probe {}:{} unreachable: {}", host, port, e.getMessage());
            return false;
        }
    }

    @Override
    protected String composeProjectName() {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " does not manage a compose stack");
    }

    @Override
    public ContainerMapping getContainerMapping(String service, int originalPort) {
        throw new UnsupportedOperationException("Use getContainerMapping(env, service, port); there is no compose stack");
    }

    @Override
    public Container.ExecResult execInContainer(String container, String... command) {
        throw new UnsupportedOperationException("Not supported on the native-host adapter; use the ops interfaces");
    }

    @Override
    public void restartService(String containerName) {
        throw new UnsupportedOperationException("Not supported on the native-host adapter");
    }

    @Override
    public void copyFilesToContainer(String containerName, String classpathResource, String targetPath) {
        throw new UnsupportedOperationException("Not supported on the native-host adapter");
    }

    @Override
    public void copyFileFromContainer(String containerName, String containerPath, String localPath) {
        throw new UnsupportedOperationException("Not supported on the native-host adapter");
    }
}
