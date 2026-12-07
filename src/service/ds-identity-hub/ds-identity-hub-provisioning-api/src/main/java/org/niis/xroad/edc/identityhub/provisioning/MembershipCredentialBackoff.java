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
package org.niis.xroad.edc.identityhub.provisioning;

import lombok.RequiredArgsConstructor;
import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.query.SortOrder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Decides whether the next membership credential request of a participant context is due.
 *
 * <p>Every finished request of the participant context counts. The newest {@value #MAX_REQUESTS_READ} are read, and
 * with n of them read the next request is due at the newest one's state timestamp plus
 * min({@link #BASE_PAUSE} x 2^(n-1), {@link #MAX_PAUSE}). With no request, one is due at once.
 */
@RequiredArgsConstructor
class MembershipCredentialBackoff {

    private static final Duration BASE_PAUSE = Duration.ofSeconds(20);
    private static final Duration MAX_PAUSE = Duration.ofMinutes(15);
    private static final int MAX_REQUESTS_READ = 10;
    private static final String PARTICIPANT_CONTEXT_ID_PROPERTY = "participantContextId";
    private static final String STATE_TIMESTAMP_PROPERTY = "stateTimestamp";

    private final HolderCredentialRequestStore requestStore;
    private final Clock clock;

    boolean isRequestDue(String participantContextId) {
        var newest = newestRequests(participantContextId, MAX_REQUESTS_READ);
        if (newest.isEmpty()) {
            return true;
        }
        var dueAt = Instant.ofEpochMilli(newest.getFirst().getStateTimestamp()).plus(pause(newest.size()));
        return !clock.instant().isBefore(dueAt);
    }

    /**
     * Returns at most {@code limit} requests of the participant context, newest state timestamp first. A request
     * without a state timestamp cannot be placed in time, so it is left out: the database sorts it before every
     * other request in a descending order, where it would take the place of the newest one.
     */
    List<HolderCredentialRequest> newestRequests(String participantContextId, int limit) {
        var query = QuerySpec.Builder.newInstance()
                .filter(new Criterion(PARTICIPANT_CONTEXT_ID_PROPERTY, "=", participantContextId))
                .filter(new Criterion(STATE_TIMESTAMP_PROPERTY, ">", 0L))
                .sortField(STATE_TIMESTAMP_PROPERTY)
                .sortOrder(SortOrder.DESC)
                .limit(limit)
                .build();
        return List.copyOf(requestStore.query(query));
    }

    private static Duration pause(int requestsRead) {
        var pause = BASE_PAUSE.multipliedBy(1L << (requestsRead - 1));
        return pause.compareTo(MAX_PAUSE) > 0 ? MAX_PAUSE : pause;
    }
}
