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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.exception.BadRequestException;
import org.niis.xroad.common.exception.ConflictException;
import org.niis.xroad.cs.admin.api.domain.CanSignCause;
import org.niis.xroad.cs.admin.api.domain.IssuerKey;
import org.niis.xroad.cs.admin.api.domain.IssuerKeyState;
import org.niis.xroad.cs.admin.api.domain.IssuerServiceStatus;
import org.niis.xroad.cs.admin.api.dto.IssuerHostState;
import org.niis.xroad.cs.admin.api.dto.IssuerSetUpResult;
import org.niis.xroad.cs.admin.api.exception.ErrorMessage;
import org.niis.xroad.cs.admin.api.service.IssuerHostService;
import org.niis.xroad.cs.admin.api.service.IssuerKeyService;
import org.niis.xroad.cs.admin.api.service.IssuerServiceStatusService;
import org.niis.xroad.cs.admin.api.service.IssuerSetUpService;
import org.niis.xroad.cs.openapi.model.CanSignCauseDto;
import org.niis.xroad.cs.openapi.model.IssuerKeyAddDto;
import org.niis.xroad.cs.openapi.model.IssuerKeyDto;
import org.niis.xroad.cs.openapi.model.IssuerKeyStateDto;
import org.niis.xroad.cs.openapi.model.IssuerServiceHostDto;
import org.niis.xroad.cs.openapi.model.IssuerServiceOverallStatusDto;
import org.niis.xroad.restapi.config.audit.AuditDataHelper;
import org.niis.xroad.restapi.config.audit.AuditEventMethod;
import org.niis.xroad.restapi.config.audit.RestApiAuditEvent;
import org.niis.xroad.restapi.config.audit.RestApiAuditProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IssuerServiceApiControllerTest {

    @Mock
    private IssuerHostService issuerHostService;
    @Mock
    private IssuerServiceStatusService issuerServiceStatusService;
    @Mock
    private IssuerSetUpService issuerSetUpService;
    @Mock
    private IssuerKeyService issuerKeyService;
    @Mock
    private AuditDataHelper auditDataHelper;

    @InjectMocks
    private IssuerServiceApiController issuerServiceApiController;

    @Test
    void getIssuerServiceStateReturnsTheCurrentState() {
        when(issuerServiceStatusService.getStatus()).thenReturn(notConfiguredStatus("cs.example.org"));

        var response = issuerServiceApiController.getIssuerServiceState();

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getHost()).isEqualTo("cs.example.org");
        assertThat(response.getBody().getBound()).isFalse();
        verifyNoInteractions(issuerHostService);
    }

    @Test
    void getIssuerServiceStateMapsEveryStatusField() {
        when(issuerServiceStatusService.getStatus()).thenReturn(new IssuerServiceStatus(
                "cs.example.org", true, true, false, "did:example:to-bind", true, "did:example:bound", false,
                CanSignCause.DID_MISMATCH, IssuerServiceStatus.Overall.FAILED));

        var body = issuerServiceApiController.getIssuerServiceState().getBody();

        assertThat(body).isNotNull();
        assertThat(body.getHost()).isEqualTo("cs.example.org");
        assertThat(body.getBound()).isTrue();
        assertThat(body.getHostSet()).isTrue();
        assertThat(body.getCertificateReady()).isTrue();
        assertThat(body.getRunInProgress()).isFalse();
        assertThat(body.getDidToBind()).isEqualTo("did:example:to-bind");
        assertThat(body.getBoundDid()).isEqualTo("did:example:bound");
        assertThat(body.getCanSign()).isFalse();
        assertThat(body.getCanSignCause()).isEqualTo(CanSignCauseDto.DID_MISMATCH);
        assertThat(body.getStatus()).isEqualTo(IssuerServiceOverallStatusDto.FAILED);
        verifyNoInteractions(issuerHostService);
    }

    @Test
    void getIssuerServiceStateMapsAnAbsentCauseAndAnAbsentDidToBind() {
        when(issuerServiceStatusService.getStatus()).thenReturn(notConfiguredStatus(null));

        var body = issuerServiceApiController.getIssuerServiceState().getBody();

        assertThat(body).isNotNull();
        assertThat(body.getHost()).isNull();
        assertThat(body.getDidToBind()).isNull();
        assertThat(body.getBoundDid()).isNull();
        assertThat(body.getCanSignCause()).isNull();
        assertThat(body.getStatus()).isEqualTo(IssuerServiceOverallStatusDto.NOT_CONFIGURED);
    }

    @Test
    void settingADifferentHostIsReflectedByTheNextGet() {
        when(issuerServiceStatusService.getStatus()).thenReturn(notConfiguredStatus("first.example.org"));
        assertThat(issuerServiceApiController.getIssuerServiceState().getBody().getHost()).isEqualTo("first.example.org");

        when(issuerHostService.setHost("second.example.org")).thenReturn(new IssuerHostState("second.example.org", false));
        issuerServiceApiController.setIssuerServiceHost(new IssuerServiceHostDto().host("second.example.org"));

        when(issuerServiceStatusService.getStatus()).thenReturn(notConfiguredStatus("second.example.org"));
        var response = issuerServiceApiController.getIssuerServiceState();

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getHost()).isEqualTo("second.example.org");
        assertThat(response.getBody().getBound()).isFalse();
    }

    private static IssuerServiceStatus notConfiguredStatus(String host) {
        return new IssuerServiceStatus(host, false, false, false, null, false, null, false, null,
                IssuerServiceStatus.Overall.NOT_CONFIGURED);
    }

    @Test
    void setIssuerServiceHostAuditsTheNewHostAndStoresIt() {
        when(issuerHostService.setHost("cs.example.org")).thenReturn(new IssuerHostState("cs.example.org", false));
        when(issuerServiceStatusService.getStatus()).thenReturn(notConfiguredStatus("cs.example.org"));

        var response = issuerServiceApiController.setIssuerServiceHost(new IssuerServiceHostDto().host("cs.example.org"));

        verify(auditDataHelper).put(RestApiAuditProperty.ISSUER_SERVICE_HOST, "cs.example.org");
        verify(issuerHostService).setHost("cs.example.org");
        verifyNoMoreInteractions(auditDataHelper);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getHost()).isEqualTo("cs.example.org");
        assertThat(response.getBody().getBound()).isFalse();
    }

    @Test
    void setIssuerServiceHostReturnsTheStatusAfterTheChange() {
        when(issuerHostService.setHost("cs.example.org")).thenReturn(new IssuerHostState("cs.example.org", false));
        when(issuerServiceStatusService.getStatus()).thenReturn(new IssuerServiceStatus("cs.example.org", true, false, false,
                "did:web:cs.example.org%3A6183:issuer", false, null, false, null,
                IssuerServiceStatus.Overall.WAITING_FOR_CERTIFICATE));

        var response = issuerServiceApiController.setIssuerServiceHost(new IssuerServiceHostDto().host("cs.example.org"));

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getHostSet()).isTrue();
        assertThat(response.getBody().getCertificateReady()).isFalse();
        assertThat(response.getBody().getRunInProgress()).isFalse();
        assertThat(response.getBody().getDidToBind()).isEqualTo("did:web:cs.example.org%3A6183:issuer");
        assertThat(response.getBody().getCanSign()).isFalse();
        assertThat(response.getBody().getCanSignCause()).isNull();
        assertThat(response.getBody().getStatus()).isEqualTo(IssuerServiceOverallStatusDto.WAITING_FOR_CERTIFICATE);
    }

    @Test
    void setIssuerServiceHostReturnsTheHostAndBoundFromTheStatusWhenTheyDisagreeWithSetHost() {
        when(issuerHostService.setHost("cs.example.org")).thenReturn(new IssuerHostState("stale.example.org", true));
        when(issuerServiceStatusService.getStatus()).thenReturn(notConfiguredStatus("cs.example.org"));

        var response = issuerServiceApiController.setIssuerServiceHost(new IssuerServiceHostDto().host("cs.example.org"));

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getHost()).isEqualTo("cs.example.org");
        assertThat(response.getBody().getBound()).isFalse();
    }

    @Test
    void setIssuerServiceHostAuditsTheRejectedHostAndPropagatesTheException() {
        when(issuerHostService.setHost("not a valid host"))
                .thenThrow(new BadRequestException(ErrorMessage.INVALID_DNS_NAME.build()));
        var rejectedHost = new IssuerServiceHostDto().host("not a valid host");

        assertThatThrownBy(() -> issuerServiceApiController.setIssuerServiceHost(rejectedHost))
                .isInstanceOf(BadRequestException.class);

        verify(auditDataHelper).put(RestApiAuditProperty.ISSUER_SERVICE_HOST, "not a valid host");
        verifyNoMoreInteractions(auditDataHelper);
    }

    @Test
    void getIssuerKeysMapsEveryStateKeyIdKeyStoreIdAndGenerationInstant() {
        var signingAt = Instant.parse("2026-01-02T03:04:05.123Z");
        var publishedAt = Instant.parse("2026-02-03T04:05:06.456Z");
        var retiredAt = Instant.parse("2026-03-04T05:06:07.789Z");
        when(issuerKeyService.listKeys("issuer")).thenReturn(List.of(
                new IssuerKey("signing-key", IssuerKeyState.SIGNING, signingAt, "store-a"),
                new IssuerKey("published-key", IssuerKeyState.PUBLISHED, publishedAt, "store-b"),
                new IssuerKey("retired-key", IssuerKeyState.RETIRED, retiredAt, "store-c")));

        var response = issuerServiceApiController.getIssuerKeys("issuer");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(
                new IssuerKeyDto().keyId("signing-key").state(IssuerKeyStateDto.SIGNING)
                        .generatedAt(signingAt.atOffset(ZoneOffset.UTC)).keyStoreId("store-a"),
                new IssuerKeyDto().keyId("published-key").state(IssuerKeyStateDto.PUBLISHED)
                        .generatedAt(publishedAt.atOffset(ZoneOffset.UTC)).keyStoreId("store-b"),
                new IssuerKeyDto().keyId("retired-key").state(IssuerKeyStateDto.RETIRED)
                        .generatedAt(retiredAt.atOffset(ZoneOffset.UTC)).keyStoreId("store-c"));
    }

    @Test
    void addIssuerKeyAuditsTheKeyStoreIdAndTheNewKeyIdAndReturnsItAsCreated() {
        var generatedAt = Instant.parse("2026-02-03T04:05:06.456Z");
        when(issuerKeyService.addKey("issuer", "store-a")).thenReturn(
                new IssuerKey("did:example:issuer#key-2", IssuerKeyState.PUBLISHED, generatedAt, "store-a"));

        var response = issuerServiceApiController.addIssuerKey("issuer", new IssuerKeyAddDto().keyStoreId("store-a"));

        verify(auditDataHelper).put(RestApiAuditProperty.KEY_STORE_ID, "store-a");
        verify(auditDataHelper).put(RestApiAuditProperty.KEY_ID, "did:example:issuer#key-2");
        verifyNoMoreInteractions(auditDataHelper);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(
                new IssuerKeyDto().keyId("did:example:issuer#key-2").state(IssuerKeyStateDto.PUBLISHED)
                        .generatedAt(generatedAt.atOffset(ZoneOffset.UTC)).keyStoreId("store-a"));
    }

    @Test
    void addIssuerKeyPropagatesARefusalAndAuditsTheKeyStoreIdWithoutAKeyId() {
        when(issuerKeyService.addKey("issuer", "store-a"))
                .thenThrow(new ConflictException(ErrorMessage.ISSUER_OPERATION_IN_PROGRESS.build()));
        var keyAdd = new IssuerKeyAddDto().keyStoreId("store-a");

        assertThatThrownBy(() -> issuerServiceApiController.addIssuerKey("issuer", keyAdd))
                .isInstanceOf(ConflictException.class);

        verify(auditDataHelper).put(RestApiAuditProperty.KEY_STORE_ID, "store-a");
        verifyNoMoreInteractions(auditDataHelper);
    }

    @Test
    void listingIssuerKeysNeedsTheViewIssuerKeysPermission() throws NoSuchMethodException {
        var method = IssuerServiceApiController.class.getMethod("getIssuerKeys", String.class);

        assertThat(method.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('VIEW_ISSUER_KEYS')");
    }

    @Test
    void listingKeyStoresNeedsTheViewIssuerKeysPermission() throws NoSuchMethodException {
        var method = IssuerServiceApiController.class.getMethod("getKeyStores");

        assertThat(method.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('VIEW_ISSUER_KEYS')");
    }

    @Test
    void addingAnIssuerKeyNeedsTheGenerateIssuerKeyPermissionAndIsAudited() throws NoSuchMethodException {
        var method = IssuerServiceApiController.class.getMethod("addIssuerKey", String.class, IssuerKeyAddDto.class);

        assertThat(method.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('GENERATE_ISSUER_KEY')");
        assertThat(method.getAnnotation(AuditEventMethod.class).event()).isEqualTo(RestApiAuditEvent.GENERATE_ISSUER_KEY);
    }

    @Test
    void initializeIssuerServiceReturnsAcceptedWhenTheServiceAccepts() {
        when(issuerSetUpService.start()).thenReturn(new IssuerSetUpResult.Accepted());

        var response = issuerServiceApiController.initializeIssuerService();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    }

    @Test
    void initializeIssuerServicePropagatesTheAlreadySetUpCauseAsConflict() {
        when(issuerSetUpService.start()).thenReturn(new IssuerSetUpResult.Refused(IssuerSetUpResult.Cause.ALREADY_SET_UP));

        assertThatThrownBy(issuerServiceApiController::initializeIssuerService)
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((ConflictException) e).getErrorDeviation().code())
                        .isEqualTo(ErrorMessage.ISSUER_SERVICE_ALREADY_BOUND.code()));
    }

    @Test
    void initializeIssuerServicePropagatesTheHostNotSetCauseAsConflict() {
        when(issuerSetUpService.start()).thenReturn(new IssuerSetUpResult.Refused(IssuerSetUpResult.Cause.HOST_NOT_SET));

        assertThatThrownBy(issuerServiceApiController::initializeIssuerService)
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((ConflictException) e).getErrorDeviation().code())
                        .isEqualTo(ErrorMessage.ISSUER_SERVICE_HOST_NOT_SET.code()));
    }

    @Test
    void initializeIssuerServicePropagatesTheCertificateNotReadyCauseAsConflict() {
        when(issuerSetUpService.start()).thenReturn(new IssuerSetUpResult.Refused(IssuerSetUpResult.Cause.CERTIFICATE_NOT_READY));

        assertThatThrownBy(issuerServiceApiController::initializeIssuerService)
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((ConflictException) e).getErrorDeviation().code())
                        .isEqualTo(ErrorMessage.ISSUER_SERVICE_CERTIFICATE_NOT_READY.code()));
    }

    @Test
    void initializeIssuerServicePropagatesTheAlreadyRunningCauseAsConflict() {
        when(issuerSetUpService.start()).thenReturn(new IssuerSetUpResult.Refused(IssuerSetUpResult.Cause.ALREADY_RUNNING));

        assertThatThrownBy(issuerServiceApiController::initializeIssuerService)
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((ConflictException) e).getErrorDeviation().code())
                        .isEqualTo(ErrorMessage.ISSUER_SERVICE_ALREADY_RUNNING.code()));
    }

    @Test
    void initializeIssuerServicePropagatesTheRemovedCauseAsConflict() {
        when(issuerSetUpService.start()).thenReturn(new IssuerSetUpResult.Refused(IssuerSetUpResult.Cause.ISSUER_SERVICE_REMOVED));

        assertThatThrownBy(issuerServiceApiController::initializeIssuerService)
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((ConflictException) e).getErrorDeviation().code())
                        .isEqualTo(ErrorMessage.ISSUER_SERVICE_REMOVED.code()));
    }
}
