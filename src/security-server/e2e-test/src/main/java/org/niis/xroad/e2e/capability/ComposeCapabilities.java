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

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.EnumSet;
import java.util.Set;

import static org.niis.xroad.e2e.capability.Capability.ACL_PARITY_RUN;
import static org.niis.xroad.e2e.capability.Capability.CS_CONTAINER_EXEC;
import static org.niis.xroad.e2e.capability.Capability.ISSUER_OUTAGE_CONTROL;
import static org.niis.xroad.e2e.capability.Capability.ISSUER_SERVICE;
import static org.niis.xroad.e2e.capability.Capability.MULTI_CONTAINER_SS0;
import static org.niis.xroad.e2e.capability.Capability.SEPARATE_DATASPACE_SERVICES;

/** The capabilities of the Compose stack, worked out from how the run configures it. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ComposeCapabilities {

    public static Set<Capability> of(Run run) {
        var capabilities = EnumSet.of(ISSUER_SERVICE, ISSUER_OUTAGE_CONTROL, SEPARATE_DATASPACE_SERVICES,
                CS_CONTAINER_EXEC, MULTI_CONTAINER_SS0);
        if (run.legacyAclRun()) {
            capabilities.remove(ISSUER_SERVICE);
        }
        if (run.sidecarSs0()) {
            capabilities.remove(SEPARATE_DATASPACE_SERVICES);
            capabilities.remove(MULTI_CONTAINER_SS0);
        }
        if (run.aclModeSet()) {
            capabilities.add(ACL_PARITY_RUN);
        }
        return Set.copyOf(capabilities);
    }

    /**
     * How the run configures the Compose stack.
     *
     * @param legacyAclRun the run is a legacy ACL parity run, so the stack has no Issuer Service
     * @param sidecarSs0   ss0 runs as one Sidecar container
     * @param aclModeSet   the run applies an ACL parity mode
     */
    public record Run(boolean legacyAclRun, boolean sidecarSs0, boolean aclModeSet) {
    }
}
