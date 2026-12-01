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
package org.niis.xroad.cs.admin.core.service.managementrequest;

import ee.ria.xroad.common.identifier.ClientId;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.niis.xroad.common.exception.BadRequestException;
import org.niis.xroad.common.exception.ConflictException;
import org.niis.xroad.common.exception.InternalServerErrorException;
import org.niis.xroad.common.exception.NotFoundException;
import org.niis.xroad.common.managementrequest.model.ManagementRequestType;
import org.niis.xroad.cs.admin.api.domain.ManagementRequestStatus;
import org.niis.xroad.cs.admin.api.domain.ManagementRequestView;
import org.niis.xroad.cs.admin.api.domain.ManagementRequestView.MemberDidRegistrationValues;
import org.niis.xroad.cs.admin.api.domain.ManagementRequestView.SystemDidRegistrationValues;
import org.niis.xroad.cs.admin.api.domain.Origin;
import org.niis.xroad.cs.admin.api.domain.Request;
import org.niis.xroad.cs.admin.api.paging.Page;
import org.niis.xroad.cs.admin.api.paging.PageRequestDto;
import org.niis.xroad.cs.admin.api.service.ManagementRequestService;
import org.niis.xroad.cs.admin.core.converter.PageConverter;
import org.niis.xroad.cs.admin.core.converter.PageRequestDtoConverter;
import org.niis.xroad.cs.admin.core.entity.MemberDidRegistrationRequestEntity;
import org.niis.xroad.cs.admin.core.entity.RequestEntity;
import org.niis.xroad.cs.admin.core.entity.RequestWithProcessingEntity;
import org.niis.xroad.cs.admin.core.entity.SystemDidRegistrationRequestEntity;
import org.niis.xroad.cs.admin.core.entity.converter.DidBatchJson;
import org.niis.xroad.cs.admin.core.entity.mapper.ManagementRequestViewMapper;
import org.niis.xroad.cs.admin.core.entity.mapper.RequestMapper;
import org.niis.xroad.cs.admin.core.repository.ManagementRequestViewRepository;
import org.niis.xroad.cs.admin.core.repository.RequestRepository;
import org.niis.xroad.cs.admin.core.repository.XRoadMemberRepository;
import org.niis.xroad.cs.admin.core.repository.paging.StableSortHelper;
import org.niis.xroad.restapi.config.audit.AuditEventHelper;
import org.niis.xroad.restapi.converter.ClientIdConverter;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.MR_INVALID_STATE;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.MR_NOT_FOUND;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.MR_NOT_SUPPORTED;
import static org.niis.xroad.restapi.config.audit.RestApiAuditEvent.DECLINE_MANAGEMENT_REQUEST;

/**
 * Implements the management request services shared by all request types and the details view of
 * DID registration requests.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ManagementRequestServiceImpl implements ManagementRequestService {
    private static final EnumSet<ManagementRequestStatus> REVOCABLE_MR_STATUSES = EnumSet.of(
            ManagementRequestStatus.WAITING,
            ManagementRequestStatus.SUBMITTED_FOR_APPROVAL);
    private static final EnumSet<ManagementRequestType> DID_REQUEST_TYPES = EnumSet.of(
            ManagementRequestType.SYSTEM_DID_REGISTRATION_REQUEST,
            ManagementRequestType.MEMBER_DID_REGISTRATION_REQUEST);

    private final RequestRepository<RequestEntity> requests;
    private final XRoadMemberRepository members;
    private final ManagementRequestViewRepository managementRequestViewRepository;
    private final List<RequestHandler<? extends Request>> handlers;
    private final RequestMapper requestMapper;
    private final ManagementRequestViewMapper viewMapper;
    private final PageRequestDtoConverter pageRequestDtoConverter;
    private final PageConverter pageConverter;
    private final StableSortHelper stableSortHelper;
    private final AuditEventHelper auditEventHelper;
    private final ClientIdConverter clientIdConverter;

    /**
     * Get a management request
     * @param id request id
     */
    @Override
    public Optional<Request> getRequest(int id) {
        return requests.findById(id)
                .map(requestMapper::toTarget);
    }

    @Override
    public ManagementRequestView getRequestView(int requestId) {
        var view = managementRequestViewRepository.findById(requestId)
                .map(viewMapper::toTarget)
                .orElseThrow(() -> new NotFoundException(MR_NOT_FOUND.build()));
        if (DID_REQUEST_TYPES.contains(view.getType())) {
            requests.findById(requestId).ifPresent(request -> setDidDetails(view, request));
        }
        return view;
    }

    private void setDidDetails(ManagementRequestView view, RequestEntity request) {
        if (request instanceof SystemDidRegistrationRequestEntity system) {
            Optional.ofNullable(system.getRequestData())
                    .map(pair -> new SystemDidRegistrationValues(pair.systemDid(), pair.dspBaseUrl()))
                    .ifPresent(view::setSystemDidRegistration);
        } else if (request instanceof MemberDidRegistrationRequestEntity member) {
            Optional.ofNullable(member.getRequestData())
                    .map(entries -> new MemberDidRegistrationValues(
                            MemberDidRegistrationDetailsAssembler.assemble(entries, member.getResponseData(), memberNames(entries))))
                    .ifPresent(view::setMemberDidRegistration);
        }
    }

    private Map<String, String> memberNames(List<DidBatchJson.Entry> entries) {
        var memberIdByEntryId = entries.stream()
                .map(DidBatchJson.Entry::memberId)
                .distinct()
                .collect(Collectors.toMap(Function.identity(), this::toMemberId));
        var nameByMemberId = members.findMemberNames(memberIdByEntryId.values());
        var names = new HashMap<String, String>();
        memberIdByEntryId.forEach((entryId, memberId) -> {
            var name = nameByMemberId.get(memberId);
            if (name != null) {
                names.put(entryId, name);
            }
        });
        return names;
    }

    private ClientId toMemberId(String encodedId) {
        return clientIdConverter.convertId(encodedId).getMemberId();
    }

    @Override
    public ManagementRequestType getRequestType(int id) {
        return requests.findById(id)
                .map(RequestEntity::getManagementRequestType)
                .orElseThrow(() -> new NotFoundException(MR_NOT_FOUND.build()));
    }

    /**
     * Find management requests matching criteria.
     */
    @Override
    public Page<ManagementRequestView> findRequests(
            ManagementRequestService.Criteria filter,
            PageRequestDto pageRequest) {
        var pageable = stableSortHelper.addSecondaryIdSort(pageRequestDtoConverter.convert(pageRequest));
        var result = managementRequestViewRepository.findAll(filter, pageable).map(viewMapper::toTarget);

        return pageConverter.convert(result);
    }

    /**
     * Add new management request
     */
    @Override
    public <T extends Request> T add(T request) {
        return dispatch(handler -> this.doAdd(handler, request));
    }

    /**
     * Approve pending management request
     * @param requestId request id to approve
     */
    @Override
    public <T extends Request> T approve(int requestId) {
        var request = findRequest(requestId);
        return (T) dispatch(handler -> this.doApprove(handler, requestMapper.toTarget(request)));
    }

    /**
     * Revoke (decline) pending management request
     * @param requestId request id to revoke
     */
    @Override
    public void revoke(Integer requestId) {
        var request = findRequest(requestId);

        if (request instanceof RequestWithProcessingEntity requestWithProcessingEntity) {
            var processing = requestWithProcessingEntity.getRequestProcessing();
            if (!REVOCABLE_MR_STATUSES.contains(processing.getStatus())) {
                throw new BadRequestException(MR_INVALID_STATE.build());
            }

            if (processing.getRequests().size() == 1 && request.getOrigin() == Origin.CENTER) {
                processing.setStatus(ManagementRequestStatus.REVOKED);
            } else {
                processing.setStatus(ManagementRequestStatus.DECLINED);
                auditEventHelper.changeRequestScopedEvent(DECLINE_MANAGEMENT_REQUEST);
            }
            requests.save(request);
        } else {
            // should not happen since simple requests can not be pending
            throw new ConflictException(MR_NOT_SUPPORTED.build());
        }
    }

    private <T extends RequestEntity> T findRequest(int requestId) {
        return (T) requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException(MR_NOT_FOUND.build()));
    }

    /*
     * Dispatches request to handlers, returns the response of the first
     * handler that can handle the request.
     */
    private <T extends Request> T dispatch(Function<RequestHandler<Request>, Optional<T>> operation) {
        return handlers.stream()
                .map(handler -> (RequestHandler<Request>) handler)
                .map(operation)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .orElseThrow(() -> new InternalServerErrorException(MR_NOT_SUPPORTED.build()));
    }

    /*
     * Some generics wrangling to work around type erasure,
     * and to refine wildcards to type parameters.
     */
    private <T extends Request> Optional<T> doApprove(RequestHandler<Request> handler, T request) {
        return handler.narrow(request).map(handler::approve).map(r -> (T) r);
    }

    private <T extends Request> Optional<T> doAdd(RequestHandler<Request> handler, T request) {
        return handler.narrow(request).map(r -> {
            T response = (T) handler.add((T) r);
            if (handler.canAutoApprove(response)) {
                response = (T) handler.approve(response);
            }
            return response;
        });
    }
}
