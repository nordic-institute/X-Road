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
package org.niis.xroad.edc.didweb;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.eclipse.edc.http.spi.EdcHttpClient;
import org.eclipse.edc.iam.did.spi.resolution.DidResolverRegistry;
import org.eclipse.edc.identityhub.spi.did.DidWebParser;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.types.TypeManager;

import static org.niis.xroad.edc.didweb.XRoadWebDidExtension.NAME;

/**
 * Registers the {@link XRoadWebDidResolver} for the {@code web} DID method, in place of the stock Web DID extension.
 * The stock {@code edc.iam.did.web.use.https} and {@code edc.webdid.doh.url} settings keep their meaning, and the
 * resolver uses the shared EDC HTTP client. It also provides the {@link XRoadDidWebParser} that the identity hub's
 * DID publisher uses to serve DID documents.
 */
@Extension(NAME)
@NoArgsConstructor
@AllArgsConstructor
public class XRoadWebDidExtension implements ServiceExtension {

    static final String NAME = "X-Road Web DID";
    static final String USE_HTTPS_SETTING = "edc.iam.did.web.use.https";
    static final String DNS_OVER_HTTPS_SETTING = "edc.webdid.doh.url";

    @Inject
    private DidResolverRegistry resolverRegistry;

    @Inject
    private EdcHttpClient httpClient;

    @Inject
    private TypeManager typeManager;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var useHttps = context.getSetting(USE_HTTPS_SETTING, true);
        resolverRegistry.register(new XRoadWebDidResolver(withDohResolver(context), useHttps, typeManager.getMapper(),
                context.getMonitor()));
    }

    @Provider
    public DidWebParser didWebParser() {
        return new XRoadDidWebParser();
    }

    private EdcHttpClient withDohResolver(ServiceExtensionContext context) {
        var dohUrl = context.getSetting(DNS_OVER_HTTPS_SETTING, null);
        return dohUrl == null || dohUrl.isEmpty() ? httpClient : httpClient.withDns(dohUrl);
    }
}
