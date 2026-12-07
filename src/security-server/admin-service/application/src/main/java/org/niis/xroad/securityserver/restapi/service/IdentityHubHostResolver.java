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

import ee.ria.xroad.common.util.CertUtils;

import lombok.RequiredArgsConstructor;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.ds.identity.DidAuthority;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties;
import org.niis.xroad.serverconf.impl.ownserver.OwnAddress;
import org.niis.xroad.serverconf.impl.ownserver.OwnSecurityServerResolver;
import org.niis.xroad.serverconf.impl.ownserver.OwnerNotInitialised;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Optional;
import java.util.function.Supplier;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.niis.xroad.common.core.exception.ErrorCode.VALIDATION_ERROR;

/**
 * The host at which this Security Server's identity hub is reached: the host of the configured identity-hub URL
 * ({@code xroad.proxy-ui-api.dataspace.identity-hub-url}) when it is set, otherwise the address this server is
 * registered with in global configuration. The host is in canonical form, see {@link DidAuthority#canonicalHost}.
 * It is the address the credential service and STS URLs use, and the host of the credential service URL entry in
 * the DID document; the DID itself carries the registered address.
 */
@Component
@RequiredArgsConstructor
public class IdentityHubHostResolver {

    /**
     * The reason for the debug logs while neither the URL setting nor a registered address gives a host, for
     * callers that do not hold the own address. {@link #unresolvedReason(OwnAddress)} names the actual cause.
     */
    public static final String UNRESOLVED_REASON = "The identity hub host is unknown: "
            + "xroad.proxy-ui-api.dataspace.identity-hub-url is not set and no registered address is available "
            + "(this Security Server is not registered yet, its owner is not initialised, or global configuration "
            + "is unavailable)";

    private static final String UNKNOWN_PREFIX =
            "The identity hub host is unknown: xroad.proxy-ui-api.dataspace.identity-hub-url is not set and ";

    private final AdminServiceProperties adminServiceProperties;
    private final OwnSecurityServerResolver ownSecurityServerResolver;

    /**
     * @return the canonical host of the configured identity-hub URL, else of the registered address, else empty
     * @throws XrdRuntimeException with {@code VALIDATION_ERROR} if the configured URL has no resolvable host, if
     *         the host is not valid as in {@link DidAuthority#canonicalHost}, or if the URL setting is empty and
     *         the registered address contains a non-ASCII character
     */
    public Optional<String> resolve() {
        return resolve(ownSecurityServerResolver::address);
    }

    /**
     * Like {@link #resolve()}, for a caller that has already resolved the own address.
     *
     * @param ownAddress the own address as {@link OwnSecurityServerResolver#address()} returned it
     * @return the canonical host of the configured identity-hub URL, else of the registered address, else empty
     * @throws XrdRuntimeException with {@code VALIDATION_ERROR} if the configured URL has no resolvable host, if
     *         the host is not valid as in {@link DidAuthority#canonicalHost}, or if the URL setting is empty and
     *         the registered address contains a non-ASCII character
     */
    public Optional<String> resolve(OwnAddress ownAddress) {
        return resolve(() -> ownAddress);
    }

    private Optional<String> resolve(Supplier<OwnAddress> ownAddress) {
        return resolveOverrideHost().or(() -> registeredHost(ownAddress.get()));
    }

    /**
     * @return the canonical host of the configured identity-hub URL, or empty when the URL setting is unset or
     *         blank
     * @throws XrdRuntimeException with {@code VALIDATION_ERROR} if the configured URL has no resolvable host, or
     *         if the host is not valid as in {@link DidAuthority#canonicalHost}
     */
    public Optional<String> resolveOverrideHost() {
        var url = adminServiceProperties.getDataspace().getIdentityHubUrl();
        if (isBlank(url)) {
            return Optional.empty();
        }
        return Optional.of(DidAuthority.canonicalHost(hostOf(url)));
    }

    /**
     * @return the address this server is registered with in global configuration as a certificate name (lower
     *         case, no trailing dot), or empty when it has none, whatever the identity-hub URL setting is. A
     *         wildcard or IP address literal is returned without further checks, so the certificate coverage
     *         rule can report it as unsupported.
     * @throws XrdRuntimeException with {@code VALIDATION_ERROR} if the registered address is not valid as in
     *         {@link DidAuthority#canonicalHost}, or contains a non-ASCII character
     */
    public Optional<String> resolveRegisteredHost() {
        return ownSecurityServerResolver.address().registeredAddress()
                .map(IdentityHubHostResolver::requiredCertificateName);
    }

    private static String requiredCertificateName(String address) {
        String name = CertUtils.canonicalHostName(address);
        return CertUtils.isUnsupportedHostName(name) ? name : CertUtils.canonicalHostName(canonicalRegisteredAddress(address));
    }

    private static Optional<String> registeredHost(OwnAddress ownAddress) {
        return ownAddress.registeredAddress().map(IdentityHubHostResolver::canonicalRegisteredAddress);
    }

    private static String canonicalRegisteredAddress(String address) {
        DidAuthority.requireAscii(address);
        return DidAuthority.canonicalHost(address);
    }

    /**
     * The reason the identity hub host is unknown while the URL setting is empty, specific to why the own address
     * gives no registered address.
     *
     * @param ownAddress the own address as {@link OwnSecurityServerResolver#address()} returned it
     * @return the reason; {@link #UNRESOLVED_REASON} for a registered address, which gives a host
     */
    public static String unresolvedReason(OwnAddress ownAddress) {
        return switch (ownAddress) {
            case OwnAddress.NotRegistered _ ->
                    UNKNOWN_PREFIX + "this Security Server is not registered yet, so it has no registered address";
            case OwnAddress.GlobalConfUnavailable _ ->
                    UNKNOWN_PREFIX + "global configuration is unavailable, so the registered address cannot be read";
            case OwnerNotInitialised _ ->
                    UNKNOWN_PREFIX + "the Security Server owner is not initialised, so it has no registered address";
            case OwnAddress.Registered _ -> UNRESOLVED_REASON;
        };
    }

    private static String hostOf(String url) {
        String host = null;
        try {
            host = URI.create(url).getHost();
        } catch (IllegalArgumentException _) {
            // a malformed URL is reported below like one without a host
        }
        if (isBlank(host)) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR,
                    "dataspace identity-hub URL '%s' has no resolvable host", url);
        }
        return host;
    }
}
