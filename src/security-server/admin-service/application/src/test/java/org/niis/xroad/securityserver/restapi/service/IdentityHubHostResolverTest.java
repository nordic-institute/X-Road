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
import org.niis.xroad.common.core.exception.XrdRuntimeException;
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
    void resolvesTheRegisteredAddress() {
        assertThat(resolver(REGISTERED).resolve()).contains("ss1.example.org");
    }

    @Test
    void resolvesNothingWhenNoRegisteredAddressIsKnown() {
        assertThat(resolver(NOT_REGISTERED).resolve()).isEmpty();
    }

    @Test
    void resolvesTheGivenOwnAddressWithoutReadingItAgain() {
        var ownResolver = mock(OwnSecurityServerResolver.class);
        var resolver = new IdentityHubHostResolver(ownResolver);

        assertThat(resolver.resolve(REGISTERED)).contains("ss1.example.org");
        assertThat(resolver.resolve(new OwnerNotInitialised())).isEmpty();
        assertThat(resolver.resolve(new OwnAddress.GlobalConfUnavailable(new IllegalStateException()))).isEmpty();
        verifyNoInteractions(ownResolver);
    }

    @Test
    void canonicalisesTheRegisteredAddress() {
        assertThat(resolver(new OwnAddress.Registered(SERVER_ID, "SS1.Example.ORG")).resolve())
                .contains("ss1.example.org");
    }

    @Test
    void refusesANonAsciiRegisteredAddress() {
        var resolver = resolver(new OwnAddress.Registered(SERVER_ID, "bücher.example"));

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code());
                    assertThat(e.getDetails()).contains("ASCII");
                });
    }

    @Test
    void refusesAnIpv6RegisteredAddress() {
        var resolver = resolver(new OwnAddress.Registered(SERVER_ID, "2001:db8::1"));

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code()));
    }

    @Test
    void refusesARegisteredAddressWithAPort() {
        var resolver = resolver(new OwnAddress.Registered(SERVER_ID, "ss1.example.org:7183"));

        assertThatThrownBy(resolver::resolve)
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(VALIDATION_ERROR.code()));
    }

    private static IdentityHubHostResolver resolver(OwnAddress address) {
        var ownResolver = mock(OwnSecurityServerResolver.class);
        when(ownResolver.address()).thenReturn(address);
        return new IdentityHubHostResolver(ownResolver);
    }
}
