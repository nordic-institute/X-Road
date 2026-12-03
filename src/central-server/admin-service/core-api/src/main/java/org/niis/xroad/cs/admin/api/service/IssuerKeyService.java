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

import org.niis.xroad.cs.admin.api.domain.IssuerKey;

import java.util.List;

/**
 * Manages the keys of the Central Server's issuer.
 */
public interface IssuerKeyService {

    /**
     * Lists the keys of the issuer, also for a removed issuer. Fails with an error that maps to HTTP 503 when the
     * Issuer Service cannot be reached.
     *
     * @param participantId the issuer participant id
     * @return the issuer keys with their state
     * @throws org.niis.xroad.common.exception.NotFoundException when the participant id is not the issuer's or no
     *                                                           issuer is bound
     */
    List<IssuerKey> listKeys(String participantId);

    /**
     * Adds a key to the issuer. The key is published in the issuer DID document and does not sign.
     * Takes the lease that serialises set-up and key operations for the duration of the call. The lease is kept
     * after a timeout, because the outcome is then unknown, and expires on its own. Fails with an error that maps
     * to HTTP 503, and releases the lease, when the Issuer Service cannot be reached.
     *
     * @param participantId the issuer participant id
     * @param keyStoreId    the id of the key store that holds the private key
     * @return the new key
     * @throws org.niis.xroad.common.exception.NotFoundException   when the participant id is not the issuer's or no
     *                                                             issuer is bound
     * @throws org.niis.xroad.common.exception.BadRequestException when the key store id is unknown
     * @throws org.niis.xroad.common.exception.ConflictException   when an add or a set-up already runs, or the
     *                                                             issuer has been removed
     */
    IssuerKey addKey(String participantId, String keyStoreId);

    /**
     * Lists the ids of the key stores that can hold an issuer key.
     *
     * @return the key store ids
     */
    List<String> listKeyStores();
}
