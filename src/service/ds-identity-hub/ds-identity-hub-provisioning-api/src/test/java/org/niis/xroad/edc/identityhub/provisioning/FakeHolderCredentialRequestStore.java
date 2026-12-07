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

import org.eclipse.edc.identityhub.spi.credential.request.model.HolderCredentialRequest;
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.query.SortOrder;
import org.eclipse.edc.spi.result.StoreResult;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stateful in-memory request store. A query supports an equality filter on {@code participantContextId}, an
 * {@code in} filter on {@code state}, a {@code >} filter on {@code stateTimestamp}, sorting by
 * {@code stateTimestamp} and a limit. Any other criterion, sort field or a non-zero offset throws. A query fails
 * with the exception set by {@link #failQueriesWith}.
 */
class FakeHolderCredentialRequestStore implements HolderCredentialRequestStore {

    private final Map<String, HolderCredentialRequest> requests = new LinkedHashMap<>();
    private RuntimeException queryFailure;

    void failQueriesWith(RuntimeException failure) {
        queryFailure = failure;
    }

    @Override
    public Collection<HolderCredentialRequest> query(QuerySpec query) {
        if (queryFailure != null) {
            throw queryFailure;
        }
        if (query.getOffset() != 0) {
            throw new UnsupportedOperationException("Unsupported offset: " + query.getOffset());
        }
        var matching = requests.values().stream()
                .filter(request -> query.getFilterExpression().stream().allMatch(criterion -> matches(request, criterion)))
                .sorted(order(query))
                .limit(query.getLimit())
                .toList();
        return List.copyOf(matching);
    }

    @Override
    public StoreResult<Void> deleteById(String id) {
        return requests.remove(id) == null ? StoreResult.notFound(id) : StoreResult.success();
    }

    @Override
    public HolderCredentialRequest findById(String id) {
        return requests.get(id);
    }

    @Override
    public List<HolderCredentialRequest> nextNotLeased(int max, Criterion... criteria) {
        throw new UnsupportedOperationException();
    }

    @Override
    public StoreResult<HolderCredentialRequest> findByIdAndLease(String id) {
        throw new UnsupportedOperationException();
    }

    @Override
    public StoreResult<Void> save(HolderCredentialRequest entity) {
        requests.put(entity.getId(), entity);
        return StoreResult.success();
    }

    @Override
    public StoreResult<Void> breakLease(HolderCredentialRequest entity) {
        throw new UnsupportedOperationException();
    }

    private static boolean matches(HolderCredentialRequest request, Criterion criterion) {
        if ("participantContextId".equals(criterion.getOperandLeft()) && "=".equals(criterion.getOperator())) {
            return request.getParticipantContextId().equals(criterion.getOperandRight());
        }
        if ("state".equals(criterion.getOperandLeft()) && "in".equals(criterion.getOperator())
                && criterion.getOperandRight() instanceof Collection<?> stateCodes) {
            return stateCodes.contains(request.getState());
        }
        if ("stateTimestamp".equals(criterion.getOperandLeft()) && ">".equals(criterion.getOperator())
                && criterion.getOperandRight() instanceof Number lowerBound) {
            return request.getStateTimestamp() > lowerBound.longValue();
        }
        throw new UnsupportedOperationException("Unsupported criterion: " + criterion);
    }

    private static Comparator<HolderCredentialRequest> order(QuerySpec query) {
        if (query.getSortField() != null && !"stateTimestamp".equals(query.getSortField())) {
            throw new UnsupportedOperationException("Unsupported sort field: " + query.getSortField());
        }
        var byTimestamp = Comparator.comparingLong(HolderCredentialRequest::getStateTimestamp);
        return query.getSortOrder() == SortOrder.DESC ? byTimestamp.reversed() : byTimestamp;
    }
}
