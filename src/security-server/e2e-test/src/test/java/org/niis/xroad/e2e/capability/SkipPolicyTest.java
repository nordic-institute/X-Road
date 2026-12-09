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
}
