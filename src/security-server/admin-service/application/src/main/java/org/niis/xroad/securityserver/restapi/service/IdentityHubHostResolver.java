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
package org.niis.xroad.securityserver.restapi.service;

import lombok.RequiredArgsConstructor;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.ds.identity.DidAuthority;
import org.niis.xroad.serverconf.impl.ownserver.OwnAddress;
import org.niis.xroad.serverconf.impl.ownserver.OwnSecurityServerResolver;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * The host at which this Security Server's identity hub is reached: the address this server is registered with in
 * global configuration, in canonical form, see {@link DidAuthority#canonicalHost}. It is the address the credential
 * service and STS URLs and the TLS certificate use, and the host of the credential service URL entry in the DID
 * document; the DID itself carries the registered address.
 */
@Component
@RequiredArgsConstructor
public class IdentityHubHostResolver {

    /**
     * The reason for the debug logs while no registered address gives a host.
     */
    public static final String UNRESOLVED_REASON = "The identity hub host is unknown: "
            + "no registered address is available (this Security Server is not registered yet, its owner is not "
            + "initialised, or global configuration is unavailable)";

    private final OwnSecurityServerResolver ownSecurityServerResolver;

    /**
     * @return the canonical form of the registered address, else empty
     * @throws XrdRuntimeException with {@code VALIDATION_ERROR} if the registered address contains a non-ASCII
     *         character or is not valid as in {@link DidAuthority#canonicalHost}
     */
    public Optional<String> resolve() {
        return resolve(ownSecurityServerResolver.address());
    }

    /**
     * Like {@link #resolve()}, for a caller that has already resolved the own address.
     *
     * @param ownAddress the own address as {@link OwnSecurityServerResolver#address()} returned it
     * @return the canonical form of the registered address, else empty
     * @throws XrdRuntimeException with {@code VALIDATION_ERROR} if the registered address contains a non-ASCII
     *         character or is not valid as in {@link DidAuthority#canonicalHost}
     */
    public Optional<String> resolve(OwnAddress ownAddress) {
        return ownAddress.registeredAddress().map(IdentityHubHostResolver::canonicalRegisteredAddress);
    }

    private static String canonicalRegisteredAddress(String address) {
        DidAuthority.requireAscii(address);
        return DidAuthority.canonicalHost(address);
    }
}
