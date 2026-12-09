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
package org.niis.xroad.e2e;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.niis.xroad.e2e.capability.SkipPolicy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Fails the run when a test was skipped without a capability reason or a written {@code @Disabled} reason. It
 * runs after every other class, and only inside {@link E2eSuite}, which orders classes by {@code @Order}: a run
 * narrowed with {@code --tests} orders classes at random, so the guard stays out of it. Inside the suite, the
 * guard fails when the skip collector is not registered with the runner, or when a test class of the plan has
 * neither started nor been skipped. In a run where a test failed, rejected skips are logged and do not fail the
 * guard: fail-fast skips follow a failure.
 */
@Slf4j
@DisplayName("Skip guard - every skip has a capability or a written reason")
@Order(Integer.MAX_VALUE)
@EnabledIf("runsInsideE2eSuite")
class SkipGuardTest {

    private static final String E2E_SUITE_SEGMENT = "[suite:" + E2eSuite.class.getName() + "]";

    static boolean runsInsideE2eSuite(ExtensionContext context) {
        return context.getUniqueId().contains(E2E_SUITE_SEGMENT);
    }

    @Test
    @DisplayName("no test skipped without a capability or a written @Disabled reason")
    void everySkipHasACapabilityOrAWrittenReason() {
        assertTrue(SkipCollector.testsSeen() > 0,
                "the skip collector saw no other test: it is not registered with this runner");
        assertFalse(SkipCollector.plannedClasses().isEmpty(),
                "the skip collector saw no test class in the test plan: it is not registered with this runner");

        var unreached = SkipPolicy.unreachedClasses(SkipCollector.plannedClasses(), SkipCollector.reachedClasses());
        if (!unreached.isEmpty()) {
            fail(SkipPolicy.unreachedClassesMessage(unreached));
        }

        var skips = SkipCollector.skips();
        var accepted = skips.stream().filter(SkipPolicy::isAccepted).toList();
        log.info("Tests skipped on purpose:{}", accepted.isEmpty() ? " none" : "\n" + SkipPolicy.describe(accepted));

        var rejected = SkipPolicy.rejectedSkips(skips);
        if (rejected.isEmpty()) {
            return;
        }
        if (SkipCollector.anyFailed()) {
            log.warn("Skips without a capability or a written @Disabled reason, accepted because a test failed:\n{}",
                    SkipPolicy.describe(rejected));
        } else {
            fail(SkipPolicy.rejectionMessage(rejected));
        }
    }
}
