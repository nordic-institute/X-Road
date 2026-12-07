/*
 * The MIT License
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
package org.niis.xroad.test;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * One certificate and one set of required host names for every test that checks the connector TLS coverage rule,
 * so that all callers are shown to reach the same answer. Names are in canonical form.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConnectorTlsCoverageFixture {

    /** The DNS subject alternative names of the fixture certificate, as the certificate carries them. */
    public static final List<String> CERTIFICATE_DNS_NAMES = List.of("ss.example.org", "*.cs.example.org", "Mixed.Example.ORG.");

    /** Required names the certificate covers: an exact name, a wildcard match, and a match across case and trailing dot. */
    public static final List<String> COVERED = List.of("ss.example.org", "x.cs.example.org", "mixed.example.org");

    /** Required names the certificate does not cover: two wildcard over-matches and a different name. */
    public static final List<String> UNCOVERED_SUPPORTED = List.of("a.b.cs.example.org", "cs.example.org", "other.example.org");

    /** Required names that are never covered nor ordered: an IP address, and a wildcard that equals a certificate name. */
    public static final List<String> UNSUPPORTED = List.of("192.0.2.10", "*.cs.example.org");

    public static List<String> requiredNames() {
        List<String> names = new ArrayList<>(COVERED);
        names.addAll(UNCOVERED_SUPPORTED);
        names.addAll(UNSUPPORTED);
        return names;
    }

    public static List<String> uncoveredNames() {
        List<String> names = new ArrayList<>(UNCOVERED_SUPPORTED);
        names.addAll(UNSUPPORTED);
        return names;
    }
}
