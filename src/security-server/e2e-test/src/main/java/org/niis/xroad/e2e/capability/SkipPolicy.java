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
package org.niis.xroad.e2e.capability;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/** The text of the reason a test is skipped for a missing capability. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SkipPolicy {

    private static final String SINGULAR_PREFIX = "Requires capability ";
    private static final String PLURAL_PREFIX = "Requires capabilities ";

    /** The reason for a test that needs the given capabilities and finds them missing. */
    public static String missingCapabilitiesReason(Set<Capability> missing) {
        var names = EnumSet.copyOf(missing).stream().map(Capability::name).collect(Collectors.joining(", "));
        return (missing.size() == 1 ? SINGULAR_PREFIX : PLURAL_PREFIX) + names;
    }

    /** Tells whether a skip reason is a missing-capability reason built by {@link #missingCapabilitiesReason}. */
    public static boolean isCapabilityReason(String reason) {
        return reason != null && (reason.startsWith(SINGULAR_PREFIX) || reason.startsWith(PLURAL_PREFIX));
    }
}
