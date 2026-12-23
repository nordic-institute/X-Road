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
package org.niis.xroad.ds.issuance.application;

import org.eclipse.edc.boot.system.DefaultServiceExtensionContext;
import org.eclipse.edc.boot.system.DependencyGraph;
import org.eclipse.edc.identityhub.protocols.dcp.issuer.DcpIssuerProfilesExtension;
import org.eclipse.edc.runtime.core.RuntimeCoreServicesExtension;
import org.eclipse.edc.runtime.core.RuntimeDefaultCoreServicesExtension;
import org.eclipse.edc.spi.monitor.ConsoleMonitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.configuration.ConfigFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.niis.xroad.ds.issuance.identity.XRoadIssuerHostnameExtension;
import org.niis.xroad.ds.issuance.profile.XRoadDcpProfileExtension;
import org.niis.xroad.edc.extension.bridge.XRoadTlsOkHttpClientExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * EDC's dependency sort keeps the input order between two extensions with no edge between them. The X-Road
 * extensions that replace an EDC service win only because their same-type {@code @Inject} adds that edge, so each
 * case here runs with the X-Road extension both before and after EDC's provider in the input.
 */
class ExtensionOrderTest {

    private static final String X_ROAD_FIRST = "X-Road first";
    private static final String EDC_FIRST = "EDC first";

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void xRoadOkHttpClientExtensionSortsAfterEdcOkHttpClientProvider(boolean xRoadFirst) {
        var edc = new RuntimeDefaultCoreServicesExtension();
        var xRoad = new XRoadTlsOkHttpClientExtension();

        var sorted = sort(xRoadFirst ? List.of(xRoad, edc) : List.of(edc, xRoad));

        assertThat(sorted.indexOf(xRoad))
                .as("the X-Road OkHttpClient provider must be registered after EDC's, in input order %s",
                        xRoadFirst ? X_ROAD_FIRST : EDC_FIRST)
                .isGreaterThan(sorted.indexOf(edc));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void xRoadHostnameExtensionSortsAfterEdcHostnameProvider(boolean xRoadFirst) {
        var edc = new RuntimeCoreServicesExtension();
        var xRoad = new XRoadIssuerHostnameExtension();

        var sorted = sort(xRoadFirst ? List.of(xRoad, edc) : List.of(edc, xRoad));

        assertThat(sorted.indexOf(xRoad))
                .as("the X-Road Hostname provider must be registered after EDC's, in input order %s",
                        xRoadFirst ? X_ROAD_FIRST : EDC_FIRST)
                .isGreaterThan(sorted.indexOf(edc));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void xRoadDcpProfileExtensionSortsBeforeEdcIssuerProfilesExtension(boolean xRoadFirst) {
        var edc = new DcpIssuerProfilesExtension();
        var xRoad = new XRoadDcpProfileExtension();

        var sorted = sort(xRoadFirst ? List.of(xRoad, edc) : List.of(edc, xRoad));

        assertThat(sorted.indexOf(xRoad))
                .as("the X-Road DCP profile must be registered before EDC reads the issuer profiles, in input order %s",
                        xRoadFirst ? X_ROAD_FIRST : EDC_FIRST)
                .isLessThan(sorted.indexOf(edc));
    }

    private static List<ServiceExtension> sort(List<ServiceExtension> extensions) {
        var context = new DefaultServiceExtensionContext(new ConsoleMonitor(), ConfigFactory.fromMap(Map.of()));
        context.initialize();
        return DependencyGraph.of(context, extensions).getExtensions();
    }
}
