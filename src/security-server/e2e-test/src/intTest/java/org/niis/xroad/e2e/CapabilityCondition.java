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

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;
import org.niis.xroad.e2e.capability.Capability;
import org.niis.xroad.e2e.capability.SkipPolicy;
import org.niis.xroad.test.apitest.core.config.ApiStackHolder;

import java.util.Arrays;
import java.util.EnumSet;

/** Disables a test that carries {@link RequiresCapability} for a capability the environment does not offer. */
public class CapabilityCondition implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        var required = AnnotationSupport.findAnnotation(context.getElement(), RequiresCapability.class);
        if (required.isEmpty()) {
            return ConditionEvaluationResult.enabled("no capability required");
        }
        if (!(ApiStackHolder.setup() instanceof E2eEnvironment env)) {
            throw new IllegalStateException("the e2e environment is not started, so its capabilities are unknown");
        }
        if (env.capabilities().contains(Capability.ISSUER_OUTAGE_CONTROL) && !(env instanceof IssuerOutageOps)) {
            throw new IllegalStateException(
                    "%s declares ISSUER_OUTAGE_CONTROL but does not implement IssuerOutageOps"
                            .formatted(env.getClass().getSimpleName()));
        }
        var missing = EnumSet.noneOf(Capability.class);
        missing.addAll(Arrays.asList(required.get().value()));
        missing.removeAll(env.capabilities());
        return missing.isEmpty()
                ? ConditionEvaluationResult.enabled("the environment offers every required capability")
                : ConditionEvaluationResult.disabled(SkipPolicy.missingCapabilitiesReason(missing));
    }
}
