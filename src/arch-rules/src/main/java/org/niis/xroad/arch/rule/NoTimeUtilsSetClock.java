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
package org.niis.xroad.arch.rule;

import ee.ria.xroad.common.util.TimeUtils;

import com.societegenerale.commons.plugin.model.RootClassFolder;
import com.societegenerale.commons.plugin.rules.ArchRuleTest;
import com.societegenerale.commons.plugin.service.ScopePathProvider;
import com.societegenerale.commons.plugin.utils.ArchUtils;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaCodeUnitAccess;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.niis.xroad.arch.ArchUnitSuppressionHelper;
import org.niis.xroad.common.core.exception.XrdRuntimeException;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Arrays;
import java.util.Collection;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

/**
 * ArchUnit rule that forbids test classes from calling {@code TimeUtils.setClock} directly.
 *
 * <p>A test that sets the clock by hand and does not restore it leaks the frozen time into every later
 * test in the same JVM. Use {@code @FixedTimeUtilsClock} from {@code common-test}, which restores the previous
 * clock when the test ends.
 *
 * <p>The rule scans test classes only. {@code @ArchUnitSuppressed("NoTimeUtilsSetClock")} exempts the annotated
 * class itself; a nested or anonymous class inside it needs its own annotation.
 */
public class NoTimeUtilsSetClock implements ArchRuleTest {

    private static final String RULE_NAME = NoTimeUtilsSetClock.class.getSimpleName();

    private static final String REASON = """
            A direct call can leak the frozen clock into later tests. \
            Use @FixedTimeUtilsClock from common-test instead.""";

    @Override
    public void execute(String packagePath, ScopePathProvider scopePathProvider, Collection<String> excludedPaths) {
        Method setClock = resolveSetClock();

        RootClassFolder testClassesFolder = scopePathProvider.getTestClassesPath();
        if (testClassesFolder == null) {
            return;
        }

        String testClassesPath = testClassesFolder.getValue();
        if (testClassesPath == null || !Files.exists(Path.of(testClassesPath))) {
            return;
        }

        JavaClasses classes = ArchUtils.importAllClassesInPackage(testClassesFolder, packagePath, excludedPaths);

        classes()
                .should(new NoTimeUtilsSetClockCondition(setClock))
                .because(REASON)
                .allowEmptyShould(true)
                .check(classes);
    }

    private static Method resolveSetClock() {
        try {
            return TimeUtils.class.getMethod("setClock", Clock.class);
        } catch (NoSuchMethodException e) {
            throw XrdRuntimeException.systemInternalError("TimeUtils.setClock(Clock) not found, update the rule", e);
        }
    }

    static class NoTimeUtilsSetClockCondition extends ArchCondition<JavaClass> {

        private final Method setClock;

        NoTimeUtilsSetClockCondition(Method setClock) {
            super("not call TimeUtils.setClock");
            this.setClock = setClock;
        }

        private boolean targetsSetClock(JavaCodeUnitAccess<?> access) {
            return access.getTargetOwner().isEquivalentTo(setClock.getDeclaringClass())
                    && access.getName().equals(setClock.getName())
                    && access.getTarget().getRawParameterTypes().stream().map(JavaClass::getName).toList()
                    .equals(Arrays.stream(setClock.getParameterTypes()).map(Class::getName).toList());
        }

        @Override
        public void check(JavaClass javaClass, ConditionEvents events) {
            if (ArchUnitSuppressionHelper.isSuppressed(javaClass, RULE_NAME)) {
                return;
            }

            for (JavaCodeUnitAccess<?> access : javaClass.getCodeUnitAccessesFromSelf()) {
                if (targetsSetClock(access)) {
                    events.add(SimpleConditionEvent.violated(access, access.getDescription()));
                }
            }
        }
    }
}
