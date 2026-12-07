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
package org.niis.xroad.e2e.container;

import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.model.ContainerNetwork;
import com.github.dockerjava.api.model.Frame;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.test.apitest.core.config.ApiTestCoreProperties;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.ComposeContainer;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;
import static org.niis.xroad.common.vault.VaultClient.MLOG_ARCHIVAL_PGP_PUBLIC_KEYS_PATH;
import static org.testcontainers.containers.wait.strategy.Wait.forListeningPort;

/**
 * A single Security Server compose stack (ss0 or ss1), including the DSP control-plane/identity-hub
 * containers, connected to the shared {@code xroad-network} so it can reach the other SS stack and
 * the aux stack's Central Server.
 */
@Slf4j
@SuppressWarnings("checkstyle:magicnumber")
public class SsStackSetup extends AbstractSsStack {

    public static final String UI = "ui";
    public static final String PROXY = "proxy";
    public static final String SIGNER = "signer";
    public static final String CONFIGURATION_CLIENT = "configuration-client";
    public static final String SOFTTOKEN_SIGNER = "softtoken-signer";
    public static final String OPENBAO = "openbao";
    public static final String AUX_SERVICE = "auxiliary-service";
    public static final String MESSAGE_LOG_CLI = "message-log-cli";
    public static final String MONITOR = "monitor";
    public static final String OP_MONITOR_SERVICE = "op-monitor";
    public static final String DB_MESSAGELOG = "db-messagelog";
    public static final String DB_SERVERCONF = "db-serverconf";
    public static final String DB_DS_CONTROL_PLANE = "db-ds-control-plane";
    public static final String DS_CONTROL_PLANE = "ds-control-plane";
    public static final String DS_IDENTITY_HUB = "ds-identity-hub";
    /** Not a compose service of this stack: a service-key token for {@code E2eEnvironment}'s test CA env. */
    public static final String CA = "ca";
    public static final String DS_GATEWAY = "ds-gateway";
    /** Compose overlay that gives the identity hub a short status list cache and credential check period. */
    public static final String COMPOSE_HUB_SHORT_STATUS_TIMINGS_FILE = "compose.ss-hub-short-status-timings.e2e.yaml";

    private static final String COMPOSE_SS_FILE = "compose.main.yaml";
    private static final String COMPOSE_SS_E2E_FILE = "compose.e2e.yaml";
    private static final String COMPOSE_SS_E2E_DS_FILE = "compose.e2e.ds.yaml";
    private static final String COMPOSE_SS_MSGLOG_CLI = "compose.ss-msglog.e2e.yaml";
    private static final String XROAD_NETWORK = "xroad-network";
    private static final String COUNTRY_PROFILE_ENV = "COUNTRY_PROFILE";
    private static final Duration LOG_READ_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration RECREATE_WAIT_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration RECREATE_PROCESS_TIMEOUT = RECREATE_WAIT_TIMEOUT.plus(Duration.ofMinutes(1));

    private final String name;
    private final Set<Feature> features;
    private List<File> composeFiles;
    private Map<String, String> composeVariables;

    public SsStackSetup(ApiTestCoreProperties coreProperties, String name, Set<Feature> features) {
        super(coreProperties);
        this.name = name;
        this.features = features;
    }

    @Override
    protected String composeProjectName() {
        return name + "-";
    }

    @Override
    protected ComposeContainer initEnv() {
        composeFiles = new ArrayList<>(List.of(
                composeFile(COMPOSE_SS_FILE),
                composeFile(COMPOSE_SS_E2E_FILE),
                composeFile(COMPOSE_SS_MSGLOG_CLI),
                composeFile(COMPOSE_SS_E2E_DS_FILE)));
        features.forEach(f -> composeFiles.add(composeFile(f.composeFile)));

        composeVariables = new LinkedHashMap<>();
        composeVariables.put("ENV_PREFIX", composeProjectName());
        composeVariables.put("DSP_PARTICIPANT_ID", "xrd-" + name);
        composeVariables.put("SS_ADDRESS", "xrd-" + name);
        if (features.contains(Feature.COUNTRY_PROFILE)) {
            composeVariables.put(COUNTRY_PROFILE_ENV, E2eEnvSetup.SS0_COUNTRY_PROFILE);
        }

        var env = new ComposeContainer(composeProjectName(), composeFiles)
                .withExposedService(PROXY, Port.PROXY, forListeningPort())
                .withExposedService(PROXY, Port.PROXY_TLS, forListeningPort())
                .withExposedService(PROXY, Port.PROXY_HEALTHCHECK, forListeningPort())
                .withExposedService(UI, Port.UI, forListeningPort())
                .withExposedService(DS_IDENTITY_HUB, Port.IDENTITY_HUB_DID, NO_WAIT)
                .withLogConsumer(DB_MESSAGELOG, createLogConsumer(name, DB_MESSAGELOG))
                .withLogConsumer(UI, createLogConsumer(name, UI))
                .withLogConsumer(PROXY, createLogConsumer(name, PROXY))
                .withLogConsumer(CONFIGURATION_CLIENT, createLogConsumer(name, CONFIGURATION_CLIENT))
                .withLogConsumer(SIGNER, createLogConsumer(name, SIGNER))
                .withLogConsumer(OPENBAO, createLogConsumer(name, OPENBAO))
                .withLogConsumer(AUX_SERVICE, createLogConsumer(name, AUX_SERVICE))
                .withLogConsumer(MESSAGE_LOG_CLI, createLogConsumer(name, MESSAGE_LOG_CLI))
                .withLogConsumer(MONITOR, createLogConsumer(name, MONITOR))
                .withLogConsumer(DS_IDENTITY_HUB, createLogConsumer(name, DS_IDENTITY_HUB))
                .withLogConsumer(DS_CONTROL_PLANE, createLogConsumer(name, DS_CONTROL_PLANE))
                .withLogConsumer(DS_GATEWAY, createLogConsumer(name, DS_GATEWAY));

        composeVariables.forEach(env::withEnv);
        if (features.contains(Feature.SOFTTOKEN_SIGNER)) {
            env.withLogConsumer(SOFTTOKEN_SIGNER, createLogConsumer(name, SOFTTOKEN_SIGNER));
        }
        if (features.contains(Feature.OP_MONITOR)) {
            env.withLogConsumer(OP_MONITOR_SERVICE, createLogConsumer(name, OP_MONITOR_SERVICE));
        }
        return env;
    }

    @Override
    protected void onPostStart() {
        var services = new ArrayList<>(List.of(UI, PROXY, CONFIGURATION_CLIENT, SIGNER));
        if (features.contains(Feature.SOFTTOKEN_SIGNER)) {
            services.add(SOFTTOKEN_SIGNER);
        }
        connectToExternalNetwork(services);

        if (features.contains(Feature.MESSAGE_LOG_ENCRYPTION)) {
            importPublicKeysToBao();
        }
    }

    @Override
    public void awaitProxyReadiness() {
        var mapping = getContainerMapping(PROXY, Port.PROXY_HEALTHCHECK);
        var readinessUrl = "http://%s:%d/q/health/ready".formatted(mapping.host(), mapping.port());
        log.info("Waiting for {} proxy readiness at {}", name, readinessUrl);

        await()
                .atMost(Duration.ofMinutes(5))
                .pollInterval(Duration.ofSeconds(5))
                .ignoreExceptions()
                .until(() -> {
                    var json = given().get(readinessUrl).jsonPath();
                    var overall = json.getString("status");
                    var authKeyOcsp = json.getString(
                            "checks.find { it.name == 'PROXY_AUTH_KEY_OCSP_READINESS_CHECK' }.data.status");
                    log.info("{} proxy readiness: status={}, authKeyOcsp={}", name, overall, authKeyOcsp);
                    return "UP".equals(overall) && "OK".equals(authKeyOcsp);
                });
    }

    /** The lines the container has written to its output so far, including those of earlier runs of the container. */
    @SneakyThrows
    Stream<String> containerLogLines(String service) {
        var container = env.getContainerByServiceName(service)
                .orElseThrow(() -> new IllegalStateException("Container not found: " + service));
        var output = new StringBuilder();
        var completed = container.getDockerClient().logContainerCmd(container.getContainerId())
                .withStdOut(true)
                .withStdErr(true)
                .exec(new ResultCallback.Adapter<Frame>() {
                    @Override
                    public void onNext(Frame frame) {
                        output.append(new String(frame.getPayload(), StandardCharsets.UTF_8));
                    }
                })
                .awaitCompletion(LOG_READ_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        if (!completed) {
            throw new IllegalStateException("Reading the log of %s did not finish in %s".formatted(service, LOG_READ_TIMEOUT));
        }
        return output.toString().lines();
    }

    /** Docker's latest healthcheck results of the container, oldest first, each as its exit code and output. */
    String dockerHealthLog(String service) {
        var container = env.getContainerByServiceName(service)
                .orElseThrow(() -> new IllegalStateException("Container not found: " + service));
        var health = container.getDockerClient().inspectContainerCmd(container.getContainerId()).exec()
                .getState().getHealth();
        if (health == null || health.getLog() == null) {
            return "no healthcheck results";
        }
        return health.getLog().stream()
                .map(entry -> "exit=%d %s".formatted(entry.getExitCodeLong(), entry.getOutput().strip()))
                .collect(Collectors.joining("; "));
    }

    /**
     * Recreates the service's container from the stack's compose files plus {@code extraComposeFiles}, and returns
     * once the new container is healthy. The new container may get an environment that differs from the old one,
     * which {@link #restartService(String)} cannot do. A recreate with no extra files takes every setting from the
     * stack's own files. Fails when the {@code docker compose} process does not finish in time.
     *
     * <p>Afterwards Testcontainers' lookup by service name still returns the replaced container, so no lookup-based
     * helper may be used for that service.
     */
    @SneakyThrows
    public void recreateService(String service, List<String> extraComposeFiles) {
        var project = composeProject();
        var command = new ArrayList<>(List.of("docker", "compose", "-p", project));
        composeFiles.forEach(file -> command.addAll(List.of("-f", file.getAbsolutePath())));
        extraComposeFiles.forEach(file -> command.addAll(List.of("-f", composeFile(file).getAbsolutePath())));
        command.addAll(List.of("up", "-d", "--no-deps", "--force-recreate", "--pull", "never",
                "--wait", "--wait-timeout", String.valueOf(RECREATE_WAIT_TIMEOUT.toSeconds()), service));
        var outputFile = Files.createTempFile("compose-recreate-" + service, ".log");
        try {
            var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(outputFile.toFile());
            process.environment().putAll(composeVariables);
            process.environment().put("DOCKER_HOST",
                    DockerClientFactory.instance().getTransportConfig().getDockerHost().toString());
            log.info("Recreating {} service {} with extra compose files {}", name, service, extraComposeFiles);
            var started = process.start();
            if (!started.waitFor(RECREATE_PROCESS_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) {
                started.destroyForcibly();
                throw new IllegalStateException("docker compose up for %s did not finish in %s and was destroyed: %s"
                        .formatted(service, RECREATE_PROCESS_TIMEOUT, Files.readString(outputFile)));
            }
            if (started.exitValue() != 0) {
                throw new IllegalStateException("docker compose up for %s failed: %s"
                        .formatted(service, Files.readString(outputFile)));
            }
        } finally {
            Files.deleteIfExists(outputFile);
        }
        followLogs(service, runningContainerId(project, service));
    }

    /**
     * Testcontainers appends a random suffix to {@code composeProjectName()}, so the project is read from the label of
     * a container that is never recreated.
     */
    private String composeProject() {
        var proxy = env.getContainerByServiceName(PROXY)
                .orElseThrow(() -> new IllegalStateException("Container not found: " + PROXY));
        return proxy.getDockerClient().inspectContainerCmd(proxy.getContainerId()).exec()
                .getConfig().getLabels().get(COMPOSE_PROJECT_LABEL);
    }

    private static String runningContainerId(String project, String service) {
        var containers = DockerClientFactory.lazyClient().listContainersCmd()
                .withLabelFilter(Map.of(COMPOSE_PROJECT_LABEL, project, COMPOSE_SERVICE_LABEL, service))
                .withStatusFilter(List.of("running"))
                .exec();
        if (containers.size() != 1) {
            throw new IllegalStateException("Expected one running container of %s service %s, found %d"
                    .formatted(project, service, containers.size()));
        }
        return containers.getFirst().getId();
    }

    private void connectToExternalNetwork(List<String> serviceNames) {
        for (String serviceName : serviceNames) {
            var containerState = env.getContainerByServiceName(serviceName).orElseThrow();
            var dockerClient = containerState.getDockerClient();

            String networkId = dockerClient.listNetworksCmd().exec().stream()
                    .filter(n -> XROAD_NETWORK.equals(n.getName()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Could not find external network '%s'".formatted(XROAD_NETWORK)))
                    .getId();

            // The xrd-{name} registered-address alias lives on the ds-gateway service
            // (compose.e2e.ds.yaml), which fans the address's ports out per backend.
            var aliases = new ArrayList<String>();
            aliases.add("%s-%s".formatted(name, serviceName));

            dockerClient.connectToNetworkCmd()
                    .withContainerId(containerState.getContainerId())
                    .withNetworkId(networkId)
                    .withContainerNetwork(new ContainerNetwork().withAliases(aliases.toArray(String[]::new)))
                    .exec();
        }
    }

    @SneakyThrows
    private void importPublicKeysToBao() {
        var container = env.getContainerByServiceName(OPENBAO).orElseThrow();
        container.execInContainer("bao", "write", "xrd-secret/" + MLOG_ARCHIVAL_PGP_PUBLIC_KEYS_PATH,
                "payload=@/gpg-keys/public-keys.asc");
    }

    /**
     * Exposed ports on an SS stack's containers.
     */
    public static final class Port {
        public static final int UI = 4000;
        public static final int PROXY = 8080;
        /** The client proxy's HTTPS port. */
        public static final int PROXY_TLS = 8443;
        public static final int PROXY_HEALTHCHECK = 5588;
        /** The identity hub's HTTPS DID-resolution port. */
        public static final int IDENTITY_HUB_DID = 7183;
        /** Test CA's cert-issuance/serving port (the {@code ca-api} service port in the k8s fixtures chart). */
        public static final int CA_API = 8888;

        private Port() {
        }
    }

    /**
     * Optional service combinations layered onto the base SS compose files via an extra compose file each.
     */
    enum Feature {
        HSM("compose.ss-hsm.e2e.yaml"),
        BATCH_SIGNATURES("compose.ss-batch-signature-enabled.e2e.yaml"),
        SOFTTOKEN_SIGNER("compose.ss-softtoken-signer-enabled.e2e.yaml"),
        MESSAGE_LOG_ENCRYPTION("compose.ss-msglog-encryption.e2e.yaml"),
        OP_MONITOR("compose.ss-opmonitor.e2e.yaml"),
        AGREEMENT_TOKEN_KEY_PRUNING("compose.ss-agreement-token-key-pruning.e2e.yaml"),
        COUNTRY_PROFILE("compose.ss-country-profile.e2e.yaml"),
        ISSUER_OUTAGE("compose.ss-issuer-outage.e2e.yaml");

        private final String composeFile;

        Feature(String composeFile) {
            this.composeFile = composeFile;
        }
    }
}
