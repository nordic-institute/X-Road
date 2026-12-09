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

import org.junit.jupiter.api.Disabled;
import org.junit.platform.commons.support.AnnotationSupport;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.niis.xroad.e2e.capability.SkippedTest;

import java.lang.reflect.AnnotatedElement;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Records the skipped tests of the run, and whether any test failed. A skip by a condition or
 * {@code @Disabled} arrives as {@code executionSkipped}; a failed assumption arrives as an aborted
 * {@code executionFinished}. {@link SkipCollectorSessionListener} registers {@link #INSTANCE} with the launcher.
 */
public final class SkipCollector implements TestExecutionListener {

    public static final SkipCollector INSTANCE = new SkipCollector();

    private final List<SkippedTest> skips = new CopyOnWriteArrayList<>();
    private final AtomicBoolean anyFailed = new AtomicBoolean();
    private final AtomicInteger testsSeen = new AtomicInteger();

    private SkipCollector() {
    }

    @Override
    public void executionSkipped(TestIdentifier identifier, String reason) {
        testsSeen.incrementAndGet();
        skips.add(new SkippedTest(nameOf(identifier), reason, hasWrittenDisabledReason(identifier)));
    }

    @Override
    public void executionFinished(TestIdentifier identifier, TestExecutionResult result) {
        if (identifier.isTest()) {
            testsSeen.incrementAndGet();
        }
        if (result.getStatus() == TestExecutionResult.Status.FAILED) {
            anyFailed.set(true);
        } else if (result.getStatus() == TestExecutionResult.Status.ABORTED) {
            var reason = result.getThrowable().map(Throwable::getMessage).orElse("");
            skips.add(new SkippedTest(nameOf(identifier), reason, false));
        }
    }

    /** The skips seen so far. */
    public List<SkippedTest> skips() {
        return List.copyOf(skips);
    }

    /** Whether any test or test class has failed so far. */
    public boolean anyFailed() {
        return anyFailed.get();
    }

    /** How many tests have finished or been skipped, and classes skipped, so far. Zero means the collector sees no run. */
    public int testsSeen() {
        return testsSeen.get();
    }

    private static String nameOf(TestIdentifier identifier) {
        return identifier.getSource().map(source -> switch (source) {
            case MethodSource method -> simpleName(method.getClassName()) + "#" + method.getMethodName();
            case ClassSource type -> simpleName(type.getClassName());
            default -> identifier.getDisplayName();
        }).orElse(identifier.getDisplayName());
    }

    private static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }

    private static boolean hasWrittenDisabledReason(TestIdentifier identifier) {
        AnnotatedElement element = switch (identifier.getSource().orElse(null)) {
            case MethodSource method -> method.getJavaMethod();
            case ClassSource type -> type.getJavaClass();
            case null, default -> null;
        };
        return element != null && AnnotationSupport.findAnnotation(element, Disabled.class)
                .map(disabled -> !disabled.value().isBlank())
                .orElse(false);
    }
}
