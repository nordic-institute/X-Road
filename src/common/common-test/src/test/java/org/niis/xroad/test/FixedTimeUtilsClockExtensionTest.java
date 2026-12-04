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

import ee.ria.xroad.common.util.TimeUtils;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.ClassOrderer;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestClassOrder;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.LifecycleMethodExecutionExceptionHandler;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@TestClassOrder(ClassOrderer.OrderAnnotation.class)
class FixedTimeUtilsClockExtensionTest {

    private static final String CLASS_INSTANT = "2024-03-04T05:06:07.123456789Z";
    private static final String METHOD_INSTANT = "2031-12-31T23:59:59.999999Z";

    private static Clock initialClock;

    @BeforeAll
    static void captureInitialClock() {
        initialClock = TimeUtils.getClock();
    }

    @Test
    void enclosingClassSeesInitialClock() {
        assertClockIsInitial();
    }

    private static void assertClockIsInitial() {
        assertThat(TimeUtils.getClock()).isEqualTo(initialClock);
        assertThat(TimeUtils.getClock().getZone()).isEqualTo(initialClock.getZone());
    }

    @Nested
    @Order(1)
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    @FixedTimeUtilsClock(CLASS_INSTANT)
    class ClassScope {

        private static Instant instantInBeforeAll;

        @BeforeAll
        static void recordClock() {
            instantInBeforeAll = TimeUtils.getClock().instant();
        }

        @Test
        @Order(1)
        void clockIsFixedBeforeAllBodies() {
            assertThat(instantInBeforeAll).isEqualTo(Instant.parse(CLASS_INSTANT));
        }

        @Test
        @Order(2)
        void instantKeepsMicrosecondAndNanosecondFractions() {
            assertThat(TimeUtils.getClock().instant()).isEqualTo(Instant.parse("2024-03-04T05:06:07.123456789Z"));
            assertThat(TimeUtils.now()).isEqualTo(Instant.parse("2024-03-04T05:06:07.123456Z"));
            assertThat(TimeUtils.getClock().getZone()).isEqualTo(ZoneOffset.UTC);
        }

        @Test
        @Order(3)
        @FixedTimeUtilsClock(METHOD_INSTANT)
        void methodAnnotationOverridesClassInstant() {
            assertThat(TimeUtils.now()).isEqualTo(Instant.parse(METHOD_INSTANT));
        }

        @Test
        @Order(4)
        void classInstantIsBackAfterMethodOverride() {
            assertThat(TimeUtils.getClock().instant()).isEqualTo(Instant.parse(CLASS_INSTANT));
        }
    }

    @Nested
    @Order(2)
    class MethodScopeOnly {

        @Test
        @FixedTimeUtilsClock(METHOD_INSTANT)
        void annotatedMethodSeesItsInstant() {
            assertThat(TimeUtils.now()).isEqualTo(Instant.parse(METHOD_INSTANT));
        }

        @Test
        void unannotatedMethodSeesInitialClock() {
            assertClockIsInitial();
        }
    }

    @Nested
    @Order(3)
    @FixedTimeUtilsClock(CLASS_INSTANT)
    @ExtendWith(SwallowFailures.class)
    class FailingClassScope {

        @AfterAll
        static void failAfterAll() {
            throw new IllegalStateException("expected failure in @AfterAll");
        }

        @Test
        void failingTest() {
            throw new IllegalStateException("expected failure in test");
        }
    }

    @Nested
    @Order(4)
    @ExtendWith(SwallowFailures.class)
    class FailingMethodScope {

        @AfterEach
        void failAfterEach() {
            throw new IllegalStateException("expected failure in @AfterEach");
        }

        @Test
        @FixedTimeUtilsClock(METHOD_INSTANT)
        void failingTest() {
            throw new IllegalStateException("expected failure in test");
        }
    }

    @Nested
    @Order(5)
    class AfterAllScopes {

        @Test
        void clockIsInitialAfterAnnotatedAndFailedScopes() {
            assertClockIsInitial();
        }
    }

    static class SwallowFailures implements TestExecutionExceptionHandler, LifecycleMethodExecutionExceptionHandler {

        @Override
        public void handleTestExecutionException(ExtensionContext context, Throwable throwable) {
            // intentionally empty: the failure is the test input
        }

        @Override
        public void handleAfterAllMethodExecutionException(ExtensionContext context, Throwable throwable) {
            // intentionally empty: the failure is the test input
        }

        @Override
        public void handleAfterEachMethodExecutionException(ExtensionContext context, Throwable throwable) {
            // intentionally empty: the failure is the test input
        }
    }
}
