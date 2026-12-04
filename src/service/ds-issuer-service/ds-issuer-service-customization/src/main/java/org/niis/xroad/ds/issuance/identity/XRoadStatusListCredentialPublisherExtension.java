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
package org.niis.xroad.ds.issuance.identity;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.issuerservice.publisher.LocalCredentialPublisher;
import org.eclipse.edc.issuerservice.publisher.api.StatusListCredentialController;
import org.eclipse.edc.issuerservice.spi.credentials.statuslist.StatusListCredentialPublisher;
import org.eclipse.edc.runtime.metamodel.annotation.Configuration;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.runtime.metamodel.annotation.Setting;
import org.eclipse.edc.runtime.metamodel.annotation.Settings;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.edc.web.spi.WebService;
import org.eclipse.edc.web.spi.configuration.PortMapping;
import org.eclipse.edc.web.spi.configuration.PortMappingRegistry;
import org.eclipse.edc.web.spi.exception.ServiceUnavailableException;

import static org.eclipse.edc.spi.constants.CoreConstants.JSON_LD;
import static org.niis.xroad.ds.issuance.identity.XRoadStatusListCredentialPublisherExtension.NAME;

/**
 * Registers EDC's {@link LocalCredentialPublisher} as the {@link StatusListCredentialPublisher}, and mounts
 * EDC's {@link StatusListCredentialController} on the {@code statuslist} port and path EDC's own {@code
 * LocalStatusListCredentialPublisherExtension} would have used. Both read the status list base URL of the
 * bound issuer identity on each call, and fail with a 503 while no identity is bound.
 *
 * <p>That upstream extension must stay excluded ({@code xroad.edc.boot.excluded-service-extensions}): its base
 * URL is {@code http://} or set once at boot, and the issuer host is bound after boot.
 */
@Extension(NAME)
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class XRoadStatusListCredentialPublisherExtension implements ServiceExtension {

    static final String NAME = "X-Road Issuer StatusList Publisher";

    private static final String STATUS_LIST = "statuslist";

    @Inject
    private BoundIssuerIdentityHolder holder;

    @Inject
    private CredentialStore store;

    @Inject
    private PortMappingRegistry portMappingRegistry;

    @Inject
    private WebService webServer;

    @Inject
    private Monitor monitor;

    @Inject
    private TypeManager typeManager;

    @Configuration
    private StatusListCredentialEndpointConfig config;

    XRoadStatusListCredentialPublisherExtension(BoundIssuerIdentityHolder holder) {
        this.holder = holder;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        portMappingRegistry.register(new PortMapping(STATUS_LIST, config.port(), config.path()));
        var controller = new StatusListCredentialController(store, monitor, () -> typeManager.getMapper(JSON_LD),
                this::statuslistBaseUrl);
        webServer.registerResource(STATUS_LIST, controller);
    }

    @Provider
    public StatusListCredentialPublisher statusListCredentialPublisher() {
        return new LocalCredentialPublisher(this::statuslistBaseUrl);
    }

    private String statuslistBaseUrl() {
        return holder.identity()
                .map(BoundIssuerIdentity::statuslistBaseUrl)
                .orElseThrow(() -> new ServiceUnavailableException(NAME + ": the issuer identity is not bound"));
    }

    @Settings
    record StatusListCredentialEndpointConfig(
            @Setting(key = "web.http.statuslist.port", defaultValue = "9999", description = "Port of the statuslist endpoint")
            int port,
            @Setting(key = "web.http.statuslist.path", defaultValue = "/statuslist", description = "Path of the statuslist endpoint")
            String path) {
    }
}
