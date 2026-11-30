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

import org.eclipse.edc.boot.system.injection.ProviderMethodScanner;
import org.eclipse.edc.identityhub.spi.did.DidWebParser;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.junit.jupiter.api.Test;
import org.niis.xroad.edc.didweb.XRoadDidWebParser;
import org.niis.xroad.edc.extension.bridge.ExtensionScanGuard;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExtensionScanTest {

    private static final String XROAD_EDC_VAULT_EXTENSION =
            "org.niis.xroad.edc.extension.vault.XRoadEdcVaultExtension";
    private static final String STOCK_HASHICORP_VAULT_PACKAGE = "org.eclipse.edc.vault.hashicorp";
    private static final String STOCK_WEB_DID_EXTENSION = "org.eclipse.edc.iam.did.web.WebDidExtension";
    private static final String XROAD_WEB_DID_EXTENSION = "org.niis.xroad.edc.didweb.XRoadWebDidExtension";

    @Test
    void everyNonExcludedExtensionOnTheRuntimeClasspathIsScannable() {
        var scanned = ExtensionScanGuard.scanNonExcluded(ExtensionScanTest.class.getResource("/application.yaml"));

        assertThat(scanned).isNotEmpty();
    }

    @Test
    void secretsAreServedByTheXRoadVaultExtensionOnly() {
        var scanned = ExtensionScanGuard.scanNonExcluded(ExtensionScanTest.class.getResource("/application.yaml"))
                .stream().map(extension -> extension.getClass().getName()).toList();

        assertThat(scanned)
                .contains(XROAD_EDC_VAULT_EXTENSION)
                .noneMatch(name -> name.startsWith(STOCK_HASHICORP_VAULT_PACKAGE));
    }

    @Test
    void webDidResolverIsRegisteredByTheXRoadWebDidExtensionOnly() {
        var scanned = scan().stream().map(extension -> extension.getClass().getName()).toList();

        assertThat(scanned)
                .contains(XROAD_WEB_DID_EXTENSION)
                .doesNotContain(STOCK_WEB_DID_EXTENSION);
    }

    @Test
    void theDidPublisherServesTheIssuerDidDocumentThroughTheXRoadDidWebParser() {
        var providers = scan().stream()
                .flatMap(extension -> new ProviderMethodScanner(extension).allProviders()
                        .filter(method -> method.getMethod().getReturnType() == DidWebParser.class)
                        .map(method -> (DidWebParser) method.invoke(extension)))
                .toList();

        assertThat(providers).singleElement().isInstanceOf(XRoadDidWebParser.class);
        assertThat(providers.getFirst().parse(URI.create("https://xrd-cs:6183/issuer/did.json"), StandardCharsets.UTF_8))
                .isEqualTo("did:web:xrd-cs%3A6183:issuer");
    }

    private static List<ServiceExtension> scan() {
        return ExtensionScanGuard.scanNonExcluded(ExtensionScanTest.class.getResource("/application.yaml"));
    }
}
