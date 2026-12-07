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

import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.SecurityServerId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties.Dataspace;
import org.niis.xroad.serverconf.impl.ownserver.OwnAddress;
import org.niis.xroad.serverconf.impl.ownserver.OwnSecurityServerResolver;
import org.niis.xroad.serverconf.impl.ownserver.OwnerNotInitialised;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.core.exception.ErrorCode.VALIDATION_ERROR;

class IdentityHubHostResolverTest {

    private static final SecurityServerId SERVER_ID =
            SecurityServerId.Conf.create(ClientId.Conf.create("DEV", "COM", "222"), "SS1");
    private static final OwnAddress REGISTERED = new OwnAddress.Registered(SERVER_ID, "ss1.example.org");
    private static final OwnAddress NOT_REGISTERED = new OwnAddress.NotRegistered(SERVER_ID);

    @Test
    void resolvesTheHostOfTheConfiguredUrl() {
        assertThat(resolver("https://ih.example.org:7182/path", NOT_REGISTERED).resolve()).contains("ih.example.org");
    }

    @Test
    void theConfiguredUrlOverridesTheRegisteredAddress() {
        assertThat(resolver("https://ih.example.org", REGISTERED).resolve()).contains("ih.example.org");
    }

    @Test
    void fallsBackToTheRegisteredAddressWhenTheUrlIsUnset() {
        assertThat(resolver(null, REGISTERED).resolve()).contains("ss1.example.org");
        assertThat(resolver("  ", REGISTERED).resolve()).contains("ss1.example.org");
    }

    @Test
    void resolvesNothingWhenNeitherTheUrlNorARegisteredAddressIsKnown() {
        assertThat(resolver("", NOT_REGISTERED).resolve()).isEmpty();
    }

    @Test
    void refusesAConfiguredUrlWithoutAHostInsteadOfFallingBack() {
        var resolver = resolver("identity-hub-placeholder", REGISTERED);

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code());
                    assertThat(e.getDetails()).contains("identity-hub-placeholder");
                });
    }

    @Test
    void refusesAConfiguredUrlWithANonAsciiHost() {
        var resolver = resolver("https://b\u00fccher.example", REGISTERED);

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code());
                    assertThat(e.getDetails()).contains("no resolvable host");
                });
    }

    @Test
    void resolvesAConfiguredUrlWithAPunycodeHost() {
        assertThat(resolver("https://xn--bcher-kva.example", REGISTERED).resolve()).contains("xn--bcher-kva.example");
    }

    @Test
    void refusesAMalformedConfiguredUrl() {
        var resolver = resolver("https://ih example.org", REGISTERED);

        assertThatThrownBy(resolver::resolve).isInstanceOf(XrdRuntimeException.class);
    }

    @Test
    void resolvesTheOverrideHostWithoutTheRegisteredAddress() {
        var ownResolver = mock(OwnSecurityServerResolver.class);

        assertThat(resolver("https://IH.Example.ORG:7182", ownResolver).resolveOverrideHost())
                .contains("ih.example.org");
        assertThat(resolver(" ", ownResolver).resolveOverrideHost()).isEmpty();
        verifyNoInteractions(ownResolver);
    }

    @Test
    void resolvesTheGivenOwnAddressWithoutReadingItAgain() {
        var ownResolver = mock(OwnSecurityServerResolver.class);
        var resolver = resolver(null, ownResolver);

        assertThat(resolver.resolve(REGISTERED)).contains("ss1.example.org");
        assertThat(resolver.resolve(new OwnerNotInitialised())).isEmpty();
        assertThat(resolver.resolve(new OwnAddress.GlobalConfUnavailable(new IllegalStateException()))).isEmpty();
        verifyNoInteractions(ownResolver);
    }

    @Test
    void canonicalisesTheHostOfTheConfiguredUrl() {
        assertThat(resolver("https://IH.Example.ORG:7182", NOT_REGISTERED).resolve()).contains("ih.example.org");
    }

    @Test
    void canonicalisesTheRegisteredAddressFallback() {
        assertThat(resolver(null, new OwnAddress.Registered(SERVER_ID, "SS1.Example.ORG")).resolve())
                .contains("ss1.example.org");
    }

    @Test
    void refusesANonAsciiRegisteredAddress() {
        var resolver = resolver(null, new OwnAddress.Registered(SERVER_ID, "b\u00fccher.example"));

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code());
                    assertThat(e.getDetails()).contains("ASCII");
                });
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "NONE", value = {
            "NONE | 2001:db8::1",
            "https://[2001:db8::1]:7183 | NONE"})
    void refusesAnIpv6Address(String configuredUrl, String registeredHost) {
        var address = registeredHost == null ? NOT_REGISTERED : new OwnAddress.Registered(SERVER_ID, registeredHost);
        var resolver = resolver(configuredUrl, address);

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "*.Example.ORG | *.example.org",
            "2001:DB8::1 | 2001:db8::1",
            "192.0.2.10 | 192.0.2.10"})
    void theRegisteredHostKeepsAWildcardOrIpLiteralForTheCoverageRuleInsteadOfRefusingIt(String registeredHost, String expected) {
        var resolver = resolver(null, new OwnAddress.Registered(SERVER_ID, registeredHost));

        assertThat(resolver.resolveRegisteredHost()).contains(expected);
    }

    @Test
    void theRegisteredHostIsCanonicalisedWhenItIsAnOrdinaryName() {
        var resolver = resolver(null, new OwnAddress.Registered(SERVER_ID, "SS1.Example.ORG"));

        assertThat(resolver.resolveRegisteredHost()).contains("ss1.example.org");
    }

    @Test
    void theRegisteredHostIsACertificateNameWithoutATrailingDot() {
        var resolver = resolver(null, new OwnAddress.Registered(SERVER_ID, "SS1.Example.ORG."));

        assertThat(resolver.resolveRegisteredHost()).contains("ss1.example.org");
    }

    @Test
    void refusesARegisteredAddressWithAPort() {
        var resolver = resolver(null, new OwnAddress.Registered(SERVER_ID, "ss1.example.org:7183"));

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code()));
    }

    @Test
    void theUnresolvedReasonOfEachAddressStateNamesItsCause() {
        var prefix = "The identity hub host is unknown: xroad.proxy-ui-api.dataspace.identity-hub-url is not set and ";

        assertThat(IdentityHubHostResolver.unresolvedReason(NOT_REGISTERED))
                .isEqualTo(prefix + "this Security Server is not registered yet, so it has no registered address");
        assertThat(IdentityHubHostResolver.unresolvedReason(new OwnAddress.GlobalConfUnavailable(new IllegalStateException())))
                .isEqualTo(prefix + "global configuration is unavailable, so the registered address cannot be read");
        assertThat(IdentityHubHostResolver.unresolvedReason(new OwnerNotInitialised()))
                .isEqualTo(prefix + "the Security Server owner is not initialised, so it has no registered address");
    }

    private static IdentityHubHostResolver resolver(String identityHubUrl, OwnAddress address) {
        var ownResolver = mock(OwnSecurityServerResolver.class);
        when(ownResolver.address()).thenReturn(address);
        return resolver(identityHubUrl, ownResolver);
    }

    private static IdentityHubHostResolver resolver(String identityHubUrl, OwnSecurityServerResolver ownResolver) {
        var dataspace = mock(Dataspace.class);
        when(dataspace.getIdentityHubUrl()).thenReturn(identityHubUrl);
        var properties = mock(AdminServiceProperties.class);
        when(properties.getDataspace()).thenReturn(dataspace);
        return new IdentityHubHostResolver(properties, ownResolver);
    }
}
