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
import org.junit.platform.launcher.TestPlan;
import org.niis.xroad.e2e.capability.SkipPolicy;
import org.niis.xroad.e2e.capability.SkippedTest;

import java.lang.reflect.AnnotatedElement;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Records the skipped tests of the run, whether any test failed, and which test classes of the plan have started
 * or been skipped. A skip by a condition or {@code @Disabled} arrives as {@code executionSkipped}; a failed
 * assumption arrives as an aborted {@code executionFinished}. The launcher loads it through the
 * {@code TestExecutionListener} service file. The state is static, so the guard test reads it through the static
 * accessors; it resets when a test plan starts.
 */
public final class SkipCollector implements TestExecutionListener {

    private static final String TEST_TEMPLATE_INVOCATION = "test-template-invocation";

    private static final List<SkippedTest> SKIPS = new CopyOnWriteArrayList<>();
    private static final Set<String> PLANNED_CLASSES = ConcurrentHashMap.newKeySet();
    private static final Set<String> REACHED_CLASSES = ConcurrentHashMap.newKeySet();
    private static final AtomicBoolean ANY_FAILED = new AtomicBoolean();
    private static final AtomicInteger TESTS_SEEN = new AtomicInteger();

    private TestPlan testPlan;

    @Override
    public void testPlanExecutionStarted(TestPlan plan) {
        testPlan = plan;
        SKIPS.clear();
        PLANNED_CLASSES.clear();
        REACHED_CLASSES.clear();
        ANY_FAILED.set(false);
        TESTS_SEEN.set(0);
        plan.getRoots().stream()
                .flatMap(root -> plan.getDescendants(root).stream())
                .forEach(identifier -> classNameOf(identifier).ifPresent(PLANNED_CLASSES::add));
    }

    @Override
    public void executionStarted(TestIdentifier identifier) {
        classNameOf(identifier).ifPresent(REACHED_CLASSES::add);
    }

    @Override
    public void executionSkipped(TestIdentifier identifier, String reason) {
        TESTS_SEEN.incrementAndGet();
        classNameOf(identifier).ifPresent(REACHED_CLASSES::add);
        testPlan.getDescendants(identifier).forEach(child -> classNameOf(child).ifPresent(REACHED_CLASSES::add));
        SKIPS.add(new SkippedTest(nameOf(identifier), reason, hasWrittenDisabledReason(identifier)));
    }

    @Override
    public void executionFinished(TestIdentifier identifier, TestExecutionResult result) {
        if (identifier.isTest()) {
            TESTS_SEEN.incrementAndGet();
        }
        if (result.getStatus() == TestExecutionResult.Status.FAILED) {
            ANY_FAILED.set(true);
        } else if (result.getStatus() == TestExecutionResult.Status.ABORTED) {
            var reason = result.getThrowable().map(Throwable::getMessage).orElse("");
            SKIPS.add(new SkippedTest(nameOf(identifier), reason, false));
        }
    }

    /** The skips seen so far in the current test plan. */
    public static List<SkippedTest> skips() {
        return List.copyOf(SKIPS);
    }

    /** Whether any test or test class has failed so far. */
    public static boolean anyFailed() {
        return ANY_FAILED.get();
    }

    /** How many tests have finished or been skipped, and classes skipped, so far. Zero means the collector sees no run. */
    public static int testsSeen() {
        return TESTS_SEEN.get();
    }

    /** The test classes of the plan, by class name. */
    public static Set<String> plannedClasses() {
        return Set.copyOf(PLANNED_CLASSES);
    }

    /** The test classes that have started or been skipped, by class name. */
    public static Set<String> reachedClasses() {
        return Set.copyOf(REACHED_CLASSES);
    }

    private static Optional<String> classNameOf(TestIdentifier identifier) {
        return identifier.isContainer()
                ? identifier.getSource().filter(ClassSource.class::isInstance)
                        .map(source -> ((ClassSource) source).getClassName())
                : Optional.empty();
    }

    private static String nameOf(TestIdentifier identifier) {
        return identifier.getSource().map(source -> switch (source) {
            case MethodSource method -> methodName(identifier, method);
            case ClassSource type -> simpleName(type.getClassName());
            default -> identifier.getDisplayName();
        }).orElse(identifier.getDisplayName());
    }

    private static String methodName(TestIdentifier identifier, MethodSource method) {
        var name = simpleName(method.getClassName()) + "#" + method.getMethodName();
        return isInvocation(identifier) ? name + " " + identifier.getDisplayName() : name;
    }

    private static boolean isInvocation(TestIdentifier identifier) {
        return identifier.getUniqueIdObject().getLastSegment().getType().equals(TEST_TEMPLATE_INVOCATION);
    }

    private static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }

    private static boolean hasWrittenDisabledReason(TestIdentifier identifier) {
        try {
            AnnotatedElement element = switch (identifier.getSource().orElse(null)) {
                case MethodSource method -> method.getJavaMethod();
                case ClassSource type -> type.getJavaClass();
                case null, default -> null;
            };
            return element != null && AnnotationSupport.findAnnotation(element, Disabled.class)
                    .map(disabled -> SkipPolicy.isWrittenReason(disabled.value()))
                    .orElse(false);
        } catch (RuntimeException _) {
            return false;
        }
    }
}
