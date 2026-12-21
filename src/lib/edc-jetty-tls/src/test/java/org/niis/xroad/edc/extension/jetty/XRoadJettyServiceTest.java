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
package org.niis.xroad.edc.extension.jetty;

import ee.ria.xroad.common.TestCertUtil;
import ee.ria.xroad.common.TestPortUtils;

import jakarta.servlet.Servlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.web.spi.configuration.ApiContext;
import org.eclipse.edc.web.spi.configuration.PortMapping;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.SecureRequestCustomizer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.net.ssl.HttpsURLConnection;

import java.io.IOException;
import java.net.ConnectException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.cert.X509Certificate;
import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.niis.xroad.edc.extension.jetty.ConnectorTlsTestSupport.keyStoreOf;

class XRoadJettyServiceTest {

    private static final int CONNECT_PROBE_TIMEOUT_MILLIS = 1000;
    private static final String DSP_PATH = "/api/dsp";
    private static final String MANAGEMENT_CONTEXT = "management";
    private static final String MANAGEMENT_PATH = "/api/management";

    private static final Monitor MONITOR = new Monitor() {
    };

    private static Optional<InetAddress> nonLoopbackAddress = Optional.empty();

    private XRoadJettyService jettyService;

    @BeforeAll
    static void probeNonLoopbackAddress() throws Exception {
        nonLoopbackAddress = findNonLoopbackTestAddress();
    }

    @AfterEach
    void tearDown() {
        if (jettyService != null) {
            jettyService.shutdown();
        }
    }

    @Test
    void aServletIsMountedAtThePortMappingsPathNotAtItsRegistrationAlias() throws Exception {
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("holder-service", port, "/served-path"));
        jettyService = new XRoadJettyService(MONITOR, registry);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        jettyService.registerServlet("holder-service", echoServlet("hello"));

        assertThat(get(port, "/served-path").body()).isEqualTo("hello");
        assertThat(get(port, "/holder-service").status()).isEqualTo(HttpServletResponse.SC_NOT_FOUND);
    }

    @Test
    void servletsRegisteredBeforeStartAnswerOnTheirOwnPortOnlyAndTheDspPathIsDecodedOnce() throws Exception {
        var dspPort = TestPortUtils.findRandomPort();
        var managementPort = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping(ApiContext.PROTOCOL, dspPort, DSP_PATH));
        registry.register(new PortMapping(MANAGEMENT_CONTEXT, managementPort, MANAGEMENT_PATH));
        jettyService = new XRoadJettyService(MONITOR, registry);
        disableSniHostCheck(jettyService);
        jettyService.registerServlet(ApiContext.PROTOCOL, pathInfoServlet());
        jettyService.registerServlet(MANAGEMENT_CONTEXT, echoServlet("management-ok"));
        jettyService.start();
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        var dspResponse = get(dspPort, "/api/dsp/DEV:COM:12%252B34/profile");
        assertThat(dspResponse.status()).isEqualTo(HttpServletResponse.SC_OK);
        assertThat(dspResponse.body()).isEqualTo("/DEV:COM:12%2B34/profile");
        assertThat(get(managementPort, MANAGEMENT_PATH).body()).isEqualTo("management-ok");
        assertThat(get(managementPort, "/api/dsp/DEV:COM:12%2B34/profile").status())
                .isEqualTo(HttpServletResponse.SC_NOT_FOUND);
        assertThat(get(dspPort, MANAGEMENT_PATH).status()).isEqualTo(HttpServletResponse.SC_NOT_FOUND);
    }

    @Test
    void registeringAServletUnderAnUnknownAliasFails() throws Exception {
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("known-alias", TestPortUtils.findRandomPort(), "/api"));
        jettyService = new XRoadJettyService(MONITOR, registry);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        assertThatThrownBy(() -> jettyService.registerServlet("unknown-alias", echoServlet("unreachable")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reloadRotatesTheCertificateServedByEveryConnectorWithoutRestart() throws Exception {
        var externalPort = TestPortUtils.findRandomPort();
        var internalStsPort = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("external", externalPort, "/api"));
        registry.register(new PortMapping("sts", internalStsPort, "/sts"));
        jettyService = new XRoadJettyService(MONITOR, registry);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));
        jettyService.registerServlet("external", echoServlet("external-ok"));
        jettyService.registerServlet("sts", echoServlet("sts-ok"));

        assertThat(servedCertificate(externalPort, "/api")).isEqualTo(TestCertUtil.getInternalKey().certChain[0]);
        assertThat(servedCertificate(internalStsPort, "/sts")).isEqualTo(TestCertUtil.getInternalKey().certChain[0]);

        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getOcspSigner()));

        assertThat(servedCertificate(externalPort, "/api")).isEqualTo(TestCertUtil.getOcspSigner().certChain[0]);
        assertThat(servedCertificate(internalStsPort, "/sts")).isEqualTo(TestCertUtil.getOcspSigner().certChain[0]);
        // still serving live traffic on both connectors post-reload, without a restart
        assertThat(get(externalPort, "/api").body()).isEqualTo("external-ok");
        assertThat(get(internalStsPort, "/sts").body()).isEqualTo("sts-ok");
    }

    @Test
    void aConnectorAddedAfterTheServerStartedCompletesATlsHandshake() throws Exception {
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("svc", port, "/api"));
        jettyService = new XRoadJettyService(MONITOR, registry);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.registerServlet("svc", echoServlet("ok"));

        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        assertThat(servedCertificate(port, "/api")).isEqualTo(TestCertUtil.getInternalKey().certChain[0]);
        assertThat(get(port, "/api").body()).isEqualTo("ok");
    }

    @Test
    void thePortRefusesConnectionsUntilMaterialArrives() throws Exception {
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("svc", port, "/api"));
        jettyService = new XRoadJettyService(MONITOR, registry);
        jettyService.start();
        jettyService.registerServlet("svc", echoServlet("ok"));

        assertThatThrownBy(() -> new Socket("localhost", port).close()).isInstanceOf(ConnectException.class);
    }

    @Test
    void materialAppliedAfterShutdownIsIgnored() throws Exception {
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("svc", port, "/api"));
        var stoppedService = new XRoadJettyService(MONITOR, registry);
        stoppedService.start();
        stoppedService.shutdown();
        stoppedService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));
        assertThatThrownBy(() -> new Socket("localhost", port).close()).isInstanceOf(ConnectException.class);
    }

    @Test
    void connectorCallbacksRegisteredBeforeMaterialArrivesApplyToTheLateConnectorsOnce() throws Exception {
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("first", TestPortUtils.findRandomPort(), "/first"));
        registry.register(new PortMapping("second", TestPortUtils.findRandomPort(), "/second"));
        var configured = new ConcurrentLinkedQueue<String>();
        jettyService = new XRoadJettyService(MONITOR, registry);
        jettyService.addConnectorConfigurationCallback(connector -> configured.add(connector.getName()));
        jettyService.start();
        assertThat(configured).isEmpty();

        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getOcspSigner()));

        assertThat(configured).containsExactlyInAnyOrder("first", "second");
    }

    @ParameterizedTest
    @MethodSource("participantSegmentMappings")
    void aParticipantPortPassesADoubleEncodedSegmentDecodedOnce(String alias, String basePath) throws Exception {
        var port = startPathInfoService(alias, basePath);

        var response = get(port, basePath + "/DEV:COM:12%252B34/profile");

        assertThat(response.status()).isEqualTo(HttpServletResponse.SC_OK);
        assertThat(response.body()).isEqualTo("/DEV:COM:12%2B34/profile");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/dsp/DEV:COM:12%2Fx/profile", "/api/dsp/%2e%2e/profile", "/api/dsp/DEV:COM:12%5Cx/profile"})
    void theDspPortStillRejectsOtherAmbiguousPathEncodings(String path) throws Exception {
        var dspPort = startPathInfoService(ApiContext.PROTOCOL, DSP_PATH);

        assertThat(get(dspPort, path).status()).isEqualTo(HttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    void aNonDspPortRejectsADoubleEncodedPathSegment() throws Exception {
        var otherPort = startPathInfoService(MANAGEMENT_CONTEXT, MANAGEMENT_PATH);

        assertThat(get(otherPort, "/api/management/DEV:COM:12%252B34/profile").status())
                .isEqualTo(HttpServletResponse.SC_BAD_REQUEST);
        assertThat(get(otherPort, "/api/management/DEV:COM:12%2B34/profile").status())
                .isEqualTo(HttpServletResponse.SC_OK);
    }

    @Test
    void theDefaultContextAcceptsOnLoopbackAndRefusesOnANonLoopbackAddress() throws Exception {
        var nonLoopback = requireNonLoopbackAddress();
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping(XRoadJettyService.DEFAULT_CONTEXT_NAME, port, "/api"));
        jettyService = new XRoadJettyService(MONITOR, registry);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.registerServlet(XRoadJettyService.DEFAULT_CONTEXT_NAME, echoServlet("default-ok"));
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        assertThat(get(port, "/api").body()).isEqualTo("default-ok");
        assertThatThrownBy(() -> new Socket(nonLoopback, port).close()).isInstanceOf(ConnectException.class);
    }

    @Test
    void aNamedContextWithAConfiguredHostBindsOnlyToThatAddress() throws Exception {
        var nonLoopback = requireNonLoopbackAddress();
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("named", port, "/api"));
        var configuredHost = nonLoopback.getHostAddress();
        jettyService = new XRoadJettyService(MONITOR, registry, contextName -> "named".equals(contextName) ? configuredHost : null);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.registerServlet("named", echoServlet("named-ok"));
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        assertThat(get(configuredHost, port, "/api").body()).isEqualTo("named-ok");
        assertThatThrownBy(() -> new Socket("127.0.0.1", port).close()).isInstanceOf(ConnectException.class);
    }

    @Test
    void aNamedContextWithoutAConfiguredHostBindsToEveryInterface() throws Exception {
        var nonLoopback = requireNonLoopbackAddress();
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("named", port, "/api"));
        jettyService = new XRoadJettyService(MONITOR, registry, contextName -> null);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.registerServlet("named", echoServlet("named-ok"));
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        assertThat(get(port, "/api").body()).isEqualTo("named-ok");
        assertThat(get(nonLoopback.getHostAddress(), port, "/api").body()).isEqualTo("named-ok");
    }

    @Test
    void aNamedContextWithABlankConfiguredHostBindsToEveryInterface() throws Exception {
        var nonLoopback = requireNonLoopbackAddress();
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping("named", port, "/api"));
        jettyService = new XRoadJettyService(MONITOR, registry, contextName -> " ");
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.registerServlet("named", echoServlet("named-ok"));
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        assertThat(get(port, "/api").body()).isEqualTo("named-ok");
        assertThat(get(nonLoopback.getHostAddress(), port, "/api").body()).isEqualTo("named-ok");
    }

    @Test
    void aHostSettingForTheDefaultContextHasNoEffect() throws Exception {
        var nonLoopback = requireNonLoopbackAddress();
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping(XRoadJettyService.DEFAULT_CONTEXT_NAME, port, "/api"));
        jettyService = new XRoadJettyService(MONITOR, registry, contextName -> nonLoopback.getHostAddress());
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.registerServlet(XRoadJettyService.DEFAULT_CONTEXT_NAME, echoServlet("default-ok"));
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));

        assertThat(get(port, "/api").body()).isEqualTo("default-ok");
        assertThatThrownBy(() -> new Socket(nonLoopback, port).close()).isInstanceOf(ConnectException.class);
    }

    private static InetAddress requireNonLoopbackAddress() {
        assumeTrue(nonLoopbackAddress.isPresent(), "no non-loopback address accepts local connections");
        return nonLoopbackAddress.get();
    }

    /**
     * The first IPv4 address of a non-loopback, up network interface on the test host that accepts local
     * connections, used to prove a connector refuses or accepts connections from outside loopback. Some
     * hosts (a sandboxed CI runner) have none, and others list addresses of stale bridges that refuse every
     * connection.
     */
    private static Optional<InetAddress> findNonLoopbackTestAddress() throws Exception {
        for (var networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                continue;
            }
            for (var address : Collections.list(networkInterface.getInetAddresses())) {
                if (address instanceof Inet4Address && !address.isLoopbackAddress()
                        && acceptsLocalConnections(address)) {
                    return Optional.of(address);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean acceptsLocalConnections(InetAddress address) {
        try (var server = new ServerSocket(0, 1, address); var client = new Socket()) {
            client.connect(new InetSocketAddress(address, server.getLocalPort()), CONNECT_PROBE_TIMEOUT_MILLIS);
            return true;
        } catch (IOException _) {
            return false;
        }
    }

    /**
     * The test certificates' subjects do not match "localhost", so Jetty's default SNI host check would
     * reject every request with HTTP 400 before it reaches a servlet. Production traffic dials the
     * public hostname the certificate actually carries, so this check is not something the production
     * connector configuration needs to touch — only the test setup does.
     */
    private static void disableSniHostCheck(XRoadJettyService service) {
        service.addConnectorConfigurationCallback(connector -> connector.getConnectionFactories().stream()
                .filter(HttpConnectionFactory.class::isInstance)
                .map(HttpConnectionFactory.class::cast)
                .map(factory -> factory.getHttpConfiguration().getCustomizer(SecureRequestCustomizer.class))
                .filter(Objects::nonNull)
                .forEach(customizer -> customizer.setSniHostCheck(false)));
    }

    private static Servlet echoServlet(String body) {
        return new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
                response.getWriter().write(body);
            }
        };
    }

    private static Stream<Arguments> participantSegmentMappings() {
        return Stream.of(
                argumentSet("dsp", ApiContext.PROTOCOL, DSP_PATH),
                argumentSet("credentials", "credentials", "/api/credentials"));
    }

    private int startPathInfoService(String alias, String basePath) throws Exception {
        var port = TestPortUtils.findRandomPort();
        var registry = new XRoadPortMappingRegistry();
        registry.register(new PortMapping(alias, port, basePath));
        jettyService = new XRoadJettyService(MONITOR, registry);
        disableSniHostCheck(jettyService);
        jettyService.start();
        jettyService.applyConnectorTlsMaterial(keyStoreOf(TestCertUtil.getInternalKey()));
        jettyService.registerServlet(alias, pathInfoServlet());
        return port;
    }

    private static Servlet pathInfoServlet() {
        return new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
                response.getWriter().write(request.getPathInfo());
            }
        };
    }

    private record Response(int status, String body) {
    }

    private static Response get(int port, String path) throws Exception {
        return get("localhost", port, path);
    }

    private static Response get(String host, int port, String path) throws Exception {
        var connection = openTrustingConnection(host, port, path);
        try {
            var status = connection.getResponseCode();
            var stream = status < HttpServletResponse.SC_BAD_REQUEST ? connection.getInputStream() : connection.getErrorStream();
            var body = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            return new Response(status, body);
        } finally {
            connection.disconnect();
        }
    }

    private static X509Certificate servedCertificate(int port, String path) throws Exception {
        var connection = openTrustingConnection("localhost", port, path);
        try {
            connection.connect();
            return (X509Certificate) connection.getServerCertificates()[0];
        } finally {
            connection.disconnect();
        }
    }

    private static HttpsURLConnection openTrustingConnection(String host, int port, String path) throws Exception {
        var url = URI.create("https://" + host + ":" + port + path).toURL();
        var connection = (HttpsURLConnection) url.openConnection();
        connection.setSSLSocketFactory(ConnectorTlsTestSupport.trustAllTlsContext().getSocketFactory());
        connection.setHostnameVerifier((hostname, session) -> true);
        return connection;
    }
}
