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
package org.niis.xroad.cs.admin.core.dataspace;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.exception.BadRequestException;
import org.niis.xroad.common.exception.ConflictException;
import org.niis.xroad.common.exception.NotFoundException;
import org.niis.xroad.cs.admin.api.domain.IssuerKey;
import org.niis.xroad.cs.admin.api.dto.BoundIssuer;
import org.niis.xroad.cs.admin.api.dto.HAConfigStatus;
import org.niis.xroad.cs.admin.api.service.DataspaceIssuerDidService;
import org.niis.xroad.cs.admin.api.service.IssuerKeyService;
import org.niis.xroad.cs.admin.api.service.IssuerSetUpLeaseService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

import static org.niis.xroad.common.core.exception.ErrorCode.NETWORK_ERROR;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_KEY_STORE_UNKNOWN;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_NOT_FOUND;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_OPERATION_IN_PROGRESS;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_SERVICE_REMOVED;
import static org.niis.xroad.cs.admin.api.service.DataspaceIssuerProvisioningService.ISSUER_PARTICIPANT_ID;
import static org.niis.xroad.cs.admin.api.service.IssuerSetUpLeaseService.LEASE_TTL_MARGIN;
import static org.niis.xroad.ds.identity.IssuerKeyStores.CENTRAL_SERVER_SECRET_STORE_ID;

@Slf4j
@Service
@RequiredArgsConstructor
public class IssuerKeyServiceImpl implements IssuerKeyService {

    private final IssuerProvisioningRpcClient issuerProvisioningRpcClient;
    private final IssuerProvisioningRpcChannelProperties issuerProvisioningRpcChannelProperties;
    private final IssuerSetUpLeaseService issuerSetUpLeaseService;
    private final DataspaceIssuerDidService dataspaceIssuerDidService;
    private final HAConfigStatus haConfigStatus;

    @Override
    public List<IssuerKey> listKeys(String participantId) {
        requireIssuer(participantId);
        return issuerProvisioningRpcClient.listKeys(participantId);
    }

    @Override
    public List<String> listKeyStores() {
        return List.of(CENTRAL_SERVER_SECRET_STORE_ID);
    }

    @Override
    public IssuerKey addKey(String participantId, String keyStoreId) {
        // TODO re-check this refusal once issuer purge and restore exist
        if (requireIssuer(participantId).stream().allMatch(BoundIssuer::removed)) {
            throw new ConflictException(ISSUER_SERVICE_REMOVED.build());
        }
        if (!CENTRAL_SERVER_SECRET_STORE_ID.equals(keyStoreId)) {
            throw new BadRequestException(ISSUER_KEY_STORE_UNKNOWN.build());
        }

        var node = haConfigStatus.getCurrentHaNodeName();
        if (!issuerSetUpLeaseService.tryAcquire(node, leaseTtl())) {
            throw new ConflictException(ISSUER_OPERATION_IN_PROGRESS.build());
        }
        var keepLease = false;
        try {
            return issuerProvisioningRpcClient.addKey(participantId, keyStoreId);
        } catch (XrdRuntimeException e) {
            keepLease = e.isCausedBy(NETWORK_ERROR);
            throw e;
        } finally {
            if (!keepLease) {
                releaseLease(node);
            }
        }
    }

    private List<BoundIssuer> requireIssuer(String participantId) {
        var boundIssuers = dataspaceIssuerDidService.findAllBound();
        if (!ISSUER_PARTICIPANT_ID.equals(participantId) || boundIssuers.isEmpty()) {
            throw new NotFoundException(ISSUER_NOT_FOUND.build());
        }
        return boundIssuers;
    }

    private Duration leaseTtl() {
        return Duration.ofMillis(issuerProvisioningRpcChannelProperties.deadlineAfter())
                .plus(LEASE_TTL_MARGIN);
    }

    private void releaseLease(String node) {
        try {
            issuerSetUpLeaseService.release(node);
        } catch (RuntimeException e) {
            log.warn("Could not release the issuer lease of node {}; it expires on its own", node, e);
        }
    }
}
