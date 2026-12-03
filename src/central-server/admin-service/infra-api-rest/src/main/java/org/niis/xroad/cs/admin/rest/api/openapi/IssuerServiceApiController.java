/*
 * The MIT License
 * <p>
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 * <p>
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * <p>
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 * <p>
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.niis.xroad.cs.admin.rest.api.openapi;

import lombok.RequiredArgsConstructor;
import org.niis.xroad.common.exception.ConflictException;
import org.niis.xroad.cs.admin.api.domain.IssuerKey;
import org.niis.xroad.cs.admin.api.domain.IssuerServiceStatus;
import org.niis.xroad.cs.admin.api.dto.IssuerSetUpResult;
import org.niis.xroad.cs.admin.api.exception.ErrorMessage;
import org.niis.xroad.cs.admin.api.service.IssuerHostService;
import org.niis.xroad.cs.admin.api.service.IssuerKeyService;
import org.niis.xroad.cs.admin.api.service.IssuerServiceStatusService;
import org.niis.xroad.cs.admin.api.service.IssuerSetUpService;
import org.niis.xroad.cs.openapi.IssuerServiceApi;
import org.niis.xroad.cs.openapi.model.CanSignCauseDto;
import org.niis.xroad.cs.openapi.model.IssuerKeyAddDto;
import org.niis.xroad.cs.openapi.model.IssuerKeyDto;
import org.niis.xroad.cs.openapi.model.IssuerKeyStateDto;
import org.niis.xroad.cs.openapi.model.IssuerServiceHostDto;
import org.niis.xroad.cs.openapi.model.IssuerServiceOverallStatusDto;
import org.niis.xroad.cs.openapi.model.IssuerServiceStateDto;
import org.niis.xroad.cs.openapi.model.KeyStoreDto;
import org.niis.xroad.restapi.config.audit.AuditDataHelper;
import org.niis.xroad.restapi.config.audit.AuditEventMethod;
import org.niis.xroad.restapi.config.audit.RestApiAuditEvent;
import org.niis.xroad.restapi.config.audit.RestApiAuditProperty;
import org.niis.xroad.restapi.openapi.ControllerUtil;
import org.niis.xroad.restapi.util.FormatUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping(ControllerUtil.API_V1_PREFIX)
@PreAuthorize("denyAll")
@RequiredArgsConstructor
public class IssuerServiceApiController implements IssuerServiceApi {

    private final IssuerHostService issuerHostService;
    private final IssuerServiceStatusService issuerServiceStatusService;
    private final IssuerSetUpService issuerSetUpService;
    private final IssuerKeyService issuerKeyService;
    private final AuditDataHelper auditDataHelper;

    @Override
    @PreAuthorize("hasAuthority('VIEW_SYSTEM_SETTINGS')")
    public ResponseEntity<IssuerServiceStateDto> getIssuerServiceState() {
        var status = issuerServiceStatusService.getStatus();
        return ResponseEntity.ok(applyStatus(toDto(status.host(), status.didBound()), status));
    }

    @Override
    @PreAuthorize("hasAuthority('EDIT_ISSUER_SERVICE_HOST')")
    @AuditEventMethod(event = RestApiAuditEvent.EDIT_ISSUER_SERVICE_HOST)
    public ResponseEntity<IssuerServiceStateDto> setIssuerServiceHost(IssuerServiceHostDto issuerServiceHost) {
        auditDataHelper.put(RestApiAuditProperty.ISSUER_SERVICE_HOST, issuerServiceHost.getHost());
        issuerHostService.setHost(issuerServiceHost.getHost());
        var status = issuerServiceStatusService.getStatus();
        return ResponseEntity.ok(applyStatus(toDto(status.host(), status.didBound()), status));
    }

    @Override
    @PreAuthorize("hasAuthority('INITIALIZE_ISSUER_SERVICE')")
    @AuditEventMethod(event = RestApiAuditEvent.INITIALIZE_ISSUER_SERVICE)
    public ResponseEntity<Void> initializeIssuerService() {
        return switch (issuerSetUpService.start()) {
            case IssuerSetUpResult.Accepted() -> ResponseEntity.accepted().build();
            case IssuerSetUpResult.Refused(var cause) -> throw refusalException(cause);
        };
    }

    @Override
    @PreAuthorize("hasAuthority('VIEW_ISSUER_KEYS')")
    public ResponseEntity<List<IssuerKeyDto>> getIssuerKeys(String participantId) {
        return ResponseEntity.ok(issuerKeyService.listKeys(participantId).stream()
                .map(IssuerServiceApiController::toDto)
                .toList());
    }

    @Override
    @PreAuthorize("hasAuthority('GENERATE_ISSUER_KEY')")
    @AuditEventMethod(event = RestApiAuditEvent.GENERATE_ISSUER_KEY)
    public ResponseEntity<IssuerKeyDto> addIssuerKey(String participantId, IssuerKeyAddDto issuerKeyAdd) {
        auditDataHelper.put(RestApiAuditProperty.KEY_STORE_ID, issuerKeyAdd.getKeyStoreId());
        var key = issuerKeyService.addKey(participantId, issuerKeyAdd.getKeyStoreId());
        auditDataHelper.put(RestApiAuditProperty.KEY_ID, key.keyId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(key));
    }

    @Override
    @PreAuthorize("hasAuthority('VIEW_ISSUER_KEYS')")
    public ResponseEntity<List<KeyStoreDto>> getKeyStores() {
        return ResponseEntity.ok(issuerKeyService.listKeyStores().stream()
                .map(id -> new KeyStoreDto().id(id))
                .toList());
    }

    private static IssuerKeyDto toDto(IssuerKey key) {
        return new IssuerKeyDto()
                .keyId(key.keyId())
                .state(IssuerKeyStateDto.valueOf(key.state().name()))
                .generatedAt(FormatUtils.fromInstantToOffsetDateTime(key.generatedAt()))
                .keyStoreId(key.keyStoreId());
    }

    private static ConflictException refusalException(IssuerSetUpResult.Cause cause) {
        return switch (cause) {
            case ALREADY_SET_UP -> new ConflictException(ErrorMessage.ISSUER_SERVICE_ALREADY_BOUND.build());
            case HOST_NOT_SET -> new ConflictException(ErrorMessage.ISSUER_SERVICE_HOST_NOT_SET.build());
            case CERTIFICATE_NOT_READY -> new ConflictException(ErrorMessage.ISSUER_SERVICE_CERTIFICATE_NOT_READY.build());
            case ALREADY_RUNNING -> new ConflictException(ErrorMessage.ISSUER_SERVICE_ALREADY_RUNNING.build());
            case ISSUER_SERVICE_REMOVED -> new ConflictException(ErrorMessage.ISSUER_SERVICE_REMOVED.build());
        };
    }

    private static IssuerServiceStateDto toDto(String host, boolean bound) {
        return new IssuerServiceStateDto()
                .host(host)
                .bound(bound);
    }

    private static IssuerServiceStateDto applyStatus(IssuerServiceStateDto dto, IssuerServiceStatus status) {
        return dto
                .hostSet(status.hostSet())
                .certificateReady(status.certificateReady())
                .runInProgress(status.runInProgress())
                .didToBind(status.didToBind())
                .boundDid(status.boundDid())
                .canSign(status.canSign())
                .canSignCause(status.canSignCause() == null ? null : CanSignCauseDto.valueOf(status.canSignCause().name()))
                .status(IssuerServiceOverallStatusDto.valueOf(status.overall().name()));
    }
}
