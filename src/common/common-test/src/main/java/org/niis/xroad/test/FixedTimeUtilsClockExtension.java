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

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

import java.lang.reflect.AnnotatedElement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Applies {@link FixedTimeUtilsClock}: fixes the {@code TimeUtils} clock when a class or method scope starts and
 * restores the clock that was in place before it when the scope ends.
 */
public class FixedTimeUtilsClockExtension
        implements BeforeAllCallback, AfterAllCallback, BeforeEachCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(FixedTimeUtilsClockExtension.class);
    private static final String RESTORE_KEY = "restoreClock";

    @Override
    public void beforeAll(ExtensionContext context) {
        fixClock(context, context.getTestClass());
    }

    @Override
    public void afterAll(ExtensionContext context) {
        restoreClock(context);
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        fixClock(context, context.getTestMethod());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        restoreClock(context);
    }

    private static void fixClock(ExtensionContext context, Optional<? extends AnnotatedElement> element) {
        AnnotationSupport.findAnnotation(element, FixedTimeUtilsClock.class).ifPresent(annotation -> {
            context.getStore(NAMESPACE).put(RESTORE_KEY, new ClockRestore(TimeUtils.getClock()));
            TimeUtils.setClock(Clock.fixed(Instant.parse(annotation.value()), ZoneOffset.UTC));
        });
    }

    private static void restoreClock(ExtensionContext context) {
        ClockRestore restore = context.getStore(NAMESPACE).remove(RESTORE_KEY, ClockRestore.class);
        if (restore != null) {
            restore.close();
        }
    }

    private record ClockRestore(Clock previous) implements AutoCloseable {
        @Override
        public void close() {
            TimeUtils.setClock(previous);
        }
    }
}
