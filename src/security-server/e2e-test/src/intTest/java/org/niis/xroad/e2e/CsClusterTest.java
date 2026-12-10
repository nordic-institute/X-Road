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

import io.restassured.http.Method;
import io.restassured.path.json.JsonPath;
import org.assertj.core.api.SoftAssertions;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.niis.xroad.e2e.AdminApi.AdminSession;
import org.niis.xroad.e2e.capability.Capability;
import org.niis.xroad.e2e.container.SsStackSetup;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.net.HttpURLConnection.HTTP_CREATED;
import static java.net.HttpURLConnection.HTTP_NOT_FOUND;
import static java.net.HttpURLConnection.HTTP_NO_CONTENT;
import static java.net.HttpURLConnection.HTTP_OK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.e2e.AdminApi.authed;
import static org.niis.xroad.e2e.AdminApi.login;
import static org.niis.xroad.e2e.AdminApi.sendJson;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Central Server cluster checks: every node reports the same cluster state, and a node that drifts fails the
 * run. The checks run against the admin port and the global configuration port of every node, with the node
 * addresses taken from the high-availability cluster status API. The class needs the {@code CS_CLUSTER}
 * capability, which a native-host environment declares for a cluster; a cluster that reports fewer than two
 * nodes fails the run.
 *
 * <p>The checks cover the node list, the INTERNAL configuration anchor, the propagation of a member class to
 * the generated shared parameters of a second node, and the Issuer Service identity. The member class check
 * removes the class it added, also when the poll times out.
 *
 * <p>Runs before every class that changes Central Server state for good: the status list rollover test removes
 * the trusted issuer.
 */
@Tag("cs-cluster")
@RequiresCapability(Capability.CS_CLUSTER)
@DisplayName("CS cluster - every node reports the same cluster state")
@Order(40)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CsClusterTest extends E2eTest {

    private static final String API = "/api/v1";
    private static final String INTERNAL_ANCHOR = API + "/configuration-sources/INTERNAL/anchor";
    private static final String MEMBER_CLASSES = API + "/member-classes";
    private static final String STATUS_OK = "OK";
    private static final String NODES_KNOWN = "the cluster nodes are known and logged in";
    private static final String NODE_NAME = "node_name";
    private static final String NODE_ADDRESS = "node_address";
    private static final String INTERNAL_CONF = "/internalconf";
    private static final int MEMBER_CLASS_CODE_SUFFIX_LENGTH = 8;

    /** The globalconf generator runs every 60 s on each node, so one cycle plus a margin. */
    private static final Duration SHARED_PARAMETERS_TIMEOUT = Duration.ofSeconds(150);
    private static final Duration SHARED_PARAMETERS_POLL_INTERVAL = Duration.ofSeconds(5);

    private static final Pattern ANCHOR_DOWNLOAD_HOST = Pattern.compile(
            "<(?:\\w+:)?downloadURL>\\s*https?://([^/<\\s]+)/internalconf\\s*</(?:\\w+:)?downloadURL>");
    private static final Pattern SHARED_PARAMETERS_LOCATION = Pattern.compile(
            "(?s)Content-identifier: SHARED-PARAMETERS.*?Content-location: (\\S+)");

    /** Issuer Service fields that must be equal on every node. {@code run_in_progress} is per node and left out. */
    private static final List<String> IDENTITY_FIELDS = List.of(
            "host", "host_set", "did_to_bind", "bound", "bound_did", "certificate_ready", "status");

    private static List<ClusterNode> cluster;

    private record ClusterNode(String address, String adminUrl, AdminSession session) {

        String globalconfUrl() {
            return "http://" + address;
        }
    }

    @BeforeAll
    static void clusterNodesAreKnownAndLoggedIn(E2eEnvironment env) {
        cluster = clusterNodes(env);
    }

    @Test
    @Order(1)
    @DisplayName("every node reports the same node list and all nodes OK")
    void everyNodeReportsTheSameNodeList() {
        var nodes = given(NODES_KNOWN, () -> cluster);

        then("every node reports the same node list, and all nodes are OK", () -> {
            var expected = nodeList(CentralServerApi.haClusterStatus(nodes.getFirst().adminUrl(),
                    nodes.getFirst().session()));
            SoftAssertions.assertSoftly(soft -> nodes.forEach(node -> {
                var status = CentralServerApi.haClusterStatus(node.adminUrl(), node.session());
                soft.assertThat(nodeList(status)).as("node list reported by %s", node.address()).isEqualTo(expected);
                soft.assertThat(status.getBoolean("all_nodes_ok")).as("all_nodes_ok reported by %s", node.address())
                        .isTrue();
                soft.assertThat(status.getList("nodes.status")).as("node statuses reported by %s", node.address())
                        .containsOnly(STATUS_OK);
            }));
        });
    }

    @Test
    @Order(2)
    @DisplayName("the INTERNAL anchor is equal on every node and lists every node")
    void everyNodeHoldsTheSameInternalAnchor() {
        var nodes = given(NODES_KNOWN, () -> cluster);

        var hashes = when("the INTERNAL anchor hash is read from every node", () -> nodes.stream()
                .collect(Collectors.toMap(ClusterNode::address, CsClusterTest::internalAnchorHash,
                        (first, _) -> first, LinkedHashMap::new)));
        then("the anchor hash is equal on every node", () ->
                assertThat(hashes.values().stream().distinct().toList())
                        .as("INTERNAL anchor hash per node: %s", hashes)
                        .hasSize(1));
        and("the anchor downloaded from every node lists every node", () -> {
            var addresses = nodes.stream().map(ClusterNode::address).toList();
            SoftAssertions.assertSoftly(soft -> nodes.forEach(node ->
                    soft.assertThat(anchorDownloadHosts(node))
                            .as("hosts in the INTERNAL anchor downloaded from %s", node.address())
                            .containsAll(addresses)));
        });
    }

    @Test
    @Order(3)
    @DisplayName("a member class added through node 1 reaches the shared parameters of node 2")
    void memberClassReachesTheSecondNode() {
        var nodes = given(NODES_KNOWN, () -> cluster);
        var first = nodes.getFirst();
        var second = nodes.get(1);
        var code = "E2E" + UUID.randomUUID().toString().replace("-", "").substring(0, MEMBER_CLASS_CODE_SUFFIX_LENGTH);

        when("member class %s is added through node %s".formatted(code, first.address()), () ->
                sendJson(first.session(), Method.POST, first.adminUrl() + MEMBER_CLASSES,
                        """
                                {
                                  "code": "%s",
                                  "description": "cluster check"
                                }
                                """.formatted(code),
                        HTTP_CREATED, "add member class " + code));
        try {
            then("the member class appears in the shared parameters generated by node " + second.address(), () ->
                    Awaitility.await()
                            .alias("member class %s in the shared parameters of %s".formatted(code, second.address()))
                            .atMost(SHARED_PARAMETERS_TIMEOUT)
                            .pollInterval(SHARED_PARAMETERS_POLL_INTERVAL)
                            .ignoreExceptions()
                            .until(() -> sharedParameters(second).contains(">" + code + "<")));
        } finally {
            removeMemberClass(first, code);
        }
    }

    @Test
    @Order(4)
    @DisplayName("every node reports the same Issuer Service identity and can sign")
    void everyNodeReportsTheSameIssuerServiceIdentity() {
        var nodes = given(NODES_KNOWN, () -> cluster);

        var states = when("the Issuer Service state is read from every node", () -> nodes.stream()
                .collect(Collectors.toMap(ClusterNode::address,
                        node -> CentralServerApi.issuerServiceState(node.adminUrl(), node.session()),
                        (first, _) -> first, LinkedHashMap::new)));
        var reference = nodes.getFirst().address();
        then("the identity fields are equal on every node", () ->
                SoftAssertions.assertSoftly(soft -> IDENTITY_FIELDS.forEach(field -> nodes.forEach(node ->
                        soft.assertThat(field(states.get(node.address()), field))
                                .as("Issuer Service field %s on %s, compared with %s", field, node.address(), reference)
                                .isEqualTo(field(states.get(reference), field))))));
        and("every node can sign", () ->
                SoftAssertions.assertSoftly(soft -> nodes.forEach(node ->
                        soft.assertThat(states.get(node.address()).getBoolean("can_sign"))
                                .as("can_sign on %s (cause: %s)", node.address(),
                                        states.get(node.address()).getString("can_sign_cause"))
                                .isTrue())));
        and("the Issuer Service host is not the name or the address of any node", () -> {
            var host = states.get(reference).getString("host");
            assertThat(host).as("Issuer Service host").isNotBlank();
            assertThat(nodeNamesAndAddresses(nodes))
                    .as("node names and addresses, none of which may be the Issuer Service host")
                    .doesNotContain(host.toLowerCase(Locale.ROOT));
        });
    }

    private static List<ClusterNode> clusterNodes(E2eEnvironment env) {
        var addresses = CentralServerApi.clusterNodeAddresses(env);
        assertThat(addresses).as("cluster node addresses").doesNotHaveDuplicates();
        return addresses.stream()
                .map(address -> {
                    var adminUrl = "https://%s:%d".formatted(address, SsStackSetup.Port.UI);
                    return new ClusterNode(address, adminUrl, login(adminUrl));
                })
                .toList();
    }

    private static Set<String> nodeList(JsonPath status) {
        List<Map<String, String>> nodes = status.getList("nodes");
        return nodes.stream()
                .map(node -> node.get(NODE_NAME) + " @ " + node.get(NODE_ADDRESS))
                .collect(Collectors.toSet());
    }

    private static Set<String> nodeNamesAndAddresses(List<ClusterNode> nodes) {
        var status = CentralServerApi.haClusterStatus(nodes.getFirst().adminUrl(), nodes.getFirst().session());
        var values = new ArrayList<String>(status.getList("nodes." + NODE_NAME));
        values.addAll(status.getList("nodes." + NODE_ADDRESS));
        return values.stream().map(value -> value.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    }

    private static Object field(JsonPath state, String field) {
        return state.get(field);
    }

    private static String internalAnchorHash(ClusterNode node) {
        var response = authed(node.session()).get(node.adminUrl() + INTERNAL_ANCHOR);
        assertThat(response.getStatusCode()).as("INTERNAL anchor on %s", node.address()).isEqualTo(HTTP_OK);
        var hash = response.jsonPath().getString("anchor.hash");
        assertThat(hash).as("INTERNAL anchor hash on %s", node.address()).isNotBlank();
        return hash;
    }

    private static Set<String> anchorDownloadHosts(ClusterNode node) {
        var response = authed(node.session()).get(node.adminUrl() + INTERNAL_ANCHOR + "/download");
        assertThat(response.getStatusCode()).as("INTERNAL anchor download from %s", node.address()).isEqualTo(HTTP_OK);
        return ANCHOR_DOWNLOAD_HOST.matcher(response.getBody().asString()).results()
                .map(match -> match.group(1))
                .collect(Collectors.toSet());
    }

    private static String sharedParameters(ClusterNode node) {
        var directory = RestAssuredFactory.givenSilent().get(node.globalconfUrl() + INTERNAL_CONF).asString();
        var location = SHARED_PARAMETERS_LOCATION.matcher(directory);
        assertThat(location.find()).as("shared parameters part in the global configuration of %s", node.address())
                .isTrue();
        var url = URI.create(node.globalconfUrl() + INTERNAL_CONF).resolve(location.group(1));
        return RestAssuredFactory.givenSilent().get(url.toString()).asString();
    }

    private static void removeMemberClass(ClusterNode node, String code) {
        var response = authed(node.session()).delete(node.adminUrl() + MEMBER_CLASSES + "/" + code);
        assertThat(response.getStatusCode()).as("remove member class %s: %s", code, response.getBody().asString())
                .isIn(HTTP_NO_CONTENT, HTTP_NOT_FOUND);
    }
}
