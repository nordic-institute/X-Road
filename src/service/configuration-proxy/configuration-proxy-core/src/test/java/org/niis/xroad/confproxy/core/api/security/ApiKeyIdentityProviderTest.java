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

package org.niis.xroad.confproxy.core.api.security;

import io.quarkus.security.identity.AuthenticationRequestContext;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.confproxy.jpa.domain.Role;
import org.niis.xroad.confproxy.jpa.service.ApiKeyService;

import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiKeyIdentityProviderTest {

    private static final String RAW_KEY = "3f2b8c1e-5a47-4d0b-9c61-7e8d2a4b6f10";
    private static final long KEY_ID = 42L;

    @Mock
    private ApiKeyService apiKeyService;

    @Mock
    private AuthenticationRequestContext authContext;

    @Test
    @SuppressWarnings("unchecked")
    void principalNameIsKeyIdAndNotRawKey() {
        when(apiKeyService.findByKey(RAW_KEY))
                .thenReturn(Optional.of(new ApiKeyService.ApiKey(KEY_ID, Set.of(Role.XROAD_SYSTEM_ADMINISTRATOR))));
        when(authContext.runBlocking(any())).thenAnswer(invocation ->
                Uni.createFrom().item(((Supplier<Object>) invocation.getArgument(0)).get()));
        var provider = new ApiKeyIdentityProvider(apiKeyService);

        var identity = provider.authenticate(
                new ApiKeyAuthenticationRequest("X-Road-ApiKey token=" + RAW_KEY), authContext)
                .await().indefinitely();

        assertThat(identity.getPrincipal().getName())
                .isEqualTo("api-key-" + KEY_ID)
                .doesNotContain(RAW_KEY);
    }
}
