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

import ee.ria.xroad.common.message.SoapFault;
import ee.ria.xroad.common.message.SoapMessage;
import ee.ria.xroad.common.message.SoapMessageDecoder;

import io.restassured.response.Response;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.e2e.container.SsStackSetup;
import org.niis.xroad.opmonitor.core.OperationalDataRecords;
import org.niis.xroad.test.apitest.core.restassured.RestAssuredFactory;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import tools.jackson.databind.json.JsonMapper;

import javax.xml.XMLConstants;
import javax.xml.namespace.NamespaceContext;
import javax.xml.xpath.XPathFactory;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPInputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The {@code getSecurityServerOperationalData} and {@code getSecurityServerHealthData} requests that the
 * monitoring scenarios send to a Security Server proxy, with the decoding and assertions of their responses.
 */
@Slf4j
@SuppressWarnings("checkstyle:magicnumber")
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class OpMonitoringQueries {

    private static final String OP_MONITORING_XSD = "http://x-road.eu/xsd/op-monitoring.xsd";
    private static final String OPERATIONAL_DATA_JSON = "operational-monitoring-data.json.gz";

    /**
     * Posts a SOAP request body to the proxy of {@code envName}.
     */
    static Response sendQuery(E2eEnvironment env, String envName, String body) {
        var mapping = env.getContainerMapping(envName, SsStackSetup.PROXY, SsStackSetup.Port.PROXY);
        return RestAssuredFactory.given()
                .header("Content-Type", "text/xml")
                .body(body)
                .post("http://%s:%s".formatted(mapping.host(), mapping.port()));
    }

    /**
     * Builds an operational data request that covers the records from {@code recordsFrom} (epoch seconds) up to
     * now. The client is a member when {@code clientSubsystemCode} is null. The service provider is the owner
     * member of the server.
     */
    static String buildOperationalDataRequestBody(String clientMemberCode, String clientSubsystemCode,
                                                  String ownerMemberCode, String serverCode, long recordsFrom) {
        long now = System.currentTimeMillis() / 1000;
        var clientObjectType = clientSubsystemCode == null ? "MEMBER" : "SUBSYSTEM";
        var clientSubsystemElement = clientSubsystemCode == null
                ? "" : "<iden:subsystemCode>%s</iden:subsystemCode>".formatted(clientSubsystemCode);
        return """
                <soapenv:Envelope
                        xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                        xmlns:xro="http://x-road.eu/xsd/xroad.xsd"
                        xmlns:iden="http://x-road.eu/xsd/identifiers"
                        xmlns:om="http://x-road.eu/xsd/op-monitoring.xsd">
                    <soapenv:Header>
                        <xro:client iden:objectType="%s">
                            <iden:xRoadInstance>DEV</iden:xRoadInstance>
                            <iden:memberClass>COM</iden:memberClass>
                            <iden:memberCode>%s</iden:memberCode>
                            %s
                        </xro:client>
                        <xro:service iden:objectType="SERVICE">
                            <iden:xRoadInstance>DEV</iden:xRoadInstance>
                            <iden:memberClass>COM</iden:memberClass>
                            <iden:memberCode>%s</iden:memberCode>
                            <iden:serviceCode>getSecurityServerOperationalData</iden:serviceCode>
                        </xro:service>
                        <xro:securityServer iden:objectType="SERVER">
                            <iden:xRoadInstance>DEV</iden:xRoadInstance>
                            <iden:memberClass>COM</iden:memberClass>
                            <iden:memberCode>%s</iden:memberCode>
                            <iden:serverCode>%s</iden:serverCode>
                        </xro:securityServer>
                        <xro:id>E2E-OPDATA-%d</xro:id>
                        <xro:protocolVersion>4.0</xro:protocolVersion>
                    </soapenv:Header>
                    <soapenv:Body>
                        <om:getSecurityServerOperationalData>
                            <om:searchCriteria>
                                <om:recordsFrom>%d</om:recordsFrom>
                                <om:recordsTo>%d</om:recordsTo>
                            </om:searchCriteria>
                        </om:getSecurityServerOperationalData>
                    </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(clientObjectType, clientMemberCode, clientSubsystemElement, ownerMemberCode,
                ownerMemberCode, serverCode, now, recordsFrom, now);
    }

    /**
     * Builds a health data request sent by the owner member of the server. The response covers only the
     * services of the filter client, which is a member when {@code filterSubsystemCode} is null.
     */
    static String buildHealthDataRequestBody(String ownerMemberCode, String serverCode, String filterMemberCode,
                                             String filterSubsystemCode) {
        var filterObjectType = filterSubsystemCode == null ? "MEMBER" : "SUBSYSTEM";
        var filterSubsystemElement = filterSubsystemCode == null
                ? "" : "<iden:subsystemCode>%s</iden:subsystemCode>".formatted(filterSubsystemCode);
        return """
                <soapenv:Envelope
                        xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                        xmlns:xro="http://x-road.eu/xsd/xroad.xsd"
                        xmlns:iden="http://x-road.eu/xsd/identifiers"
                        xmlns:om="http://x-road.eu/xsd/op-monitoring.xsd">
                    <soapenv:Header>
                        <xro:client iden:objectType="MEMBER">
                            <iden:xRoadInstance>DEV</iden:xRoadInstance>
                            <iden:memberClass>COM</iden:memberClass>
                            <iden:memberCode>%s</iden:memberCode>
                        </xro:client>
                        <xro:service iden:objectType="SERVICE">
                            <iden:xRoadInstance>DEV</iden:xRoadInstance>
                            <iden:memberClass>COM</iden:memberClass>
                            <iden:memberCode>%s</iden:memberCode>
                            <iden:serviceCode>getSecurityServerHealthData</iden:serviceCode>
                        </xro:service>
                        <xro:securityServer iden:objectType="SERVER">
                            <iden:xRoadInstance>DEV</iden:xRoadInstance>
                            <iden:memberClass>COM</iden:memberClass>
                            <iden:memberCode>%s</iden:memberCode>
                            <iden:serverCode>%s</iden:serverCode>
                        </xro:securityServer>
                        <xro:id>E2E-HEALTH-1</xro:id>
                        <xro:protocolVersion>4.0</xro:protocolVersion>
                    </soapenv:Header>
                    <soapenv:Body>
                        <om:getSecurityServerHealthData>
                            <om:filterCriteria>
                                <om:client iden:objectType="%s">
                                    <iden:xRoadInstance>DEV</iden:xRoadInstance>
                                    <iden:memberClass>COM</iden:memberClass>
                                    <iden:memberCode>%s</iden:memberCode>
                                    %s
                                </om:client>
                            </om:filterCriteria>
                        </om:getSecurityServerHealthData>
                    </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(ownerMemberCode, ownerMemberCode, ownerMemberCode, serverCode, filterObjectType,
                filterMemberCode, filterSubsystemElement);
    }

    /**
     * Decodes the records of an operational data response. A SOAP fault is thrown as an exception.
     */
    @SneakyThrows
    static OperationalDataRecords decodeOperationalDataRecords(Response response) {
        var contentType = response.getContentType();
        var responseBytes = response.asByteArray();
        var recordsRef = new AtomicReference<OperationalDataRecords>();

        var decoder = new SoapMessageDecoder(contentType, new SoapMessageDecoder.Callback() {
            @Override
            public void soap(SoapMessage message, Map<String, String> headers) {
                var recordsAttachmentRef = findOpDataElementText(message, "records");
                log.info("op-data records attachment ref: {}", recordsAttachmentRef);
                assertThat(recordsAttachmentRef).isNotBlank();
            }

            @Override
            public void attachment(String attachContentType, InputStream content, Map<String, String> additionalHeaders)
                    throws IOException {
                String expectedCid = "<" + OPERATIONAL_DATA_JSON + ">";
                assertThat(additionalHeaders.get("content-id")).isEqualTo(expectedCid);

                recordsRef.set(JsonMapper.builder().build()
                        .readValue(readGzipContent(content), OperationalDataRecords.class));
            }

            @Override
            public void fault(SoapFault fault) {
                throw fault.toXrdRuntimeException();
            }

            @Override
            public void onCompleted() {
            }

            @Override
            public void onError(Exception t) throws Exception {
                throw t;
            }
        });
        decoder.parse(new ByteArrayInputStream(responseBytes));
        return recordsRef.get();
    }

    /**
     * Asserts that a health data response has the given statistics period and at least the given number of
     * successful requests, summed over the services in the response.
     */
    static void assertHealthDataResponse(Response response, int expectedPeriodSeconds, int minSuccessfulRequests) {
        assertThat(response.getStatusCode()).isEqualTo(200);

        var body = response.asString();
        var namespaces = Map.of("soap", "http://schemas.xmlsoap.org/soap/envelope/", "om", OP_MONITORING_XSD);
        var periodSeconds = evalXpath(body, "//om:statisticsPeriodSeconds", namespaces);
        var successCount = evalXpath(body, "sum(//om:successfulRequestCount)", namespaces);

        assertThat(periodSeconds).as("statisticsPeriodSeconds").isEqualTo(String.valueOf(expectedPeriodSeconds));
        assertThat(Integer.parseInt(successCount))
                .as("successfulRequestCount >= %d", minSuccessfulRequests)
                .isGreaterThanOrEqualTo(minSuccessfulRequests);
    }

    /**
     * Evaluates an XPath expression on an XML body with the given prefix-to-namespace mapping.
     */
    @SneakyThrows
    static String evalXpath(String body, String xpathExpr, Map<String, String> namespaces) {
        var xpath = XPathFactory.newInstance().newXPath();
        xpath.setNamespaceContext(new MapNamespaceContext(namespaces));
        return xpath.evaluate(xpathExpr, new InputSource(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8))));
    }

    @SneakyThrows
    private static String findOpDataElementText(SoapMessage message, String elementTagName) {
        Element responseElement = (Element) message.getSoap().getSOAPBody()
                .getElementsByTagNameNS(OP_MONITORING_XSD, "getSecurityServerOperationalDataResponse")
                .item(0);
        return responseElement.getElementsByTagNameNS(OP_MONITORING_XSD, elementTagName)
                .item(0)
                .getTextContent();
    }

    private static String readGzipContent(InputStream inputStream) throws IOException {
        try (var gzipIn = new GZIPInputStream(new ByteArrayInputStream(inputStream.readAllBytes()));
                var reader = new BufferedReader(new InputStreamReader(gzipIn, StandardCharsets.UTF_8))) {
            var sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        }
    }

    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static final class MapNamespaceContext implements NamespaceContext {
        private final Map<String, String> prefixToUri;

        @Override
        public String getNamespaceURI(String prefix) {
            return prefixToUri.getOrDefault(prefix, XMLConstants.NULL_NS_URI);
        }

        @Override
        public String getPrefix(String namespaceURI) {
            return null;
        }

        @Override
        public Iterator<String> getPrefixes(String namespaceURI) {
            return Collections.emptyIterator();
        }
    }
}
