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
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.niis.xroad.e2e.capability.SkipPolicy;
import org.niis.xroad.e2e.capability.SkippedTest;

import java.util.List;

import static java.util.stream.Collectors.joining;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Fails the run when a test was skipped without a capability reason or a written {@code @Disabled} reason. It
 * runs after every other class, and only where the class order follows {@code @Order}, as under {@link E2eSuite}:
 * a run narrowed with {@code --tests} orders classes at random, so the guard stays out of it. Inside the suite,
 * a collector that saw no other test is not registered with the runner, and the guard fails.
 */
@Slf4j
@DisplayName("Skip guard - every skip has a capability or a written reason")
@Order(Integer.MAX_VALUE)
@EnabledIf("classOrderFollowsOrderAnnotation")
class SkipGuardTest {

    private static final String CLASS_ORDER_KEY = "junit.jupiter.testclass.order.default";

    static boolean classOrderFollowsOrderAnnotation(ExtensionContext context) {
        return context.getConfigurationParameter(CLASS_ORDER_KEY)
                .filter(ClassOrderer.OrderAnnotation.class.getName()::equals)
                .isPresent();
    }

    @Test
    @DisplayName("no test skipped without a capability or a written @Disabled reason")
    void everySkipHasACapabilityOrAWrittenReason() {
        var collector = SkipCollector.INSTANCE;
        assertTrue(collector.testsSeen() > 0,
                "the skip collector saw no other test: it is not registered with this runner");

        var skips = collector.skips();
        log.info("Tests skipped on purpose:{}", describe(skips.stream().filter(SkipPolicy::isAccepted).toList()));

        var rejected = SkipPolicy.rejectedSkips(skips, collector.anyFailed());
        if (!rejected.isEmpty()) {
            fail(SkipPolicy.rejectionMessage(rejected));
        }
    }

    private static String describe(List<SkippedTest> accepted) {
        return accepted.isEmpty()
                ? " none"
                : accepted.stream().map(skip -> "\n  %s: %s".formatted(skip.name(), skip.reason())).collect(joining());
    }
}
