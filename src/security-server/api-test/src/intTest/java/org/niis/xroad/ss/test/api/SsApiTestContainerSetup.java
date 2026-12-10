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
package org.niis.xroad.ss.test.api;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.test.apitest.core.config.ApiTestCoreProperties;
import org.niis.xroad.test.apitest.core.container.BaseComposeSetup;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.utility.MountableFile;

import java.io.File;
import java.io.FileInputStream;
import java.util.Properties;

import static org.testcontainers.containers.wait.strategy.Wait.forHealthcheck;
import static org.testcontainers.containers.wait.strategy.Wait.forListeningPort;
import static org.testcontainers.containers.wait.strategy.Wait.forLogMessage;

@Slf4j
@SuppressWarnings("checkstyle:magicnumber")
public class SsApiTestContainerSetup extends BaseComposeSetup {

    private static final String JETTY_STARTED_LOG_PATTERN = ".*Started X-Road Jetty Service.*\\n";

    public static final String SIGNER = "signer";
    public static final String CONFIGURATION_CLIENT = "configuration-client";
    public static final String PROXY = "proxy";
    public static final String MONITOR = "monitor";
    public static final String AUXILIARY_SERVICE = "auxiliary-service";
    public static final String TESTCA = "testca";
    public static final String DB_SERVERCONF = "db-serverconf";
    public static final String DB_MESSAGELOG = "db-messagelog";
    public static final String DB_DS_ISSUER_SERVICE = "db-ds-issuer-service";
    public static final String DB_DS_IDENTITY_HUB = "db-ds-identity-hub";
    public static final String DB_CENTERUI_STUB = "db-centerui-stub";
    public static final String OP_MONITOR = "op-monitor";
    public static final String NGINX = "nginx";
    public static final String OPENBAO = "openbao";
    public static final String UI = "ui";
    public static final String DS_CONTROL_PLANE = "ds-control-plane";
    public static final String DS_IDENTITY_HUB = "ds-identity-hub";
    public static final String DS_ISSUER_SERVICE = "ds-issuer-service";
    public static final String DS_GATEWAY = "ds-gateway";

    private static final String COMPOSE_SS_FILE = "compose.main.yaml";
    private static final String COMPOSE_API_FILE = "compose.api.yaml";
    private static final String COMPOSE_API_DS_FILE = "compose.api.ds.yaml";
    private static final String ENV_FILE = ".env";
    private static final String OPENBAO_TOKEN_KEY = "XROAD_SECRET_STORE_TOKEN";
    private static final String CENTERUI_STUB_DB_PASSWORD_KEY = "CENTERUI_STUB_DB_PASSWORD";

    public SsApiTestContainerSetup(ApiTestCoreProperties coreProperties) {
        super(coreProperties);
    }

    @Override
    protected String composeProjectName() {
        return "ss-api-";
    }

    @Override
    public ComposeContainer initEnv() {
        return new ComposeContainer(composeProjectName(),
                new File(coreProperties.resourceDir() + COMPOSE_SS_FILE),
                new File(coreProperties.resourceDir() + COMPOSE_API_FILE),
                new File(coreProperties.resourceDir() + COMPOSE_API_DS_FILE))
                .withExposedService(PROXY, Port.PROXY_HTTP, forListeningPort())
                .withExposedService(PROXY, Port.PROXY_HEALTHCHECK, forListeningPort())
                .withExposedService(SIGNER, Port.QUARKUS_HEALTH, forListeningPort())
                .withExposedService(CONFIGURATION_CLIENT, Port.QUARKUS_HEALTH, forListeningPort())
                .withExposedService(OP_MONITOR, Port.QUARKUS_HEALTH, forListeningPort())
                .withExposedService(AUXILIARY_SERVICE, Port.QUARKUS_HEALTH, forListeningPort())
                .withExposedService(UI, Port.UI, forListeningPort())
                .withExposedService(DB_SERVERCONF, Port.DB, forListeningPort())
                .withExposedService(DB_MESSAGELOG, Port.DB, forListeningPort())
                // .forPorts(...) scopes the liveness check to this port alone: with no explicit ports,
                // HostPortWaitStrategy checks every port this service exposes, including the statuslist
                // one below, which the next wait strategy deliberately does not gate stack start on.
                .withExposedService(DS_ISSUER_SERVICE, Port.QUARKUS_HEALTH,
                        forListeningPort().forPorts(Port.QUARKUS_HEALTH))
                // Not forListeningPort(): the statuslist HTTPS connector stays closed until onPostStart's
                // seeder stores the connector TLS certificate, which runs after this wait would need to pass.
                .withExposedService(DS_ISSUER_SERVICE, Port.STATUSLIST,
                        forLogMessage(JETTY_STARTED_LOG_PATTERN, 1))
                .withExposedService(DS_ISSUER_SERVICE, Port.DS_ISSUER_SERVICE_DID,
                        forLogMessage(JETTY_STARTED_LOG_PATTERN, 1))
                .withExposedService(DB_CENTERUI_STUB, Port.DB, forListeningPort())
                .withExposedService(DB_DS_IDENTITY_HUB, Port.DB, forListeningPort())
                .withExposedService(TESTCA, Port.TEST_CA, forListeningPort())
                .withExposedService(OPENBAO, Port.OPENBAO, forHealthcheck())
                .withExposedService(DS_IDENTITY_HUB, Port.DS_RPC, forListeningPort().forPorts(Port.DS_RPC))
                .withExposedService(DS_ISSUER_SERVICE, Port.DS_RPC, forListeningPort().forPorts(Port.DS_RPC))
                .withLogConsumer(UI, createLogConsumer(UI))
                .withLogConsumer(PROXY, createLogConsumer(PROXY))
                .withLogConsumer(SIGNER, createLogConsumer(SIGNER))
                .withLogConsumer(CONFIGURATION_CLIENT, createLogConsumer(CONFIGURATION_CLIENT))
                .withLogConsumer(MONITOR, createLogConsumer(MONITOR))
                .withLogConsumer(AUXILIARY_SERVICE, createLogConsumer(AUXILIARY_SERVICE))
                .withLogConsumer(OP_MONITOR, createLogConsumer(OP_MONITOR))
                .withLogConsumer(OPENBAO, createLogConsumer(OPENBAO))
                .withLogConsumer(NGINX, createLogConsumer(NGINX))
                .withLogConsumer(TESTCA, createLogConsumer(TESTCA))
                .withLogConsumer(DS_CONTROL_PLANE, createLogConsumer(DS_CONTROL_PLANE))
                .withLogConsumer(DS_IDENTITY_HUB, createLogConsumer(DS_IDENTITY_HUB))
                .withLogConsumer(DS_ISSUER_SERVICE, createLogConsumer(DS_ISSUER_SERVICE))
                .withLogConsumer(DS_GATEWAY, createLogConsumer(DS_GATEWAY));
    }

    @Override
    protected void onPostStart() {
        var nginxFiles = MountableFile.forClasspathResource("nginx-container-files/var/lib");
        env.getContainerByServiceName(NGINX).orElseThrow()
                .copyFileToContainer(nginxFiles, "/var/lib");
        execInContainer(AUXILIARY_SERVICE, "/etc/xroad/backup-keys/init_backup_encryption.sh");
    }

    /**
     * Stops the named service container. The container is not removed and can be restarted via {@link #startService}.
     */
    public void stopService(String serviceName) {
        var container = env.getContainerByServiceName(serviceName).orElseThrow(
                () -> new IllegalStateException("Container not found: " + serviceName));
        var containerId = container.getContainerId();
        log.info("Stopping service container: {} ({})", serviceName, containerId);
        container.getDockerClient().stopContainerCmd(containerId).exec();
        log.info("Service container stopped: {}", serviceName);
    }

    /**
     * Returns everything the named service container has written to stdout and stderr, including output from
     * before its restarts.
     */
    public String containerLogs(String serviceName) {
        return env.getContainerByServiceName(serviceName).orElseThrow(
                () -> new IllegalStateException("Container not found: " + serviceName)).getLogs();
    }

    /**
     * Returns the dev OpenBao token the stack's services were started with, read from the generated
     * {@code .env} resource {@code intTestComposeEnv} populates the compose stack from.
     */
    public String openBaoDevToken() {
        return envValue(OPENBAO_TOKEN_KEY);
    }

    /**
     * Returns the stub Central Server database's superuser password, read from the same generated
     * {@code .env} resource the compose file takes it from.
     */
    public String centeruiStubDbPassword() {
        return envValue(CENTERUI_STUB_DB_PASSWORD_KEY);
    }

    @SneakyThrows
    private String envValue(String key) {
        var envFile = new File(coreProperties.resourceDir() + ENV_FILE);
        var envProperties = new Properties();
        try (var in = new FileInputStream(envFile)) {
            envProperties.load(in);
        }
        var value = envProperties.getProperty(key);
        if (value == null) {
            throw new IllegalStateException(key + " not found in " + envFile);
        }
        return value;
    }

    /**
     * Starts a previously stopped service container.
     */
    public void startService(String serviceName) {
        var container = env.getContainerByServiceName(serviceName).orElseThrow(
                () -> new IllegalStateException("Container not found: " + serviceName));
        var containerId = container.getContainerId();
        log.info("Starting service container: {} ({})", serviceName, containerId);
        container.getDockerClient().startContainerCmd(containerId).exec();
        log.info("Service container started: {}", serviceName);
    }

}
