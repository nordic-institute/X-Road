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

package org.niis.xroad.ds.issuance.profile;

import org.eclipse.edc.iam.verifiablecredentials.spi.model.CredentialFormat;
import org.eclipse.edc.iam.verifiablecredentials.spi.model.revocation.bitstringstatuslist.BitstringStatusListStatus;
import org.eclipse.edc.identityhub.protocols.dcp.spi.DcpProfileRegistry;
import org.eclipse.edc.identityhub.protocols.dcp.spi.model.DcpProfile;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Provides;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;

import static org.niis.xroad.ds.issuance.profile.XRoadDcpProfileExtension.NAME;

/**
 * Registers the DCP profile {@value #XROAD_MEMBERSHIP_PROFILE}: a VC 1.1 JSON Web Token credential whose
 * revocation entry is a Bitstring status list entry. This is the credential shape the Security Servers verify;
 * no profile that EDC ships combines the two.
 *
 * <p>Ordering: declaring {@code @Provides(DcpProfileRegistry.class)} makes this extension a provider of the
 * registry, so every consumer that {@code @Inject}s it, among them the extension that reads the configured issuer
 * profiles during its own provider step, is initialized after the profile is registered. The {@code @Inject}
 * field resolves to the upstream registry (the self-edge is filtered by the dependency graph), which is
 * registered again unchanged.
 */
@Extension(NAME)
@Provides(DcpProfileRegistry.class)
public class XRoadDcpProfileExtension implements ServiceExtension {

    static final String NAME = "X-Road DCP Profile Extension";
    static final String XROAD_MEMBERSHIP_PROFILE = "vc11-bssl/jwt";

    @Inject
    private DcpProfileRegistry profileRegistry;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        profileRegistry.registerProfile(new DcpProfile(XROAD_MEMBERSHIP_PROFILE, CredentialFormat.VC1_0_JWT,
                BitstringStatusListStatus.TYPE));
        context.registerService(DcpProfileRegistry.class, profileRegistry);
    }
}
