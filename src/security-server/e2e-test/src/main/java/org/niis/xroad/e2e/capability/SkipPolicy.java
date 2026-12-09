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

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** The reason text of a skip for a missing capability, and the decision which skips of a run are intended. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SkipPolicy {

    private static final String SINGULAR_PREFIX = "Requires capability ";
    private static final String PLURAL_PREFIX = "Requires capabilities ";
    private static final String REJECTION_HINT = "Declare @RequiresCapability, or give @Disabled a reason. "
            + "A skip that depends on leftover state means the environment is reused: rebuild it.";

    /** The reason for a test that needs the given capabilities and finds them missing. */
    public static String missingCapabilitiesReason(Set<Capability> missing) {
        var names = missing.stream().sorted().map(Capability::name).collect(Collectors.joining(", "));
        return (missing.size() == 1 ? SINGULAR_PREFIX : PLURAL_PREFIX) + names;
    }

    /** Tells whether a skip reason is a missing-capability reason built by {@link #missingCapabilitiesReason}. */
    public static boolean isCapabilityReason(String reason) {
        return reason != null && (reason.startsWith(SINGULAR_PREFIX) || reason.startsWith(PLURAL_PREFIX));
    }

    /** Tells whether the value of a {@code @Disabled} annotation is a written reason: not blank. */
    public static boolean isWrittenReason(String disabledValue) {
        return disabledValue != null && !disabledValue.isBlank();
    }

    /** Tells whether a skip is intended: a missing capability, or {@code @Disabled} with a written reason. */
    public static boolean isAccepted(SkippedTest skip) {
        return skip.disabledWithReason() || isCapabilityReason(skip.reason());
    }

    /** The skips that are not intended: neither a missing capability nor {@code @Disabled} with a written reason. */
    public static List<SkippedTest> rejectedSkips(List<SkippedTest> skips) {
        return skips.stream().filter(skip -> !isAccepted(skip)).toList();
    }

    /** One line per skip with its {@code Class#method} and reason. */
    public static String describe(List<SkippedTest> skips) {
        return skips.stream()
                .map(skip -> "  %s: %s".formatted(skip.name(), skip.reason()))
                .collect(Collectors.joining("\n"));
    }

    /** The failure message for rejected skips: one line per skip with its {@code Class#method} and reason. */
    public static String rejectionMessage(List<SkippedTest> rejected) {
        return "%d test(s) skipped without a capability or a written @Disabled reason:\n%s\n%s"
                .formatted(rejected.size(), describe(rejected), REJECTION_HINT);
    }

    /** The planned test classes that neither started nor were skipped, sorted. */
    public static List<String> unreachedClasses(Collection<String> planned, Collection<String> reached) {
        return planned.stream().filter(name -> !reached.contains(name)).sorted().toList();
    }

    /** The failure message for planned test classes that did not start before the guard ran. */
    public static String unreachedClassesMessage(List<String> unreached) {
        return "%d test class(es) neither started nor skipped before the guard ran, so it did not run last:\n%s"
                .formatted(unreached.size(), unreached.stream().map("  "::concat).collect(Collectors.joining("\n")));
    }
}
