/*
 * The MIT License
 *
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
package org.niis.xroad.securityserver.restapi.scheduling;

import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.properties.NodeProperties;
import org.niis.xroad.common.properties.config.keys.AdminServiceConfigKeys;
import org.niis.xroad.common.properties.spring.SpringConditionConfig;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.stereotype.Component;

/**
 * No-op counterpart to {@link DataspaceParticipantProvisioningWorker}, active whenever the worker
 * itself is not: on a secondary node, or with participant provisioning switched off.
 */
@Slf4j
@Component
@Conditional(NoopDataspaceParticipantProvisioningTrigger.IsActive.class)
public final class NoopDataspaceParticipantProvisioningTrigger implements DataspaceParticipantProvisioningTrigger {

    @Override
    public void provisionParticipantAsync() {
        log.debug("Dataspace participant provisioning requested while disabled, ignoring");
    }

    @Override
    public void retryPublicationAsync() {
        log.debug("Dataspace publication retry requested while provisioning is disabled, ignoring");
    }

    @Override
    public boolean isActive() {
        return false;
    }

    @Slf4j
    static class IsActive implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            var config = SpringConditionConfig.resolve(context.getEnvironment(), AdminServiceConfigKeys.instance());
            boolean secondary = NodeProperties.isSecondaryNode();
            boolean enabled = config.value(AdminServiceConfigKeys.DATASPACE_PROVISIONING_ENABLED);
            if (secondary) {
                log.info("This is a secondary cluster node, dataspace participant provisioning is disabled");
            } else if (!enabled) {
                log.info("Dataspace participant provisioning is switched off, dataspace participant provisioning is disabled");
            }
            return !DataspaceParticipantProvisioningTrigger.shouldBeActive(secondary, enabled);
        }
    }
}
