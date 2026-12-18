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
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialOfferStore;
import org.eclipse.edc.participantcontext.spi.types.ParticipantResource;
import org.eclipse.edc.spi.entity.StatefulEntity;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.StoreResult;

import java.util.Collection;
import java.util.function.Function;

/**
 * Removes the holder credential requests and credential offers that the EDC participant context cleanup leaves
 * behind.
 *
 * <p>The EDC cleanup logs a row it cannot delete, for example one that is leased by a state machine at that
 * moment, and still lets the participant context delete succeed. This class deletes such rows again and reports
 * how many are still there, so the caller can fail the delete and have it retried.
 */
@RequiredArgsConstructor
class HolderDataLeftovers {

    private final HolderCredentialRequestStore credentialRequestStore;
    private final CredentialOfferStore credentialOfferStore;

    /**
     * Deletes the credential requests and offers of the participant context and returns how many rows remain.
     */
    int removeAndCountRemaining(String participantContextId) {
        var query = ParticipantResource.queryByParticipantContextId(participantContextId).build();
        return removeAndCountRemaining(query, credentialRequestStore::query, credentialRequestStore::deleteById)
                + removeAndCountRemaining(query, credentialOfferStore::query, credentialOfferStore::deleteById);
    }

    private static <T extends StatefulEntity<T>> int removeAndCountRemaining(
            QuerySpec query, Function<QuerySpec, Collection<T>> find, Function<String, StoreResult<Void>> delete) {
        find.apply(query).forEach(row -> delete.apply(row.getId()));
        return find.apply(query).size();
    }
}
