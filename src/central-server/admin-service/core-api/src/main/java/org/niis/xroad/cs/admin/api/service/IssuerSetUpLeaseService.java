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
package org.niis.xroad.cs.admin.api.service;

import java.time.Duration;
import java.util.Optional;

/**
 * The single-flight lease that serialises Issuer Service set-up and issuer key operations across a
 * Central Server cluster, so only one of them runs at a time: one row in the shared database, naming the
 * node that holds it and when that claim expires on its own. No heartbeat: a node that crashed mid-run is
 * found out only once its lease's TTL passes, never renewed early.
 */
public interface IssuerSetUpLeaseService {

    /**
     * Extra headroom on top of the worst-case run time of the lease holder, included in every lease TTL.
     * <p>
     * A gRPC deadline only stops the caller waiting; the Issuer Service can still be writing after it. A holder
     * that does not know the outcome of its call keeps the lease until it expires, and this margin makes that
     * expiry fall after the Issuer Service has finished. A longer margin only delays a retry after a node crash.
     * Expiry is compared with the database clock, so clock skew between nodes does not shorten it.
     */
    Duration LEASE_TTL_MARGIN = Duration.ofSeconds(30);

    /**
     * Takes the lease for {@code node}, unless any unexpired lease already exists, the caller's own node
     * included.
     *
     * @param node the node claiming the lease
     * @param ttl  how long the claim lasts before it expires on its own
     * @return true if the lease was taken; false if an unexpired lease already exists
     */
    boolean tryAcquire(String node, Duration ttl);

    /**
     * Frees the lease, if {@code node} is still its current holder.
     *
     * @param node the node releasing the lease
     */
    void release(String node);

    /**
     * @return the node currently holding an unexpired lease, or empty if none does
     */
    Optional<String> currentHolder();
}
