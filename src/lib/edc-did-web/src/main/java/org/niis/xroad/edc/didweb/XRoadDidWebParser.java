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

import org.eclipse.edc.identityhub.spi.did.DidWebParser;
import org.jetbrains.annotations.Nullable;
import org.niis.xroad.ds.identity.DidWebMapping;

import java.net.URI;
import java.nio.charset.Charset;

/**
 * Builds the DID of a requested DID document from the raw, still percent-escaped request path, with the address
 * rule of {@link DidWebMapping}. The stock {@link DidWebParser} reads the unescaped path, so an escaped member code
 * such as {@code 222%28A%29} never matches the stored DID. A request that is not the one canonical address of a
 * DID gives no DID.
 */
public class XRoadDidWebParser extends DidWebParser {

    @Override
    public @Nullable String parse(URI url, Charset charset) {
        return DidWebMapping.didOfDocumentPath(url.getRawAuthority(), url.getRawPath()).orElse(null);
    }
}
