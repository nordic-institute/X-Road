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

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.e2e.capability.Capability.ISSUER_OUTAGE_CONTROL;
import static org.niis.xroad.e2e.capability.Capability.ISSUER_SERVICE;

class SkipPolicyTest {

    @Test
    void oneMissingCapabilityGivesTheSingularReasonThePredicateAccepts() {
        var reason = SkipPolicy.missingCapabilitiesReason(EnumSet.of(ISSUER_OUTAGE_CONTROL));

        assertThat(reason).isEqualTo("Requires capability ISSUER_OUTAGE_CONTROL");
        assertThat(SkipPolicy.isCapabilityReason(reason)).isTrue();
    }

    @Test
    void severalMissingCapabilitiesGiveThePluralReasonThePredicateAccepts() {
        var reason = SkipPolicy.missingCapabilitiesReason(EnumSet.of(ISSUER_OUTAGE_CONTROL, ISSUER_SERVICE));

        assertThat(reason).isEqualTo("Requires capabilities ISSUER_SERVICE, ISSUER_OUTAGE_CONTROL");
        assertThat(SkipPolicy.isCapabilityReason(reason)).isTrue();
    }

    @Test
    void anAssumptionMessageIsNotACapabilityReason() {
        assertThat(SkipPolicy.isCapabilityReason("a legacy run has no Issuer Service to stop")).isFalse();
        assertThat(SkipPolicy.isCapabilityReason("Requires capabilityISSUER_SERVICE")).isFalse();
    }

    @Test
    void aCapabilitySkipIsAccepted() {
        var skips = List.of(
                skip("CsIssuerHealthTest#probe", "Requires capability CS_CONTAINER_EXEC"),
                skip("SsIssuerOutageTest#stop", "Requires capabilities ISSUER_OUTAGE_CONTROL, ISSUER_SERVICE"));

        assertThat(SkipPolicy.rejectedSkips(skips)).isEmpty();
    }

    @Test
    void aSkippedClassWithACapabilityReasonIsAccepted() {
        var skips = List.of(skip("AclParityTest", "Requires capability ACL_PARITY_RUN"));

        assertThat(SkipPolicy.rejectedSkips(skips)).isEmpty();
    }

    @Test
    void aDisabledTestWithAWrittenReasonIsAccepted() {
        var skips = List.of(new SkippedTest("SsMemberDeprovisioningTest#revoke", "revocation is not implemented", true));

        assertThat(SkipPolicy.rejectedSkips(skips)).isEmpty();
    }

    @Test
    void anAssumptionSkipIsRejected() {
        var assumption = skip("SsStatusListRolloverTest#rollover", "Assumption failed: the status list is not fresh");

        assertThat(SkipPolicy.rejectedSkips(List.of(assumption))).containsExactly(assumption);
    }

    @Test
    void aBareDisabledTestIsRejected() {
        var bare = skip("SsFooTest#bar", "method 'void SsFooTest.bar()' is @Disabled");

        assertThat(SkipPolicy.rejectedSkips(List.of(bare))).containsExactly(bare);
    }

    @Test
    void aSkipByAnotherConditionIsRejected() {
        var other = skip("SsFooTest#bar", "@EnabledIf(\"isLinux\") evaluated to false");

        assertThat(SkipPolicy.rejectedSkips(List.of(other))).containsExactly(other);
    }

    @Test
    void aSkippedClassWithoutACapabilityOrAWrittenReasonIsRejected() {
        var container = skip("SsFooTest", "class SsFooTest is @Disabled");

        assertThat(SkipPolicy.rejectedSkips(List.of(container))).containsExactly(container);
    }

    @Test
    void onlyTheUnintendedSkipsOfAMixedRunAreRejected() {
        var capability = skip("CsIssuerHealthTest#probe", "Requires capability CS_CONTAINER_EXEC");
        var assumption = skip("SsFooTest#bar", "Assumption failed: leftover state");

        assertThat(SkipPolicy.rejectedSkips(List.of(capability, assumption))).containsExactly(assumption);
    }

    @Test
    void aRunWithoutSkipsHasNoRejection() {
        assertThat(SkipPolicy.rejectedSkips(List.of())).isEmpty();
    }

    @Test
    void theFailureMessageNamesEachRejectedTestAndItsReason() {
        var rejected = List.of(
                skip("SsFooTest#bar", "Assumption failed: leftover state"),
                skip("SsBazTest", "class SsBazTest is @Disabled"));

        assertThat(SkipPolicy.rejectionMessage(rejected))
                .contains("2 test(s) skipped")
                .contains("SsFooTest#bar: Assumption failed: leftover state")
                .contains("SsBazTest: class SsBazTest is @Disabled");
    }

    @Test
    void aBlankDisabledValueIsNotAWrittenReason() {
        assertThat(SkipPolicy.isWrittenReason("")).isFalse();
    }

    @Test
    void aWhitespaceOnlyDisabledValueIsNotAWrittenReason() {
        assertThat(SkipPolicy.isWrittenReason(" \t\n")).isFalse();
    }

    @Test
    void aNonBlankDisabledValueIsAWrittenReason() {
        assertThat(SkipPolicy.isWrittenReason("revocation is not implemented")).isTrue();
    }

    @Test
    void theMissingCapabilitiesOfAnyKindOfSetAreListedInDeclarationOrder() {
        var reason = SkipPolicy.missingCapabilitiesReason(Set.of(ISSUER_OUTAGE_CONTROL, ISSUER_SERVICE));

        assertThat(reason).isEqualTo("Requires capabilities ISSUER_SERVICE, ISSUER_OUTAGE_CONTROL");
    }

    @Test
    void aPlannedClassThatNeverStartedIsUnreached() {
        var unreached = SkipPolicy.unreachedClasses(
                Set.of("SsAaaTest", "SsBbbTest", "SsCccTest"), Set.of("SsAaaTest"));

        assertThat(unreached).containsExactly("SsBbbTest", "SsCccTest");
    }

    @Test
    void aRunThatReachedEveryPlannedClassHasNoUnreachedClass() {
        assertThat(SkipPolicy.unreachedClasses(Set.of("SsAaaTest", "SsBbbTest"), Set.of("SsAaaTest", "SsBbbTest")))
                .isEmpty();
    }

    @Test
    void theUnreachedClassesMessageNamesEachClass() {
        assertThat(SkipPolicy.unreachedClassesMessage(List.of("SsAaaTest", "SsBbbTest")))
                .contains("2 test class(es)")
                .contains("  SsAaaTest")
                .contains("  SsBbbTest");
    }

    private static SkippedTest skip(String name, String reason) {
        return new SkippedTest(name, reason, false);
    }
}
