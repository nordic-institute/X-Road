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

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.core.exception.DeviationAware;
import org.niis.xroad.common.core.exception.ErrorCode;
import org.niis.xroad.common.core.exception.ErrorOrigin;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.exception.BadRequestException;
import org.niis.xroad.common.exception.ClientErrorException;
import org.niis.xroad.common.exception.ConflictException;
import org.niis.xroad.common.exception.NotFoundException;
import org.niis.xroad.cs.admin.api.domain.IssuerKey;
import org.niis.xroad.cs.admin.api.domain.IssuerKeyState;
import org.niis.xroad.cs.admin.api.dto.BoundIssuer;
import org.niis.xroad.cs.admin.api.dto.HAConfigStatus;
import org.niis.xroad.cs.admin.api.exception.ErrorMessage;
import org.niis.xroad.cs.admin.api.service.DataspaceIssuerDidService;
import org.niis.xroad.cs.admin.api.service.IssuerSetUpLeaseService;
import org.niis.xroad.cs.admin.core.exception.IssuerServiceUnavailableException;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_KEY_STORE_UNKNOWN;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_NOT_FOUND;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_OPERATION_IN_PROGRESS;
import static org.niis.xroad.cs.admin.api.exception.ErrorMessage.ISSUER_SERVICE_REMOVED;
import static org.niis.xroad.cs.admin.api.service.DataspaceIssuerProvisioningService.ISSUER_PARTICIPANT_ID;
import static org.niis.xroad.ds.identity.IssuerKeyStores.CENTRAL_SERVER_SECRET_STORE_ID;

@ExtendWith(MockitoExtension.class)
class IssuerKeyServiceImplTest {

    private static final String NODE = "node-a";
    private static final int DEADLINE_AFTER_MS = 60_000;
    private static final String ISSUER_DID = "did:web:issuer.example.com";
    private static final IssuerKey SIGNING_KEY =
            new IssuerKey("key-1", IssuerKeyState.SIGNING, Instant.ofEpochMilli(1_000), CENTRAL_SERVER_SECRET_STORE_ID);
    private static final IssuerKey NEW_KEY =
            new IssuerKey("key-2", IssuerKeyState.PUBLISHED, Instant.ofEpochMilli(2_000), CENTRAL_SERVER_SECRET_STORE_ID);

    @Mock
    private IssuerProvisioningRpcClient issuerProvisioningRpcClient;
    @Mock
    private IssuerProvisioningRpcChannelProperties issuerProvisioningRpcChannelProperties;
    @Mock
    private IssuerSetUpLeaseService issuerSetUpLeaseService;
    @Mock
    private DataspaceIssuerDidService dataspaceIssuerDidService;

    private IssuerKeyServiceImpl issuerKeyService;

    private final ListAppender<ILoggingEvent> logEvents = new ListAppender<>();
    private final Logger serviceLogger = (Logger) LoggerFactory.getLogger(IssuerKeyServiceImpl.class);
    private Level originalLogLevel;

    @BeforeEach
    void setUp() {
        issuerKeyService = new IssuerKeyServiceImpl(issuerProvisioningRpcClient, issuerProvisioningRpcChannelProperties,
                issuerSetUpLeaseService, dataspaceIssuerDidService, new HAConfigStatus(NODE, true));
        logEvents.start();
        originalLogLevel = serviceLogger.getLevel();
        serviceLogger.setLevel(Level.WARN);
        serviceLogger.addAppender(logEvents);
    }

    @AfterEach
    void tearDown() {
        serviceLogger.detachAppender(logEvents);
        serviceLogger.setLevel(originalLogLevel);
    }

    @Test
    void addKeyOfAnotherParticipantIsNotFoundAndMakesNoRpcCallAndTakesNoLease() {
        givenAnIssuerIsBound();

        assertRefused(() -> issuerKeyService.addKey("other", CENTRAL_SERVER_SECRET_STORE_ID), NotFoundException.class, ISSUER_NOT_FOUND);

        verifyNoInteractions(issuerProvisioningRpcClient, issuerSetUpLeaseService);
    }

    @Test
    void addKeyOfARemovedIssuerIsConflictAndMakesNoRpcCallAndTakesNoLease() {
        givenBoundIssuers(new BoundIssuer(ISSUER_DID, true), new BoundIssuer("did:web:old.example.com", true));

        assertRefused(() -> issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID),
                ConflictException.class, ISSUER_SERVICE_REMOVED);

        verifyNoInteractions(issuerProvisioningRpcClient, issuerSetUpLeaseService);
    }

    @Test
    void addKeyIsAllowedWhenOnlyOneOfTheBoundIssuersIsRemoved() {
        givenBoundIssuers(new BoundIssuer("did:web:old.example.com", true), new BoundIssuer(ISSUER_DID, false));
        givenTheLeaseIsFree();
        when(issuerProvisioningRpcClient.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).thenReturn(NEW_KEY);

        assertThat(issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).isEqualTo(NEW_KEY);
    }

    @Test
    void addKeyWithNoBoundIssuerIsNotFoundAndMakesNoRpcCallAndTakesNoLease() {
        when(dataspaceIssuerDidService.findAllBound()).thenReturn(List.of());

        assertRefused(() -> issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID),
                NotFoundException.class, ISSUER_NOT_FOUND);

        verifyNoInteractions(issuerProvisioningRpcClient, issuerSetUpLeaseService);
    }

    @Test
    void addKeyWithUnknownKeyStoreIsBadRequestAndMakesNoRpcCallAndTakesNoLease() {
        givenAnIssuerIsBound();

        assertRefused(() -> issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, "unknown-store"),
                BadRequestException.class, ISSUER_KEY_STORE_UNKNOWN);

        verifyNoInteractions(issuerProvisioningRpcClient, issuerSetUpLeaseService);
    }

    @Test
    void addKeyIsConflictWhenTheLeaseIsHeldAndNeverReleasesIt() {
        givenAnIssuerIsBound();
        givenTheLeaseIsHeld();

        assertRefused(() -> issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID),
                ConflictException.class, ISSUER_OPERATION_IN_PROGRESS);

        verify(issuerSetUpLeaseService, never()).release(any());
        verifyNoInteractions(issuerProvisioningRpcClient);
    }

    @Test
    void addKeyReturnsTheNewKeyAndReleasesTheLeaseOnlyAfterTheRpcReturns() {
        givenAnIssuerIsBound();
        givenTheLeaseIsFree();
        when(issuerProvisioningRpcClient.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).thenAnswer(_ -> {
            verify(issuerSetUpLeaseService, never()).release(any());
            return NEW_KEY;
        });

        assertThat(issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).isEqualTo(NEW_KEY);

        verify(issuerSetUpLeaseService).release(NODE);
    }

    static Stream<RuntimeException> failuresThatReleaseTheLease() {
        return Stream.of(
                new IllegalStateException("rpc failed"),
                XrdRuntimeException.systemException(ErrorCode.INTERNAL_ERROR).build(),
                new IssuerServiceUnavailableException(new IllegalStateException("connection refused")));
    }

    @ParameterizedTest
    @MethodSource("failuresThatReleaseTheLease")
    void addKeyReleasesTheLeaseWhenTheRpcFails(RuntimeException failure) {
        givenAnIssuerIsBound();
        givenTheLeaseIsFree();
        when(issuerProvisioningRpcClient.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).thenThrow(failure);

        assertThatThrownBy(() -> issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID))
                .isSameAs(failure);

        verify(issuerSetUpLeaseService).release(NODE);
    }

    @Test
    void addKeyKeepsTheLeaseWhenTheOutcomeIsUnknown() {
        var timeout = XrdRuntimeException.systemException(ErrorCode.NETWORK_ERROR)
                .origin(ErrorOrigin.DS_ISSUER_SERVICE)
                .build();
        givenAnIssuerIsBound();
        givenTheLeaseIsFree();
        when(issuerProvisioningRpcClient.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).thenThrow(timeout);

        assertThatThrownBy(() -> issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID))
                .isSameAs(timeout);

        verify(issuerSetUpLeaseService, never()).release(any());
    }

    @Test
    void addKeyReturnsTheNewKeyAndLogsWhenReleasingTheLeaseFails() {
        givenAnIssuerIsBound();
        givenTheLeaseIsFree();
        when(issuerProvisioningRpcClient.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).thenReturn(NEW_KEY);
        doThrow(new IllegalStateException("database down")).when(issuerSetUpLeaseService).release(NODE);

        assertThat(issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID)).isEqualTo(NEW_KEY);

        assertThat(logEvents.list).anySatisfy(event -> assertThat(event.getLevel()).isEqualTo(Level.WARN));
    }

    @ParameterizedTest
    @ValueSource(ints = {1_000, DEADLINE_AFTER_MS, 120_000})
    void addKeyLeaseLastsTheRpcDeadlineAndTheThirtySecondMargin(int deadlineAfterMs) {
        givenAnIssuerIsBound();
        givenTheLeaseIsFree(deadlineAfterMs);

        issuerKeyService.addKey(ISSUER_PARTICIPANT_ID, CENTRAL_SERVER_SECRET_STORE_ID);

        var ttl = ArgumentCaptor.forClass(Duration.class);
        verify(issuerSetUpLeaseService).tryAcquire(eq(NODE), ttl.capture());
        assertThat(ttl.getValue()).isEqualTo(Duration.ofMillis(deadlineAfterMs).plusSeconds(30));
    }

    @Test
    void listKeysOfAnotherParticipantIsNotFoundAndMakesNoRpcCall() {
        givenAnIssuerIsBound();

        assertRefused(() -> issuerKeyService.listKeys("other"), NotFoundException.class, ISSUER_NOT_FOUND);

        verifyNoInteractions(issuerProvisioningRpcClient);
    }

    @Test
    void listKeysWithNoBoundIssuerIsNotFoundAndMakesNoRpcCall() {
        when(dataspaceIssuerDidService.findAllBound()).thenReturn(List.of());

        assertRefused(() -> issuerKeyService.listKeys(ISSUER_PARTICIPANT_ID), NotFoundException.class, ISSUER_NOT_FOUND);

        verifyNoInteractions(issuerProvisioningRpcClient);
    }

    @Test
    void listKeysReturnsTheKeysOfTheIssuer() {
        givenAnIssuerIsBound();
        when(issuerProvisioningRpcClient.listKeys(ISSUER_PARTICIPANT_ID)).thenReturn(List.of(SIGNING_KEY));

        assertThat(issuerKeyService.listKeys(ISSUER_PARTICIPANT_ID)).containsExactly(SIGNING_KEY);
    }

    @Test
    void listKeysOfARemovedIssuerStillCallsTheIssuerService() {
        givenBoundIssuers(new BoundIssuer(ISSUER_DID, true));
        when(issuerProvisioningRpcClient.listKeys(ISSUER_PARTICIPANT_ID)).thenReturn(List.of(SIGNING_KEY));

        assertThat(issuerKeyService.listKeys(ISSUER_PARTICIPANT_ID)).containsExactly(SIGNING_KEY);
    }

    @Test
    void listKeyStoresReturnsExactlyTheCentralServerSecretStore() {
        assertThat(issuerKeyService.listKeyStores()).containsExactly(CENTRAL_SERVER_SECRET_STORE_ID);
    }

    private static void assertRefused(ThrowingCallable call, Class<? extends ClientErrorException> type, ErrorMessage expectedError) {
        assertThatThrownBy(call)
                .isInstanceOf(type)
                .isInstanceOfSatisfying(DeviationAware.class,
                        error -> assertThat(error.getErrorDeviation().code()).isEqualTo(expectedError.code()));
    }

    private void givenAnIssuerIsBound() {
        givenBoundIssuers(new BoundIssuer(ISSUER_DID, false));
    }

    private void givenBoundIssuers(BoundIssuer... boundIssuers) {
        when(dataspaceIssuerDidService.findAllBound()).thenReturn(List.of(boundIssuers));
    }

    private void givenTheLeaseIsFree() {
        givenTheLeaseIsFree(DEADLINE_AFTER_MS);
    }

    private void givenTheLeaseIsFree(int deadlineAfterMs) {
        when(issuerProvisioningRpcChannelProperties.deadlineAfter()).thenReturn(deadlineAfterMs);
        when(issuerSetUpLeaseService.tryAcquire(eq(NODE), any())).thenReturn(true);
    }

    private void givenTheLeaseIsHeld() {
        when(issuerProvisioningRpcChannelProperties.deadlineAfter()).thenReturn(DEADLINE_AFTER_MS);
        when(issuerSetUpLeaseService.tryAcquire(eq(NODE), any())).thenReturn(false);
    }
}
