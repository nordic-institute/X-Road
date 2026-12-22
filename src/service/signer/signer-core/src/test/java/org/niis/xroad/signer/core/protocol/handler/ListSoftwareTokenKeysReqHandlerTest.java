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
package org.niis.xroad.signer.core.protocol.handler;

import org.junit.jupiter.api.Test;
import org.niis.xroad.rpc.common.Empty;
import org.niis.xroad.signer.api.dto.TokenInfo;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenPinManager;
import org.niis.xroad.signer.core.tokenpinstore.TokenPinStoreProvider;
import org.niis.xroad.signer.protocol.dto.KeyInfoProto;
import org.niis.xroad.signer.protocol.dto.TokenInfoProto;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListSoftwareTokenKeysReqHandlerTest {

    @Test
    void keyWithFriendlyNameButNoLabelIsListedWithEmptyLabel() {
        var key = KeyInfoProto.newBuilder().setId("key-id").setFriendlyName("name").setSignMechanismName("CKM_RSA_PKCS").build();
        var token = new TokenInfo(TokenInfoProto.newBuilder()
                .setType(TokenInfo.SOFTWARE_MODULE_TYPE)
                .setId("token-id")
                .setActive(false)
                .addKeyInfo(key)
                .build());
        var tokenLookup = mock(TokenLookup.class);
        when(tokenLookup.listTokens()).thenReturn(List.of(token));
        var handler = new ListSoftwareTokenKeysReqHandler(tokenLookup, mock(TokenPinManager.class), mock(TokenPinStoreProvider.class));

        var response = handler.handle(Empty.getDefaultInstance());

        assertThat(response.getKeysList()).singleElement().satisfies(listed -> {
            assertThat(listed.getKeyId()).isEqualTo("key-id");
            assertThat(listed.getKeyLabel()).isEmpty();
        });
    }
}
