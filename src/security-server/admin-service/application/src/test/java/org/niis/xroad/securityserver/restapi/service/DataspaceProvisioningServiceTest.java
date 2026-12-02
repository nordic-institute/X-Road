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
package org.niis.xroad.securityserver.restapi.service;

import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.SecurityServerId;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.apicatalog.did.Did;
import io.grpc.Status;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.core.exception.ErrorCode;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.identifiers.jpa.ClientIdEntityFactory;
import org.niis.xroad.ds.identity.ParticipantIdentifierScheme;
import org.niis.xroad.edc.identityhub.provisioning.proto.CredentialState;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties.Dataspace;
import org.niis.xroad.securityserver.restapi.repository.ClientRepository;
import org.niis.xroad.securityserver.restapi.repository.DsParticipantRepository;
import org.niis.xroad.securityserver.restapi.repository.ServerConfRepository;
import org.niis.xroad.securityserver.restapi.service.DataspaceProvisioningService.CredentialStatus;
import org.niis.xroad.securityserver.restapi.service.DataspaceProvisioningService.IdentityStatus;
import org.niis.xroad.securityserver.restapi.service.DataspaceProvisioningService.ParticipantContext;
import org.niis.xroad.securityserver.restapi.service.DataspaceProvisioningService.ParticipantKind;
import org.niis.xroad.securityserver.restapi.service.IdentityHubProvisioningClient.CreateParticipantContextRequest;
import org.niis.xroad.serverconf.impl.entity.ClientEntity;
import org.niis.xroad.serverconf.impl.entity.DsParticipantEntity;
import org.niis.xroad.serverconf.impl.entity.ServerConfEntity;
import org.niis.xroad.serverconf.impl.ownserver.OwnSecurityServerResolver;
import org.niis.xroad.serverconf.model.Client;
import org.niis.xroad.serverconf.model.ParticipantState;
import org.niis.xroad.serverconf.model.ParticipantType;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataspaceProvisioningServiceTest {

    private static final String INSTANCE_IDENTIFIER = "TEST";
    private static final String PARTICIPANT_ID = "test-participant";
    private static final String HUB_REQUESTED = "REQUESTED";
    private static final String HUB_DOWN = "identity hub down";

    private static final ClientId OWNER = ClientId.Conf.create("TEST", "ORG", "OWNER");
    private static final ClientId MEMBER = ClientId.Conf.create("TEST", "ORG", "MEMBER");
    private static final ClientId OTHER_MEMBER = ClientId.Conf.create("TEST", "ORG", "OTHER");
    private static final SecurityServerId.Conf SERVER_ID = SecurityServerId.Conf.create(OWNER, "SS0");
    private static final String HOLDER_PID_SLOT0 = holderPidBase(PARTICIPANT_ID, OWNER, "SS0");
    private static final String HOLDER_PID_SLOT1 = HOLDER_PID_SLOT0 + "-1";
    private static final String HOLDER_PID_SLOT2 = HOLDER_PID_SLOT0 + "-2";
    private static final String SS_ADDRESS = "ss.example.test";
    private static final String SS_HOST = SS_ADDRESS + ":7183";

    private static final ParticipantContext MEMBER_CONTEXT =
            new ParticipantContext(ParticipantIdentifierScheme.memberCtxId(MEMBER), ParticipantKind.MEMBER, MEMBER);
    private static final ParticipantContext GENERIC_CONTEXT =
            new ParticipantContext(PARTICIPANT_ID, ParticipantKind.MEMBER, OWNER);
    private static final ParticipantContext SYSTEM_CONTEXT =
            new ParticipantContext(ParticipantIdentifierScheme.SYSTEM_SEGMENT, ParticipantKind.SYSTEM, OWNER);
    private static final ParticipantContext SYSTEM_CONTEXT_OTHER_OWNER =
            new ParticipantContext(ParticipantIdentifierScheme.SYSTEM_SEGMENT, ParticipantKind.SYSTEM, OTHER_MEMBER);
    private static final ParticipantContext SYSTEM_CONTEXT_NO_OWNER =
            new ParticipantContext(ParticipantIdentifierScheme.SYSTEM_SEGMENT, ParticipantKind.SYSTEM, null);

    @Mock
    private AdminServiceProperties adminServiceProperties;
    @Mock
    private Dataspace dataspace;
    @Mock
    private IdentityHubProvisioningClient identityHubClient;
    @Mock
    private ControlPlaneProvisioningClient controlPlaneClient;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private ServerConfRepository serverConfRepository;
    @Mock
    private DsParticipantRepository dsParticipantRepository;
    @Mock
    private GlobalConfProvider globalConfProvider;

    private DataspaceProvisioningService service;

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final Logger logger = (Logger) LoggerFactory.getLogger(DataspaceProvisioningService.class);

    @BeforeEach
    void setUp() {
        appender.start();
        logger.addAppender(appender);
        logger.setLevel(Level.DEBUG);
        lenient().when(dataspace.getIdentityHubUrl()).thenReturn("https://ih.example.test");
        lenient().when(dataspace.getCredentialDefinitionId()).thenReturn("xroad-membership-credential-definition");
        lenient().when(dataspace.getMaxHolderPidSlots()).thenReturn(20);
        lenient().when(dataspace.getDidPort()).thenReturn(7183);
        lenient().when(dataspace.getDspPort()).thenReturn(8183);
        lenient().when(dataspace.getIdentityHubStsPort()).thenReturn(7184);
        lenient().when(dataspace.getIdentityHubCredentialsPort()).thenReturn(7185);
        lenient().when(adminServiceProperties.getDataspace()).thenReturn(dataspace);
        lenient().when(identityHubClient.contextDid(anyString())).thenReturn(Optional.empty());
        var ownerEntity = mock(ClientEntity.class);
        lenient().when(ownerEntity.getIdentifier()).thenReturn(ClientIdEntityFactory.create(OWNER));
        var serverConf = mock(ServerConfEntity.class);
        lenient().when(serverConf.getOwner()).thenReturn(ownerEntity);
        lenient().when(serverConf.getServerCode()).thenReturn(SERVER_ID.getServerCode());
        lenient().when(serverConfRepository.getServerConf()).thenReturn(serverConf);
        lenient().when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(SS_ADDRESS);
        lenient().when(globalConfProvider.getInstanceIdentifier()).thenReturn(INSTANCE_IDENTIFIER);
        lenient().when(globalConfProvider.getCredentialIssuerDids(INSTANCE_IDENTIFIER))
                .thenReturn(List.of("did:web:issuer.example.test%3A6183:issuer"));
        var ownSecurityServerResolver = new OwnSecurityServerResolver(
                new ServerConfRepositoryIdentitySource(serverConfRepository), globalConfProvider);
        service = new DataspaceProvisioningService(adminServiceProperties, identityHubClient, controlPlaneClient,
                clientRepository, ownSecurityServerResolver, dsParticipantRepository, globalConfProvider,
                new DataspaceDidAuthority(ownSecurityServerResolver, adminServiceProperties),
                new IdentityHubHostResolver(adminServiceProperties, ownSecurityServerResolver));
    }

    private DataspaceDidAuthority didAuthority() {
        return new DataspaceDidAuthority(new OwnSecurityServerResolver(
                new ServerConfRepositoryIdentitySource(serverConfRepository), globalConfProvider), adminServiceProperties);
    }

    @AfterEach
    void tearDownLogging() {
        logger.detachAppender(appender);
        appender.stop();
        logger.setLevel(null);
    }

    // --- ensureMembershipCredential ---

    @Test
    void ensureMembershipCredentialSubmitsIntoSlot0WhenNoExistingRequest() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(null);

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.PENDING);

        verify(identityHubClient).requestMembershipCredential(eq(PARTICIPANT_ID), any(), eq(HOLDER_PID_SLOT0),
                anyString(), anyString(), anyString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CREATED", "REQUESTING", "REQUESTED"})
    void ensureMembershipCredentialNoOpWhenSlot0IsInFlight(String hubState) {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(hubState);

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.PENDING);

        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialNoOpWhenSlot0IsIssued() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(CredentialStatus.ISSUED.name());

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.ISSUED);

        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialAdvancesPastErrorSlot() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1)).thenReturn(null);

        service.ensureMembershipCredential(GENERIC_CONTEXT);

        verify(identityHubClient).requestMembershipCredential(eq(PARTICIPANT_ID), any(), eq(HOLDER_PID_SLOT1),
                anyString(), anyString(), anyString());
    }

    @Test
    void ensureMembershipCredentialAdvancesPastMultipleErrorSlots() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1)).thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT2)).thenReturn(null);

        service.ensureMembershipCredential(GENERIC_CONTEXT);

        verify(identityHubClient).requestMembershipCredential(eq(PARTICIPANT_ID), any(), eq(HOLDER_PID_SLOT2),
                anyString(), anyString(), anyString());
    }

    @Test
    void ensureMembershipCredentialNoSubmitWhenAllSlotsExhausted() {
        when(dataspace.getMaxHolderPidSlots()).thenReturn(2);
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1)).thenReturn(CredentialStatus.ERROR.name());

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.ERROR);

        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialFailsClosedAndSubmitsNothingWhenGlobalConfIsExpired() {
        doThrow(XrdRuntimeException.systemException(ErrorCode.GLOBAL_CONF_OUTDATED).build())
                .when(globalConfProvider).verifyValidity();

        assertThatThrownBy(() -> service.ensureMembershipCredential(GENERIC_CONTEXT))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.GLOBAL_CONF_OUTDATED.code()));

        verify(identityHubClient, never()).getCredentialRequestState(any());
        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialSubmitsNothingWhenGlobalConfExpiresDuringTheSlotScan() {
        var expired = new AtomicBoolean();
        doAnswer(_ -> {
            if (expired.get()) {
                throw XrdRuntimeException.systemException(ErrorCode.GLOBAL_CONF_OUTDATED).build();
            }
            return null;
        }).when(globalConfProvider).verifyValidity();
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenAnswer(_ -> {
            expired.set(true);
            return null;
        });

        assertThatThrownBy(() -> service.ensureMembershipCredential(GENERIC_CONTEXT))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.GLOBAL_CONF_OUTDATED.code()));

        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialReturnsAbsentAndAttemptsNothingWhenNoIssuerDidsAreDistributed() {
        when(globalConfProvider.getCredentialIssuerDids(INSTANCE_IDENTIFIER)).thenReturn(List.of());

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.ABSENT);

        verify(identityHubClient, never()).getCredentialRequestState(any());
        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialPassesTheFullTrustedIssuerSetToTheIdentityHub() {
        var trustedDids = Set.of("did:web:cs1.example.test%3A6183:issuer", "did:web:cs2.example.test%3A6183:issuer");
        when(globalConfProvider.getCredentialIssuerDids(INSTANCE_IDENTIFIER)).thenReturn(List.copyOf(trustedDids));
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(null);

        service.ensureMembershipCredential(GENERIC_CONTEXT);

        verify(identityHubClient).requestMembershipCredential(eq(PARTICIPANT_ID), eq(trustedDids), eq(HOLDER_PID_SLOT0),
                anyString(), anyString(), anyString());
    }

    // --- request status read through readContextStatus ---

    @Test
    void readContextStatusReportsAbsentWhenNoRequests() {
        givenContextCreated(GENERIC_CONTEXT);
        when(identityHubClient.getCredentialRequestState(anyString())).thenReturn(null);

        var status = service.readContextStatus(GENERIC_CONTEXT);

        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.ABSENT);
    }

    @ParameterizedTest
    @CsvSource({"CREATED, PENDING", "REQUESTING, PENDING", "REQUESTED, PENDING", "ISSUED, ISSUED", "ERROR, ERROR",
            "UNUSABLE, UNKNOWN", "EXPIRED, UNKNOWN", "REVOKED, UNKNOWN", "APPROVED, UNKNOWN"})
    void readContextStatusMapsTheHubRequestStateToTheRequestStatus(String hubState, CredentialStatus expected) {
        givenContextCreated(GENERIC_CONTEXT);
        when(identityHubClient.getCredentialRequestState(anyString())).thenReturn(hubState);

        var status = service.readContextStatus(GENERIC_CONTEXT);

        assertThat(status.requestStatus()).isEqualTo(expected);
    }

    @Test
    void readContextStatusSkipsErrorSlotAndReportsTheNextActiveStatus() {
        givenContextCreated(GENERIC_CONTEXT);
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1)).thenReturn(HUB_REQUESTED);

        var status = service.readContextStatus(GENERIC_CONTEXT);

        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.PENDING);
    }

    @Test
    void readContextStatusStopsAtFirstActiveSlotAfterErrors() {
        givenContextCreated(GENERIC_CONTEXT);
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1)).thenReturn(CredentialStatus.ISSUED.name());

        var status = service.readContextStatus(GENERIC_CONTEXT);

        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.ISSUED);
        verify(identityHubClient, times(2)).getCredentialRequestState(anyString());
    }

    @Test
    void ensureMembershipCredentialReturnsIssuedWithoutReadingTheCredentialState() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0))
                .thenReturn(CredentialStatus.ISSUED.name());

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.ISSUED);

        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
        verify(identityHubClient, never()).getCredentialState(any());
    }

    @Test
    void ensureMembershipCredentialLeavesUnrecognizedHubStateUntouched() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn("APPROVED");

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.UNKNOWN);

        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    // --- participantContexts ---

    @Test
    void participantContextsReturnsOnlySystemWhenNoClientIsRegisteredYet() {
        givenServerConfWithOwner(OWNER);
        var savedOwner = clientWith(OWNER, Client.STATUS_SAVED);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(savedOwner));

        var contexts = service.participantContexts();

        assertThat(contexts).containsExactly(
                new DataspaceProvisioningService.ParticipantContext(ParticipantIdentifierScheme.SYSTEM_SEGMENT,
                        ParticipantKind.SYSTEM, OWNER));
    }

    @Test
    void participantContextsAddsOwnerMemberContextOnceItsOwnClientIsRegistered() {
        givenServerConfWithOwner(OWNER);
        var ownerClient = clientWith(OWNER);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(ownerClient));

        var contexts = service.participantContexts();

        assertThat(contexts).containsExactly(
                new DataspaceProvisioningService.ParticipantContext(ParticipantIdentifierScheme.SYSTEM_SEGMENT,
                        ParticipantKind.SYSTEM, OWNER),
                new DataspaceProvisioningService.ParticipantContext(ParticipantIdentifierScheme.memberCtxId(OWNER),
                        ParticipantKind.MEMBER, OWNER));
    }

    @Test
    void participantContextsNeverIncludesHostOrManagementKind() {
        givenServerConfWithOwner(OWNER);
        var ownerClient = clientWith(OWNER);
        var memberClient = clientWith(MEMBER);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(ownerClient, memberClient));

        var contexts = service.participantContexts();

        assertThat(contexts).extracting(DataspaceProvisioningService.ParticipantContext::kind)
                .containsOnly(ParticipantKind.SYSTEM, ParticipantKind.MEMBER);
    }

    @Test
    void participantContextsCarriesOwnerAsSystemCredentialSubjectWhenOwnerKnown() {
        givenServerConfWithOwner(OWNER);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of());

        var contexts = service.participantContexts();

        assertThat(contexts).filteredOn(ctx -> ctx.kind() == ParticipantKind.SYSTEM)
                .extracting(DataspaceProvisioningService.ParticipantContext::memberId)
                .containsExactly(OWNER);
    }

    @Test
    void participantContextsAddsOneMemberContextPerHostedMember() {
        givenServerConfWithOwner(OWNER);
        var ownerClient = clientWith(OWNER);
        var memberClient = clientWith(MEMBER);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(ownerClient, memberClient));

        var contexts = service.participantContexts();

        assertThat(contexts).extracting(DataspaceProvisioningService.ParticipantContext::kind)
                .containsExactly(ParticipantKind.SYSTEM, ParticipantKind.MEMBER, ParticipantKind.MEMBER);
        assertThat(contexts).extracting(DataspaceProvisioningService.ParticipantContext::participantId)
                .contains(ParticipantIdentifierScheme.memberCtxId(OWNER), ParticipantIdentifierScheme.memberCtxId(MEMBER));
    }

    @Test
    void participantContextsExcludesMemberWithUnconvergedTombstone() {
        givenServerConfWithOwner(OWNER);
        var ownerClient = clientWith(OWNER);
        var memberClient = clientWith(MEMBER);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(ownerClient, memberClient));
        var decommissioned = boundParticipant(MEMBER, SS_HOST);
        decommissioned.setState(ParticipantState.DECOMMISSIONED);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(decommissioned));
        lenient().when(dsParticipantRepository.findByMemberIdentifier(OWNER)).thenReturn(Optional.empty());

        var contexts = service.participantContexts();

        assertThat(contexts).filteredOn(ctx -> ctx.kind() == ParticipantKind.MEMBER)
                .extracting(DataspaceProvisioningService.ParticipantContext::participantId)
                .containsExactly(ParticipantIdentifierScheme.memberCtxId(OWNER));
    }

    @Test
    void participantContextsExcludesSystemWhileItsRowIsAnUnconvergedTombstone() {
        givenServerConfWithOwner(OWNER);
        var ownerClient = clientWith(OWNER);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(ownerClient));
        var decommissioned = boundSystemParticipant(SS_HOST);
        decommissioned.setState(ParticipantState.DECOMMISSIONED);
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(decommissioned));

        var contexts = service.participantContexts();

        assertThat(contexts).extracting(DataspaceProvisioningService.ParticipantContext::kind)
                .containsExactly(ParticipantKind.MEMBER);
    }

    @Test
    void participantContextsListsSystemWhileItsRowIsActive() {
        givenServerConfWithOwner(OWNER);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of());
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(boundSystemParticipant(SS_HOST)));

        assertThat(service.participantContexts()).extracting(DataspaceProvisioningService.ParticipantContext::kind)
                .containsExactly(ParticipantKind.SYSTEM);
    }

    @Test
    void participantContextsCollapsesSubsystemOfAlreadyProvisionedMemberIntoNoNewContext() {
        givenServerConfWithOwner(OWNER);
        var subsystem = ClientId.Conf.create(MEMBER.getXRoadInstance(), MEMBER.getMemberClass(), MEMBER.getMemberCode(), "SUB");
        var memberClient = clientWith(MEMBER);
        var subsystemClient = clientWith(subsystem);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(memberClient, subsystemClient));

        var contexts = service.participantContexts();

        // SYSTEM + MEMBER once, even though a subsystem of MEMBER is also a local client
        assertThat(contexts).hasSize(2);
        assertThat(contexts).filteredOn(ctx -> ctx.kind() == ParticipantKind.MEMBER)
                .extracting(DataspaceProvisioningService.ParticipantContext::participantId)
                .containsExactly(ParticipantIdentifierScheme.memberCtxId(MEMBER));
    }

    @Test
    void participantContextsSkipsMembersWithoutAnyRegisteredClient() {
        givenServerConfWithOwner(OWNER);
        var savedOwner = clientWith(OWNER, Client.STATUS_SAVED);
        var savedClient = clientWith(MEMBER, Client.STATUS_SAVED);
        var registeredOther = clientWith(OTHER_MEMBER, Client.STATUS_REGISTERED);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(savedOwner, savedClient, registeredOther));

        var contexts = service.participantContexts();

        assertThat(contexts).filteredOn(ctx -> ctx.kind() == ParticipantKind.MEMBER)
                .extracting(DataspaceProvisioningService.ParticipantContext::participantId)
                .containsExactly(ParticipantIdentifierScheme.memberCtxId(OTHER_MEMBER));
    }

    @Test
    void participantContextsIncludesMemberOnceAnyOfItsClientsIsRegistered() {
        givenServerConfWithOwner(OWNER);
        var subsystem = ClientId.Conf.create(MEMBER.getXRoadInstance(), MEMBER.getMemberClass(), MEMBER.getMemberCode(), "SUB");
        var savedMemberClient = clientWith(MEMBER, Client.STATUS_SAVED);
        var registeredSubsystemClient = clientWith(subsystem, Client.STATUS_REGISTERED);
        when(clientRepository.getAllLocalClients()).thenReturn(List.of(savedMemberClient, registeredSubsystemClient));

        var contexts = service.participantContexts();

        assertThat(contexts).filteredOn(ctx -> ctx.kind() == ParticipantKind.MEMBER)
                .extracting(DataspaceProvisioningService.ParticipantContext::participantId)
                .containsExactly(ParticipantIdentifierScheme.memberCtxId(MEMBER));
    }

    @Test
    void participantContextsReturnsOnlySystemWithNullSubjectWhenOwnerNotYetSet() {
        var serverConf = mock(ServerConfEntity.class);
        when(serverConf.getOwner()).thenReturn(null);
        when(serverConfRepository.getServerConf()).thenReturn(serverConf);

        var contexts = service.participantContexts();

        assertThat(contexts).containsExactly(
                new DataspaceProvisioningService.ParticipantContext(ParticipantIdentifierScheme.SYSTEM_SEGMENT,
                        ParticipantKind.SYSTEM, null));
    }

    @Test
    void participantContextsReturnsOnlySystemWhenServerConfNotInitialized() {
        when(serverConfRepository.getServerConf())
                .thenThrow(XrdRuntimeException.systemException(ErrorCode.MALFORMED_SERVERCONF).build());

        var contexts = service.participantContexts();

        assertThat(contexts).containsExactly(
                new DataspaceProvisioningService.ParticipantContext(ParticipantIdentifierScheme.SYSTEM_SEGMENT,
                        ParticipantKind.SYSTEM, null));
    }

    @Test
    void participantContextsRethrowsServerConfErrorsOtherThanUninitialized() {
        when(serverConfRepository.getServerConf())
                .thenThrow(XrdRuntimeException.systemException(ErrorCode.INTERNAL_ERROR).build());

        assertThatThrownBy(() -> service.participantContexts())
                .isInstanceOf(XrdRuntimeException.class)
                .satisfies(e -> assertThat(((XrdRuntimeException) e).getErrorCode())
                        .isEqualTo(ErrorCode.INTERNAL_ERROR.code()));
    }

    // --- ensureParticipantContext (MEMBER) ---

    @Test
    void ensureParticipantContextRefusesAMemberWithNoBindingRowBeforeAnyWrite() {
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.empty());

        assertRefusedForMissingBinding(MEMBER_CONTEXT);
    }

    @Test
    void ensureParticipantContextUsesConfiguredStsAndCredentialsPorts() {
        when(dataspace.getIdentityHubStsPort()).thenReturn(8184);
        when(dataspace.getIdentityHubCredentialsPort()).thenReturn(8185);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));
        var ctxId = ParticipantIdentifierScheme.memberCtxId(MEMBER);
        var expectedDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);

        service.ensureParticipantContext(new ParticipantContext(ctxId, ParticipantKind.MEMBER, MEMBER));

        var request = capturedIhCreateRequest();
        assertThat(request.participantContextId()).isEqualTo(ctxId);
        assertThat(request.did()).isEqualTo(expectedDid);
        assertThat(request.credentialServiceUrl()).startsWith("https://ih.example.test:8185/api/credentials/");
        assertThat(request.reanchorMemberIdOnConflict()).isFalse();
        verify(controlPlaneClient).putParticipantContextConfig(eq(ctxId), eq(expectedDid),
                eq("https://ih.example.test:8184/api/sts/token"));
    }

    @Test
    void dspBaseUrlUsesRegisteredAddressAndDefaultDspPort() {
        assertThat(didAuthority().dspBaseUrlIfValid()).contains("https://ss.example.test:8183/api/dsp");
    }

    @Test
    void dspBaseUrlUsesConfiguredDspPort() {
        when(dataspace.getDspPort()).thenReturn(18183);

        assertThat(didAuthority().dspBaseUrlIfValid()).contains("https://ss.example.test:18183/api/dsp");
    }

    @Test
    void dspBaseUrlIsEmptyWithoutRegisteredAddress() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);

        assertThat(didAuthority().dspBaseUrlIfValid()).isEmpty();
    }

    @Test
    void ensureParticipantContextBuildsTheCredentialServiceUrlFromTheIdentityHubHost() {
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));
        var ctxId = ParticipantIdentifierScheme.memberCtxId(MEMBER);

        service.ensureParticipantContext(new ParticipantContext(ctxId, ParticipantKind.MEMBER, MEMBER));

        var request = capturedIhCreateRequest();
        assertThat(request.participantContextId()).isEqualTo(ctxId);
        assertThat(request.did()).isEqualTo(ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST));
        assertThat(request.credentialServiceUrl()).startsWith("https://ih.example.test:7185/api/credentials/");
    }

    @Test
    void ensureParticipantContextProvisionsABoundMemberWhileTheRegisteredAddressIsUnknown() {
        lenient().when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));

        service.ensureParticipantContext(MEMBER_CONTEXT);

        verify(identityHubClient).createParticipantContext(any());
    }

    @Test
    void ensureParticipantContextRefusesToProvisionWhenIdentityHubUrlHasNoHost() {
        when(dataspace.getIdentityHubUrl()).thenReturn("identity-hub-placeholder");

        assertThatThrownBy(() -> service.ensureParticipantContext(MEMBER_CONTEXT))
                .isInstanceOf(XrdRuntimeException.class)
                .satisfies(e -> assertThat(((XrdRuntimeException) e).getErrorCode())
                        .isEqualTo(ErrorCode.VALIDATION_ERROR.code()));

        verify(identityHubClient, never()).createParticipantContext(any());
    }

    @Test
    void ensureParticipantContextUsesTheRegisteredAddressHostWhenTheIdentityHubUrlIsUnset() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));
        var ctxId = ParticipantIdentifierScheme.memberCtxId(MEMBER);
        var expectedDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);

        service.ensureParticipantContext(new ParticipantContext(ctxId, ParticipantKind.MEMBER, MEMBER));

        var request = capturedIhCreateRequest();
        assertThat(request.did()).isEqualTo(expectedDid);
        assertThat(request.credentialServiceUrl()).startsWith("https://" + SS_ADDRESS + ":7185/api/credentials/");
        verify(controlPlaneClient).putParticipantContextConfig(eq(ctxId), eq(expectedDid),
                eq("https://" + SS_ADDRESS + ":7184/api/sts/token"));
    }

    @Test
    void ensureParticipantContextDefersWithoutAnyCallWhenNeitherTheIdentityHubUrlNorARegisteredAddressIsKnown() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);

        var credentialMayBeIssued = service.ensureParticipantContext(MEMBER_CONTEXT);

        assertThat(credentialMayBeIssued).isFalse();
        verifyNoInteractions(identityHubClient, controlPlaneClient);
    }

    @Test
    void ensureControlPlaneContextWritesNothingWhenTheIdentityHubHostIsUnknown() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);

        service.ensureControlPlaneContext(MEMBER_CONTEXT, ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST));

        verifyNoInteractions(controlPlaneClient);
    }

    @Test
    void ensureControlPlaneContextUsesTheRegisteredAddressHostForTheStsUrlWhenTheIdentityHubUrlIsUnset() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        var hubDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);

        service.ensureControlPlaneContext(MEMBER_CONTEXT, hubDid);

        verify(controlPlaneClient).putParticipantContextConfig(eq(MEMBER_CONTEXT.participantId()), eq(hubDid),
                eq("https://" + SS_ADDRESS + ":7184/api/sts/token"));
    }

    @Test
    void ensureControlPlaneContextBracketsAnIpv6RegisteredAddressInTheStsUrl() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn("2001:db8::1");
        var hubDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);

        service.ensureControlPlaneContext(MEMBER_CONTEXT, hubDid);

        verify(controlPlaneClient).putParticipantContextConfig(eq(MEMBER_CONTEXT.participantId()), eq(hubDid),
                eq("https://[2001:db8::1]:7184/api/sts/token"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "https://192.0.2.10:7183 | https://192.0.2.10:7184/api/sts/token",
            "https://IH.Example.TEST:7183 | https://ih.example.test:7184/api/sts/token",
            "https://[2001:DB8::1]:7183 | https://[2001:db8::1]:7184/api/sts/token"})
    void ensureControlPlaneContextWritesTheCanonicalIdentityHubHostInTheStsUrl(String identityHubUrl, String stsUrl) {
        when(dataspace.getIdentityHubUrl()).thenReturn(identityHubUrl);
        var hubDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);

        service.ensureControlPlaneContext(MEMBER_CONTEXT, hubDid);

        verify(controlPlaneClient).putParticipantContextConfig(eq(MEMBER_CONTEXT.participantId()), eq(hubDid), eq(stsUrl));
    }

    @Test
    void ensureControlPlaneContextRefusesARegisteredAddressWithAPort() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn("ss.example.test:7183");
        var hubDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);

        assertThatThrownBy(() -> service.ensureControlPlaneContext(MEMBER_CONTEXT, hubDid))
                .isInstanceOfSatisfying(XrdRuntimeException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR.code()));
        verifyNoInteractions(controlPlaneClient);
    }

    @Test
    void ensureParticipantContextReencodesPercentEscapedCtxIdInCredentialServiceUrl() {
        var memberWithPlus = ClientId.Conf.create("TEST", "ORG", "222+A");
        when(dsParticipantRepository.findByMemberIdentifier(memberWithPlus))
                .thenReturn(Optional.of(boundParticipant(memberWithPlus, SS_HOST)));
        var ctxId = ParticipantIdentifierScheme.memberCtxId(memberWithPlus);
        assertThat(ctxId).isEqualTo("TEST:ORG:222%2BA");

        service.ensureParticipantContext(new ParticipantContext(ctxId, ParticipantKind.MEMBER, memberWithPlus));

        var request = capturedIhCreateRequest();
        assertThat(request.participantContextId()).isEqualTo(ctxId);
        assertThat(request.credentialServiceUrl()).endsWith("/api/credentials/v1/participants/TEST:ORG:222%252BA");
        assertThat(request.reanchorMemberIdOnConflict()).isFalse();
    }

    @Test
    void ensureParticipantContextUsesBoundDidWhenRowExists() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        service.ensureParticipantContext(MEMBER_CONTEXT);

        var request = capturedIhCreateRequest();
        assertThat(request.did()).isEqualTo(Did.parse(bound.getDid()));
        assertThat(request.memberId()).isEqualTo(slashForm(MEMBER));
        assertThat(request.reanchorMemberIdOnConflict()).isFalse();
    }

    @Test
    void ensureParticipantContextUsesBoundDidWhenRegisteredAddressDiffersFromBoundRow() {
        var bound = boundParticipant(MEMBER, "ih.other.test:7183");
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        service.ensureParticipantContext(MEMBER_CONTEXT);

        assertThat(capturedIhCreateRequest().did()).isEqualTo(Did.parse(bound.getDid()));
    }

    @Test
    void ensureParticipantContextUsesBoundDidWhenRegisteredAddressIsNonAscii() {
        lenient().when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn("b\u00fccher.example");
        var bound = boundParticipant(MEMBER, SS_HOST);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        service.ensureParticipantContext(MEMBER_CONTEXT);

        assertThat(capturedIhCreateRequest().did()).isEqualTo(Did.parse(bound.getDid()));
    }

    @Test
    void ensureParticipantContextRefusesBoundRowUnderUnsupportedSchemeVersion() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        bound.setSchemeVersion("v0");
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        assertThatThrownBy(() -> service.ensureParticipantContext(MEMBER_CONTEXT))
                .isInstanceOf(XrdRuntimeException.class)
                .satisfies(e -> assertThat(((XrdRuntimeException) e).getErrorCode())
                        .isEqualTo(ErrorCode.DSP_PARTICIPANT_SCHEME_VERSION_UNSUPPORTED.code()));

        verify(identityHubClient, never()).createParticipantContext(any());
    }

    @Test
    void ensureParticipantContextRefusesBoundRowWhoseDidEncodesAnotherMember() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        bound.setDid(ParticipantIdentifierScheme.memberDid(OTHER_MEMBER, SS_HOST).toString());
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        assertThatThrownBy(() -> service.ensureParticipantContext(MEMBER_CONTEXT))
                .isInstanceOf(XrdRuntimeException.class)
                .satisfies(e -> assertThat(((XrdRuntimeException) e).getErrorCode())
                        .isEqualTo(ErrorCode.VALIDATION_ERROR.code()));

        verify(identityHubClient, never()).createParticipantContext(any());
        verify(controlPlaneClient, never()).createParticipantContext(any(), any());
    }

    @Test
    void ensureParticipantContextRefusesBoundRowWhoseCtxIdDiffersFromItsMember() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        bound.setCtxId(ParticipantIdentifierScheme.memberCtxId(OTHER_MEMBER));
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        assertThatThrownBy(() -> service.ensureParticipantContext(MEMBER_CONTEXT))
                .isInstanceOf(XrdRuntimeException.class);

        verify(identityHubClient, never()).createParticipantContext(any());
        verify(controlPlaneClient, never()).createParticipantContext(any(), any());
    }

    @Test
    void readContextStatusReportsUnknownForABoundRowWhoseDidEncodesAnotherMember() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        bound.setDid(ParticipantIdentifierScheme.memberDid(OTHER_MEMBER, SS_HOST).toString());
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        var status = service.readContextStatus(MEMBER_CONTEXT);

        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.UNKNOWN);
        assertThat(status.intendedDid()).isNull();
    }

    @Test
    void readContextStatusReportsUnknownForABoundRowWhoseCtxIdDiffersFromItsMember() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        bound.setCtxId(ParticipantIdentifierScheme.memberCtxId(OTHER_MEMBER));
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        assertThat(service.readContextStatus(MEMBER_CONTEXT).identityStatus()).isEqualTo(IdentityStatus.UNKNOWN);
    }

    @Test
    void readContextStatusReportsUnknownForABoundSystemRowHoldingAMemberDid() {
        var bound = boundSystemParticipant(SS_HOST);
        bound.setDid(ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST).toString());
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(bound));

        assertThat(service.readContextStatus(SYSTEM_CONTEXT).identityStatus()).isEqualTo(IdentityStatus.UNKNOWN);
    }

    @Test
    void readContextStatusKeepsTheContextAndCredentialReadsWhenTheIdentityAssessmentFails() {
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenThrow(new IllegalStateException("unexpected"));

        var status = service.readContextStatus(MEMBER_CONTEXT);

        assertThat(status.contextCreated()).isFalse();
        assertThat(status.contextDidUnreadable()).isFalse();
        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.ABSENT);
        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.UNKNOWN);
    }

    @Test
    void readContextStatusPropagatesADatabaseFailure() {
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenThrow(new DataAccessResourceFailureException("db down"));

        assertThatThrownBy(() -> service.readContextStatus(MEMBER_CONTEXT)).isInstanceOf(DataAccessResourceFailureException.class);
    }

    @Test
    void readContextStatusKeepsTheObservedContextWhenTheCredentialReadFails() {
        when(identityHubClient.contextDid(MEMBER_CONTEXT.participantId()))
                .thenReturn(Optional.of(ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST)));
        when(identityHubClient.getCredentialRequestState(anyString()))
                .thenThrow(new IllegalStateException(HUB_DOWN));

        var status = service.readContextStatus(MEMBER_CONTEXT);

        assertThat(status.contextCreated()).isTrue();
        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.UNKNOWN);
        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.UNBOUND);
    }

    @ParameterizedTest
    @CsvSource({"ISSUED, ISSUED", "REQUESTED, ISSUED", "EXPIRED, EXPIRED", "REVOKED, REVOKED", "ERROR, UNUSABLE",
            "SUSPENDED, UNUSABLE", "NOT_YET_VALID, UNUSABLE", "INITIAL, UNKNOWN", "REQUESTING, UNKNOWN",
            "ISSUING, UNKNOWN", "CREDENTIAL_STATE_UNSPECIFIED, UNKNOWN", "UNRECOGNIZED, UNKNOWN"})
    void reportContextStatusMapsTheHubCredentialStateOfAnIssuedRequest(CredentialState hubCredentialState,
                                                                       CredentialStatus expected) {
        givenContextCreated(MEMBER_CONTEXT);
        when(identityHubClient.getCredentialRequestState(anyString()))
                .thenReturn(CredentialStatus.ISSUED.name());
        when(identityHubClient.getCredentialState(anyString())).thenReturn(hubCredentialState);

        var status = service.reportContextStatus(MEMBER_CONTEXT);

        assertThat(status.credentialStatus()).isEqualTo(expected);
        verify(identityHubClient).getCredentialState(holderPidBase(MEMBER_CONTEXT.participantId(), OWNER, "SS0"));
    }

    @ParameterizedTest
    @CsvSource({"CREATED, PENDING", "REQUESTING, PENDING", "REQUESTED, PENDING", "ERROR, ERROR", "APPROVED, UNKNOWN"})
    void reportContextStatusDoesNotReadTheHubCredentialWhileTheRequestIsNotIssued(String hubRequestState,
                                                                                  CredentialStatus expected) {
        givenContextCreated(MEMBER_CONTEXT);
        when(identityHubClient.getCredentialRequestState(anyString()))
                .thenReturn(hubRequestState);
        lenient().when(identityHubClient.getCredentialState(anyString())).thenReturn(CredentialState.ISSUED);

        var status = service.reportContextStatus(MEMBER_CONTEXT);

        assertThat(status.credentialStatus()).isEqualTo(expected);
        verify(identityHubClient, never()).getCredentialState(anyString());
    }

    @Test
    void reportContextStatusReportsUnknownWhenTheCredentialStateReadFails() {
        givenContextCreated(MEMBER_CONTEXT);
        when(identityHubClient.getCredentialRequestState(anyString()))
                .thenReturn(CredentialStatus.ISSUED.name());
        when(identityHubClient.getCredentialState(anyString())).thenThrow(Status.UNAVAILABLE.asRuntimeException());

        var status = service.reportContextStatus(MEMBER_CONTEXT);

        assertThat(status.credentialStatus()).isEqualTo(CredentialStatus.UNKNOWN);
        assertThat(appender.list).filteredOn(event -> event.getLevel() == Level.WARN)
                .singleElement()
                .satisfies(event -> assertThat(event.getThrowableProxy()).isNotNull());
    }

    @Test
    void reportContextStatusReadsTheCredentialOfTheIssuedSlotWithThatSlotsHolderPid() {
        givenContextCreated(GENERIC_CONTEXT);
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0))
                .thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1))
                .thenReturn(CredentialStatus.ISSUED.name());
        when(identityHubClient.getCredentialState(HOLDER_PID_SLOT1)).thenReturn(CredentialState.EXPIRED);

        var status = service.reportContextStatus(GENERIC_CONTEXT);

        assertThat(status.credentialStatus()).isEqualTo(CredentialStatus.EXPIRED);
        verify(identityHubClient).getCredentialState(HOLDER_PID_SLOT1);
    }

    @Test
    void reportContextStatusReadsEachSlotsRequestStateOnceForAnIssuedContext() {
        givenContextCreated(GENERIC_CONTEXT);
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0))
                .thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1))
                .thenReturn(CredentialStatus.ISSUED.name());
        when(identityHubClient.getCredentialState(HOLDER_PID_SLOT1)).thenReturn(CredentialState.ISSUED);

        var status = service.reportContextStatus(GENERIC_CONTEXT);

        assertThat(status.credentialStatus()).isEqualTo(CredentialStatus.ISSUED);
        verify(identityHubClient, times(1)).getCredentialRequestState(HOLDER_PID_SLOT0);
        verify(identityHubClient, times(1)).getCredentialRequestState(HOLDER_PID_SLOT1);
        verify(identityHubClient, times(1)).getCredentialState(HOLDER_PID_SLOT1);
    }

    @Test
    void reportContextStatusIgnoresTheCredentialOfARequestThatIsNotIssuedAfterASystemOwnerChange() {
        givenContextCreated(SYSTEM_CONTEXT_OTHER_OWNER);
        lenient().when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OWNER))).thenReturn(CredentialStatus.ISSUED.name());
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OTHER_MEMBER))).thenReturn(HUB_REQUESTED);
        lenient().when(identityHubClient.getCredentialState(anyString())).thenReturn(CredentialState.ISSUED);

        var status = service.reportContextStatus(SYSTEM_CONTEXT_OTHER_OWNER);

        assertThat(status.credentialStatus()).isEqualTo(CredentialStatus.PENDING);
        verify(identityHubClient, never()).getCredentialState(anyString());
    }

    @Test
    void readContextStatusReportsUnknownCredentialStatusWhenTheContextDidIsUnreadable() {
        when(identityHubClient.contextDid(MEMBER_CONTEXT.participantId()))
                .thenThrow(new IllegalStateException(HUB_DOWN));

        var status = service.readContextStatus(MEMBER_CONTEXT);

        assertThat(status.contextCreated()).isFalse();
        assertThat(status.contextDidUnreadable()).isTrue();
        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.UNKNOWN);
        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.UNBOUND);
    }

    @Test
    void readContextStatusReportsTheDidDerivedForASystemContext() {
        var systemDid = ParticipantIdentifierScheme.systemDid(SS_HOST);
        when(identityHubClient.contextDid(SYSTEM_CONTEXT.participantId())).thenReturn(Optional.of(systemDid));

        var status = service.readContextStatus(SYSTEM_CONTEXT);

        assertThat(status.intendedDid()).isEqualTo(systemDid);
        assertThat(status.contextDidMatchesIntended()).isTrue();
        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.UNBOUND);
    }

    @Test
    void readContextStatusReportsTheBoundDidAsIntendedForASystemContext() {
        var bound = boundSystemParticipant(SS_HOST);
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(bound));
        when(identityHubClient.contextDid(SYSTEM_CONTEXT.participantId())).thenReturn(Optional.of(Did.parse(bound.getDid())));

        var status = service.readContextStatus(SYSTEM_CONTEXT);

        assertThat(status.intendedDid()).isEqualTo(Did.parse(bound.getDid()));
        assertThat(status.contextDidMatchesIntended()).isTrue();
        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.OK);
    }

    @Test
    void readContextStatusFlagsASystemContextWhoseHubDidDrifted() {
        when(identityHubClient.contextDid(SYSTEM_CONTEXT.participantId()))
                .thenReturn(Optional.of(ParticipantIdentifierScheme.systemDid("ih.other.test:7183")));

        var status = service.readContextStatus(SYSTEM_CONTEXT);

        assertThat(status.contextCreated()).isTrue();
        assertThat(status.intendedDid()).isEqualTo(ParticipantIdentifierScheme.systemDid(SS_HOST));
        assertThat(status.contextDidMatchesIntended()).isFalse();
        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.DRIFTED);
    }

    @Test
    void readContextStatusReportsTheBoundDidAsIntendedForAMember() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));
        when(identityHubClient.contextDid(MEMBER_CONTEXT.participantId())).thenReturn(Optional.of(Did.parse(bound.getDid())));

        var status = service.readContextStatus(MEMBER_CONTEXT);

        assertThat(status.intendedDid()).isEqualTo(Did.parse(bound.getDid()));
        assertThat(status.contextDidMatchesIntended()).isTrue();
        assertThat(status.identityStatus()).isEqualTo(IdentityStatus.OK);
    }

    @Test
    void readContextStatusLeavesTheIntendedDidUnknownWhileTheRegisteredAddressIsUnknown() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);
        when(identityHubClient.contextDid(SYSTEM_CONTEXT.participantId()))
                .thenReturn(Optional.of(ParticipantIdentifierScheme.systemDid(SS_HOST)));

        var status = service.readContextStatus(SYSTEM_CONTEXT);

        assertThat(status.contextCreated()).isTrue();
        assertThat(status.intendedDid()).isNull();
        assertThat(status.contextDidMatchesIntended()).isFalse();
    }

    @Test
    void ensureParticipantContextThrowsOnHubDidDrift() {
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));
        var memberCtxId = ParticipantIdentifierScheme.memberCtxId(MEMBER);
        when(identityHubClient.contextDid(memberCtxId))
                .thenReturn(Optional.of(ParticipantIdentifierScheme.memberDid(MEMBER, "ih.other.test:7183")));
        var context = new ParticipantContext(memberCtxId, ParticipantKind.MEMBER, MEMBER);

        assertThatThrownBy(() -> service.ensureParticipantContext(context))
                .isInstanceOf(XrdRuntimeException.class)
                .satisfies(e -> assertThat(((XrdRuntimeException) e).getErrorCode())
                        .isEqualTo(ErrorCode.DSP_PARTICIPANT_DID_DRIFT.code()));

        verify(identityHubClient, never()).createParticipantContext(any());
        verify(controlPlaneClient, never()).createParticipantContext(any(), any());
    }

    @Test
    void ensureParticipantContextProceedsWhenHubDidMatchesIntended() {
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));
        var memberCtxId = ParticipantIdentifierScheme.memberCtxId(MEMBER);
        var expectedDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);
        when(identityHubClient.contextDid(memberCtxId)).thenReturn(Optional.of(expectedDid));

        service.ensureParticipantContext(new ParticipantContext(memberCtxId, ParticipantKind.MEMBER, MEMBER));

        var request = capturedIhCreateRequest();
        assertThat(request.did()).isEqualTo(expectedDid);
        assertThat(request.memberId()).isEqualTo(slashForm(MEMBER));
        assertThat(request.reanchorMemberIdOnConflict()).isFalse();
    }

    @Test
    void ensureParticipantContextLogsCreationWhenHubHadNoContext() {
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(boundSystemParticipant(SS_HOST)));

        var logs = capturedLogs(() -> service.ensureParticipantContext(SYSTEM_CONTEXT));

        assertThat(logs).anyMatch(line -> line.equals(
                "Data space provisioning: participant context " + SYSTEM_CONTEXT.participantId() + " created"));
    }

    @Test
    void ensureParticipantContextDoesNotLogCreationWhenHubAlreadyServesTheContext() {
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));
        var memberCtxId = ParticipantIdentifierScheme.memberCtxId(MEMBER);
        when(identityHubClient.contextDid(memberCtxId))
                .thenReturn(Optional.of(ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST)));
        var context = new ParticipantContext(memberCtxId, ParticipantKind.MEMBER, MEMBER);

        var logs = capturedLogs(() -> service.ensureParticipantContext(context));

        assertThat(logs).noneMatch(line -> line.contains("created"));
        verify(identityHubClient).createParticipantContext(any());
    }

    private static List<String> capturedLogs(Runnable action) {
        var logger = (Logger) LoggerFactory.getLogger(DataspaceProvisioningService.class);
        var previousLevel = logger.getLevel();
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logger.setLevel(Level.INFO);
        logger.addAppender(appender);
        try {
            action.run();
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
            appender.stop();
        }
        return appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    @Test
    void ensureControlPlaneContextReappliesContextAndStsConfigWithTheGivenDidOnly() {
        var hubDid = ParticipantIdentifierScheme.memberDid(MEMBER, SS_HOST);

        service.ensureControlPlaneContext(MEMBER_CONTEXT, hubDid);

        verify(controlPlaneClient).createParticipantContext(MEMBER_CONTEXT.participantId(), hubDid);
        verify(controlPlaneClient).putParticipantContextConfig(eq(MEMBER_CONTEXT.participantId()), eq(hubDid), any());
        verify(identityHubClient, never()).contextDid(any());
        verify(identityHubClient, never()).createParticipantContext(any());
        verify(dsParticipantRepository, never()).findByMemberIdentifier(any());
    }

    // --- ensureParticipantContext (SYSTEM) ---

    @Test
    void ensureParticipantContextRefusesSystemWithNoBindingRowBeforeAnyWrite() {
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.empty());

        assertRefusedForMissingBinding(SYSTEM_CONTEXT);
    }

    @Test
    void ensureParticipantContextRefusesSystemWhoseBindingRowIsDecommissionedBeforeAnyWrite() {
        var decommissioned = boundSystemParticipant(SS_HOST);
        decommissioned.setState(ParticipantState.DECOMMISSIONED);
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(decommissioned));

        assertRefusedForMissingBinding(SYSTEM_CONTEXT);
    }

    @Test
    void ensureParticipantContextUsesBoundDidWhenSystemRowExists() {
        var bound = boundSystemParticipant(SS_HOST);
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(bound));

        service.ensureParticipantContext(SYSTEM_CONTEXT);

        var request = capturedIhCreateRequest();
        assertThat(request.did()).isEqualTo(Did.parse(bound.getDid()));
        assertThat(request.memberId()).isEqualTo(slashForm(OWNER));
        assertThat(request.reanchorMemberIdOnConflict()).isTrue();
    }

    @Test
    void ensureParticipantContextUsesBoundSystemDidWhenRegisteredAddressDiffersFromBoundRow() {
        var bound = boundSystemParticipant("ih.other.test:7183");
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(bound));

        service.ensureParticipantContext(SYSTEM_CONTEXT);

        assertThat(capturedIhCreateRequest().did()).isEqualTo(Did.parse(bound.getDid()));
    }

    @Test
    void ensureParticipantContextForSystemNeverConsultsMemberIdentifierLookup() {
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(boundSystemParticipant(SS_HOST)));

        service.ensureParticipantContext(SYSTEM_CONTEXT);

        verify(dsParticipantRepository).findSystemParticipant();
        verify(dsParticipantRepository, never()).findByMemberIdentifier(any());
    }

    // --- ensureParticipantContext credential-issuance-safe signal ---

    @Test
    void ensureParticipantContextReportsConfirmedForMemberWhenNoReanchorRequested() {
        when(dsParticipantRepository.findByMemberIdentifier(OWNER))
                .thenReturn(Optional.of(boundParticipant(OWNER, SS_HOST)));
        when(identityHubClient.createParticipantContext(argThat(request ->
                PARTICIPANT_ID.equals(request.participantContextId()) && !request.reanchorMemberIdOnConflict())))
                .thenReturn(true);

        var anchor = service.ensureParticipantContext(GENERIC_CONTEXT);

        assertThat(anchor).isTrue();
    }

    @Test
    void ensureParticipantContextReportsUnconfirmedForSystemWhenReanchorUnconfirmed() {
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(boundSystemParticipant(SS_HOST)));
        when(identityHubClient.createParticipantContext(argThat(request ->
                ParticipantIdentifierScheme.SYSTEM_SEGMENT.equals(request.participantContextId())
                        && request.reanchorMemberIdOnConflict())))
                .thenReturn(false);

        var anchor = service.ensureParticipantContext(SYSTEM_CONTEXT);

        assertThat(anchor).isFalse();
    }

    @Test
    void ensureParticipantContextReportsConfirmedForSystemWhenReanchorConfirmed() {
        when(dsParticipantRepository.findSystemParticipant()).thenReturn(Optional.of(boundSystemParticipant(SS_HOST)));
        when(identityHubClient.createParticipantContext(argThat(request ->
                ParticipantIdentifierScheme.SYSTEM_SEGMENT.equals(request.participantContextId())
                        && request.reanchorMemberIdOnConflict())))
                .thenReturn(true);

        var anchor = service.ensureParticipantContext(SYSTEM_CONTEXT);

        assertThat(anchor).isTrue();
    }

    // --- ensureMembershipCredential / readContextStatus (SYSTEM re-anchor) ---

    @Test
    void ensureMembershipCredentialForSystemParticipantIsIdempotentWhileActiveCredentialExists() {
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OWNER)))
                .thenReturn(CredentialStatus.ISSUED.name());

        assertThat(service.ensureMembershipCredential(SYSTEM_CONTEXT))
                .isEqualTo(CredentialStatus.ISSUED);
        assertThat(service.ensureMembershipCredential(SYSTEM_CONTEXT))
                .isEqualTo(CredentialStatus.ISSUED);

        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialForSystemSkipsWhenCredentialSubjectMatchesCurrentOwner() {
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OWNER)))
                .thenReturn(CredentialStatus.ISSUED.name());

        var status = service.ensureMembershipCredential(SYSTEM_CONTEXT);

        assertThat(status).isEqualTo(CredentialStatus.ISSUED);
        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialForSystemSkipsWhenSubjectRequestIsPendingInFlight() {
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OWNER)))
                .thenReturn(HUB_REQUESTED);

        var status = service.ensureMembershipCredential(SYSTEM_CONTEXT);

        assertThat(status).isEqualTo(CredentialStatus.PENDING);
        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialForSystemIssuesWhenNoActiveCredentialExists() {
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OWNER)))
                .thenReturn(null);

        var status = service.ensureMembershipCredential(SYSTEM_CONTEXT);

        assertThat(status).isEqualTo(CredentialStatus.PENDING);
        verify(identityHubClient).requestMembershipCredential(eq(ParticipantIdentifierScheme.SYSTEM_SEGMENT), any(),
                eq(ownerHolderPidSlot0(OWNER)), anyString(), anyString(), anyString());
    }

    @Test
    void ensureMembershipCredentialForSystemReanchorsAndIssuesOnNewOwnerWhenOwnerChangesWithoutRevokingOldCredential() {
        // Stale credential from the previous owner (OWNER) is left ISSUED at its own base; the new owner's
        // base has never been used, so the mismatch surfaces as "nothing active there yet" and a fresh
        // credential is issued on the new owner (OTHER_MEMBER) — the old one is neither read nor touched.
        lenient().when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OWNER)))
                .thenReturn(CredentialStatus.ISSUED.name());
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OTHER_MEMBER)))
                .thenReturn(null);

        var status = service.ensureMembershipCredential(SYSTEM_CONTEXT_OTHER_OWNER);

        assertThat(status).isEqualTo(CredentialStatus.PENDING);
        verify(identityHubClient).requestMembershipCredential(eq(ParticipantIdentifierScheme.SYSTEM_SEGMENT), any(),
                eq(ownerHolderPidSlot0(OTHER_MEMBER)), anyString(), anyString(), anyString());
        verify(identityHubClient, never()).requestMembershipCredential(eq(ParticipantIdentifierScheme.SYSTEM_SEGMENT), any(),
                eq(ownerHolderPidSlot0(OWNER)), anyString(), anyString(), anyString());
    }

    @Test
    void readContextStatusForSystemReflectsCredentialAnchoredToCurrentOwner() {
        givenContextCreated(SYSTEM_CONTEXT);
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OWNER)))
                .thenReturn(CredentialStatus.ISSUED.name());
        when(identityHubClient.getCredentialRequestState(ownerHolderPidSlot0(OTHER_MEMBER)))
                .thenReturn(null);

        assertThat(service.readContextStatus(SYSTEM_CONTEXT).requestStatus())
                .isEqualTo(CredentialStatus.ISSUED);
        assertThat(service.readContextStatus(SYSTEM_CONTEXT_OTHER_OWNER).requestStatus())
                .isEqualTo(CredentialStatus.ABSENT);
    }

    @Test
    void ensureMembershipCredentialForNonSystemKindsUsesUnsaltedHolderPidRegardlessOfMemberId() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0)).thenReturn(CredentialStatus.ISSUED.name());

        var status = service.ensureMembershipCredential(new ParticipantContext(PARTICIPANT_ID, ParticipantKind.MEMBER, MEMBER));

        assertThat(status).isEqualTo(CredentialStatus.ISSUED);
    }

    @Test
    void holderPidsDifferBetweenSecurityServersHostingTheSameMember() {
        var otherServerConf = mock(ServerConfEntity.class);
        var otherOwnerEntity = mock(ClientEntity.class);
        lenient().when(otherOwnerEntity.getIdentifier()).thenReturn(ClientIdEntityFactory.create(OTHER_MEMBER));
        when(otherServerConf.getOwner()).thenReturn(otherOwnerEntity);
        when(otherServerConf.getServerCode()).thenReturn("SS1");
        var otherServerConfRepository = mock(ServerConfRepository.class);
        when(otherServerConfRepository.getServerConf()).thenReturn(otherServerConf);
        var otherResolver = new OwnSecurityServerResolver(
                new ServerConfRepositoryIdentitySource(otherServerConfRepository), globalConfProvider);
        var otherService = new DataspaceProvisioningService(adminServiceProperties, identityHubClient,
                controlPlaneClient, clientRepository, otherResolver, dsParticipantRepository, globalConfProvider,
                new DataspaceDidAuthority(otherResolver, adminServiceProperties),
                new IdentityHubHostResolver(adminServiceProperties, otherResolver));
        var memberContext = new ParticipantContext(PARTICIPANT_ID, ParticipantKind.MEMBER, MEMBER);
        var otherHolderPid = holderPidBase(PARTICIPANT_ID, OTHER_MEMBER, "SS1");

        service.ensureMembershipCredential(memberContext);
        otherService.ensureMembershipCredential(memberContext);

        assertThat(otherHolderPid).isNotEqualTo(HOLDER_PID_SLOT0);
        verify(identityHubClient).requestMembershipCredential(eq(PARTICIPANT_ID), any(), eq(HOLDER_PID_SLOT0),
                anyString(), anyString(), anyString());
        verify(identityHubClient).requestMembershipCredential(eq(PARTICIPANT_ID), any(), eq(otherHolderPid),
                anyString(), anyString(), anyString());
    }

    @Test
    void holderPidsDifferBetweenSecurityServersWithTheSameOwnerForMemberAndSystemContexts() {
        var otherServerConf = mock(ServerConfEntity.class);
        var ownerEntity = mock(ClientEntity.class);
        lenient().when(ownerEntity.getIdentifier()).thenReturn(ClientIdEntityFactory.create(OWNER));
        when(otherServerConf.getOwner()).thenReturn(ownerEntity);
        when(otherServerConf.getServerCode()).thenReturn("SS1");
        var otherServerConfRepository = mock(ServerConfRepository.class);
        when(otherServerConfRepository.getServerConf()).thenReturn(otherServerConf);
        var otherResolver = new OwnSecurityServerResolver(
                new ServerConfRepositoryIdentitySource(otherServerConfRepository), globalConfProvider);
        var otherService = new DataspaceProvisioningService(adminServiceProperties, identityHubClient,
                controlPlaneClient, clientRepository, otherResolver, dsParticipantRepository, globalConfProvider,
                new DataspaceDidAuthority(otherResolver, adminServiceProperties),
                new IdentityHubHostResolver(adminServiceProperties, otherResolver));

        service.ensureMembershipCredential(SYSTEM_CONTEXT);
        otherService.ensureMembershipCredential(SYSTEM_CONTEXT);
        service.ensureMembershipCredential(GENERIC_CONTEXT);
        otherService.ensureMembershipCredential(GENERIC_CONTEXT);

        for (var participantId : List.of(ParticipantIdentifierScheme.SYSTEM_SEGMENT, PARTICIPANT_ID)) {
            verify(identityHubClient).requestMembershipCredential(eq(participantId), any(),
                    eq(holderPidBase(participantId, OWNER, "SS0")), anyString(), anyString(), anyString());
            verify(identityHubClient).requestMembershipCredential(eq(participantId), any(),
                    eq(holderPidBase(participantId, OWNER, "SS1")), anyString(), anyString(), anyString());
        }
    }

    @Test
    void holderPidSlotSuffixesFollowTheHostingServerBase() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0))
                .thenReturn(CredentialStatus.ERROR.name());
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT1))
                .thenReturn(CredentialStatus.ISSUED.name());
        givenContextCreated(GENERIC_CONTEXT);

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.ISSUED);
        assertThat(service.readContextStatus(GENERIC_CONTEXT).requestStatus()).isEqualTo(CredentialStatus.ISSUED);
        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void holderPidIsStableAcrossCallsSoEarlierRequestIsFound() {
        when(identityHubClient.getCredentialRequestState(HOLDER_PID_SLOT0))
                .thenReturn(null)
                .thenReturn(HUB_REQUESTED);

        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.PENDING);
        assertThat(service.ensureMembershipCredential(GENERIC_CONTEXT)).isEqualTo(CredentialStatus.PENDING);
        verify(identityHubClient, times(1)).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void ensureMembershipCredentialForSystemWithUnknownOwnerReturnsUnknownWithoutTouchingHub() {
        var status = service.ensureMembershipCredential(SYSTEM_CONTEXT_NO_OWNER);

        assertThat(status).isEqualTo(CredentialStatus.UNKNOWN);
        verify(identityHubClient, never()).getCredentialRequestState(any());
        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void readContextStatusForSystemWithUnknownOwnerReturnsUnknownWithoutReadingRequests() {
        givenContextCreated(SYSTEM_CONTEXT_NO_OWNER);

        var status = service.readContextStatus(SYSTEM_CONTEXT_NO_OWNER);

        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.UNKNOWN);
        verify(identityHubClient, never()).getCredentialRequestState(any());
    }

    @Test
    void ensureMembershipCredentialReturnsUnknownWithoutTouchingHubWhenOwnerNotInitialised() {
        givenServerConfWithoutOwner();

        var status = service.ensureMembershipCredential(GENERIC_CONTEXT);

        assertThat(status).isEqualTo(CredentialStatus.UNKNOWN);
        verify(identityHubClient, never()).getCredentialRequestState(any());
        verify(identityHubClient, never()).requestMembershipCredential(any(), any(), any(), any(), any(), any());
    }

    @Test
    void readContextStatusReturnsUnknownWithoutReadingRequestsWhenOwnerNotInitialised() {
        givenServerConfWithoutOwner();
        givenContextCreated(GENERIC_CONTEXT);

        var status = service.readContextStatus(GENERIC_CONTEXT);

        assertThat(status.requestStatus()).isEqualTo(CredentialStatus.UNKNOWN);
        verify(identityHubClient, never()).getCredentialRequestState(any());
    }

    private static String ownerHolderPidSlot0(ClientId owner) {
        return holderPidBase(ParticipantIdentifierScheme.SYSTEM_SEGMENT, owner, "SS0");
    }

    private static String holderPidBase(String participantId, ClientId owner, String serverCode) {
        return participantId + "-" + ParticipantIdentifierScheme.memberCtxId(owner) + ":" + serverCode
                + "-xroad-membership-credential-request";
    }

    // --- decommissioned bindings are treated as unbound ---

    @Test
    void ensureParticipantContextRefusesAMemberWhoseBindingRowIsDecommissionedBeforeAnyWrite() {
        var decommissioned = boundParticipant(MEMBER, SS_HOST);
        decommissioned.setState(ParticipantState.DECOMMISSIONED);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(decommissioned));

        assertRefusedForMissingBinding(MEMBER_CONTEXT);
    }

    private void assertRefusedForMissingBinding(ParticipantContext context) {
        assertThatThrownBy(() -> service.ensureParticipantContext(context))
                .isInstanceOf(XrdRuntimeException.class)
                .satisfies(e -> assertThat(((XrdRuntimeException) e).getErrorCode())
                        .isEqualTo(ErrorCode.DSP_PROVISIONING_FAILED.code()));

        verifyNoInteractions(identityHubClient, controlPlaneClient);
    }

    @Test
    void readContextStatusReportsUnboundWhenBoundRowIsDecommissioned() {
        var decommissioned = boundParticipant(MEMBER, SS_HOST);
        decommissioned.setState(ParticipantState.DECOMMISSIONED);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(decommissioned));

        assertThat(service.readContextStatus(MEMBER_CONTEXT).identityStatus()).isEqualTo(IdentityStatus.UNBOUND);
    }

    @Test
    void readContextStatusReportsVersionUnsupportedForUnknownSchemeVersion() {
        var bound = boundParticipant(MEMBER, SS_HOST);
        bound.setSchemeVersion("v0");
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.of(bound));

        assertThat(service.readContextStatus(MEMBER_CONTEXT).identityStatus())
                .isEqualTo(IdentityStatus.VERSION_UNSUPPORTED);
    }

    @Test
    void readContextStatusReportsOkForBoundRowWithoutRegisteredAddress() {
        lenient().when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER))
                .thenReturn(Optional.of(boundParticipant(MEMBER, SS_HOST)));

        assertThat(service.readContextStatus(MEMBER_CONTEXT).identityStatus()).isEqualTo(IdentityStatus.OK);
    }

    @Test
    void readContextStatusReportsUnboundWithoutRegisteredAddressWhenNoRowExists() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);
        when(dsParticipantRepository.findByMemberIdentifier(MEMBER)).thenReturn(Optional.empty());

        assertThat(service.readContextStatus(MEMBER_CONTEXT).identityStatus()).isEqualTo(IdentityStatus.UNBOUND);
    }

    // --- registeredAddressKnown ---

    @Test
    void registeredAddressKnownIsFalseWhileGlobalConfIsNotReadable() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID))
                .thenThrow(XrdRuntimeException.systemInternalError("Shared params for instance identifier TEST not found"));

        assertThat(service.registeredAddressKnown()).isFalse();
    }

    @Test
    void registeredAddressKnownIsFalseWhileRegistrationIsNotInGlobalConf() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);

        assertThat(service.registeredAddressKnown()).isFalse();
    }

    @Test
    void registeredAddressKnownIsTrueForRegisteredServer() {
        assertThat(service.registeredAddressKnown()).isTrue();
    }

    // --- bindingHold ---

    @Test
    void bindingHoldIsHeldWhenABindingDiffersAndEveryDifferingDidCanBeMinted() {
        when(dsParticipantRepository.findDifferingBindings(argThat(matcher -> matcher.authorityHostMatches(SS_ADDRESS))))
                .thenReturn(List.of(boundSystemParticipant("old.example.test:7183"),
                        boundParticipant(MEMBER, "old.example.test:7183")));

        assertThat(service.bindingHold()).isEqualTo(DataspaceProvisioningService.BindingHold.HELD);
    }

    @Test
    void bindingHoldIsNoneWhenTheRepositoryFindsNoDifferingBinding() {
        when(dsParticipantRepository.findDifferingBindings(any())).thenReturn(List.of());

        assertThat(service.bindingHold()).isEqualTo(DataspaceProvisioningService.BindingHold.NONE);
    }

    @Test
    void bindingHoldIsNoneWithoutAQueryWhileTheAddressIsNotRegistered() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(null);

        assertThat(service.bindingHold()).isEqualTo(DataspaceProvisioningService.BindingHold.NONE);
        verifyNoInteractions(dsParticipantRepository);
    }

    @Test
    void bindingHoldIsAddressCannotCarryDidWhenABindingDiffersAndTheSystemDidCannotBeMinted() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(SS_ADDRESS + ":8443");
        when(dsParticipantRepository.findDifferingBindings(any()))
                .thenReturn(List.of(boundSystemParticipant("old.example.test:7183")));

        assertThat(service.bindingHold()).isEqualTo(DataspaceProvisioningService.BindingHold.ADDRESS_CANNOT_CARRY_DID);
    }

    @Test
    void bindingHoldIsNoneWhenNoBindingDiffersEvenIfTheSystemDidCannotBeMinted() {
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(SS_ADDRESS + ":8443");
        when(dsParticipantRepository.findDifferingBindings(any())).thenReturn(List.of());

        assertThat(service.bindingHold()).isEqualTo(DataspaceProvisioningService.BindingHold.NONE);
    }

    @Test
    void bindingHoldIsAddressCannotCarryDidWhenTheSystemDidFitsButAMemberDidIsTooLong() {
        var host = DidLengthTestHosts.hostForMemberDidLength(MEMBER, ParticipantIdentifierScheme.MAX_DID_LENGTH + 1);
        when(globalConfProvider.getSecurityServerAddress(SERVER_ID)).thenReturn(host);
        when(dsParticipantRepository.findDifferingBindings(any()))
                .thenReturn(List.of(boundSystemParticipant("old.example.test:7183"),
                        boundParticipant(MEMBER, "old.example.test:7183")));

        assertThat(didAuthority().mintSystemDid()).isInstanceOf(DidMintResult.Minted.class);
        assertThat(service.bindingHold()).isEqualTo(DataspaceProvisioningService.BindingHold.ADDRESS_CANNOT_CARRY_DID);
    }

    @Test
    void bindingHoldIsAddressCannotCarryDidWhenAMemberIdentifierCannotBeEncoded() {
        var didAuthority = mock(DataspaceDidAuthority.class);
        when(didAuthority.mintSystemDid()).thenReturn(new DidMintResult.Minted(
                ParticipantIdentifierScheme.systemDid(SS_HOST)));
        when(didAuthority.mintMemberDid(MEMBER))
                .thenThrow(XrdRuntimeException.systemException(ErrorCode.VALIDATION_ERROR, "cannot be encoded"));
        when(dsParticipantRepository.findDifferingBindings(any()))
                .thenReturn(List.of(boundSystemParticipant("old.example.test:7183"),
                        boundParticipant(MEMBER, "old.example.test:7183")));
        var ownSecurityServerResolver = new OwnSecurityServerResolver(
                new ServerConfRepositoryIdentitySource(serverConfRepository), globalConfProvider);
        var holdService = new DataspaceProvisioningService(adminServiceProperties, identityHubClient,
                controlPlaneClient, clientRepository, ownSecurityServerResolver, dsParticipantRepository,
                globalConfProvider, didAuthority, new IdentityHubHostResolver(adminServiceProperties, ownSecurityServerResolver));

        assertThat(holdService.bindingHold()).isEqualTo(DataspaceProvisioningService.BindingHold.ADDRESS_CANNOT_CARRY_DID);
    }

    // --- decommissionedParticipants / teardownParticipant ---

    @Test
    void decommissionedParticipantsReturnsBoundRowsMarkedDecommissioned() {
        var decommissioned = boundParticipant(MEMBER, SS_HOST);
        decommissioned.setState(ParticipantState.DECOMMISSIONED);
        decommissioned.setId(42L);
        when(dsParticipantRepository.findDecommissioned()).thenReturn(List.of(decommissioned));

        var tombstones = service.decommissionedParticipants();

        assertThat(tombstones).containsExactly(
                new DataspaceProvisioningService.TombstonedParticipant(42L, ParticipantIdentifierScheme.memberCtxId(MEMBER)));
    }

    @Test
    void teardownParticipantDeletesControlPlaneThenHubThenRow() {
        var tombstone = new DataspaceProvisioningService.TombstonedParticipant(7L, PARTICIPANT_ID);

        service.teardownParticipant(tombstone);

        var order = inOrder(controlPlaneClient, identityHubClient, dsParticipantRepository);
        order.verify(controlPlaneClient).deleteParticipantContext(PARTICIPANT_ID);
        order.verify(identityHubClient).deleteParticipantContext(PARTICIPANT_ID);
        order.verify(dsParticipantRepository).delete(7L);
    }

    @Test
    void teardownParticipantLogsConvergenceOutcome() {
        var tombstone = new DataspaceProvisioningService.TombstonedParticipant(7L, PARTICIPANT_ID);

        service.teardownParticipant(tombstone);

        assertThat(appender.list)
                .filteredOn(event -> event.getLevel() == Level.INFO)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anySatisfy(message -> assertThat(message)
                        .contains(PARTICIPANT_ID)
                        .containsIgnoringCase("control plane")
                        .containsIgnoringCase("identity hub")
                        .containsIgnoringCase("row"));
    }

    private void givenServerConfWithOwner(ClientId owner) {
        var ownerEntity = clientWith(owner);
        var serverConf = mock(ServerConfEntity.class);
        when(serverConf.getOwner()).thenReturn(ownerEntity);
        lenient().when(serverConf.getServerCode()).thenReturn(SERVER_ID.getServerCode());
        when(serverConfRepository.getServerConf()).thenReturn(serverConf);
    }

    private void givenServerConfWithoutOwner() {
        var serverConf = mock(ServerConfEntity.class);
        when(serverConf.getOwner()).thenReturn(null);
        when(serverConfRepository.getServerConf()).thenReturn(serverConf);
    }

    private ClientEntity clientWith(ClientId id) {
        return clientWith(id, Client.STATUS_REGISTERED);
    }

    private ClientEntity clientWith(ClientId id, String clientStatus) {
        var entity = mock(ClientEntity.class);
        lenient().when(entity.getIdentifier()).thenReturn(ClientIdEntityFactory.create(id));
        lenient().when(entity.getClientStatus()).thenReturn(clientStatus);
        return entity;
    }

    private DsParticipantEntity boundParticipant(ClientId member, String ssHost) {
        var participant = new DsParticipantEntity();
        participant.setParticipantType(ParticipantType.MEMBER);
        participant.setMemberIdentifier(ClientIdEntityFactory.create(member));
        participant.setCtxId(ParticipantIdentifierScheme.memberCtxId(member));
        participant.setDid(ParticipantIdentifierScheme.memberDid(member, ssHost).toString());
        participant.setSchemeVersion(ParticipantIdentifierScheme.SCHEME_VERSION);
        participant.setState(ParticipantState.ACTIVE);
        return participant;
    }

    private DsParticipantEntity boundSystemParticipant(String ssHost) {
        var participant = new DsParticipantEntity();
        participant.setParticipantType(ParticipantType.SYSTEM);
        participant.setCtxId(ParticipantIdentifierScheme.SYSTEM_SEGMENT);
        participant.setDid(ParticipantIdentifierScheme.systemDid(ssHost).toString());
        participant.setSchemeVersion(ParticipantIdentifierScheme.SCHEME_VERSION);
        participant.setState(ParticipantState.ACTIVE);
        return participant;
    }

    private static String slashForm(ClientId id) {
        return "%s/%s/%s".formatted(id.getXRoadInstance(), id.getMemberClass(), id.getMemberCode());
    }

    private CreateParticipantContextRequest capturedIhCreateRequest() {
        var captor = ArgumentCaptor.forClass(CreateParticipantContextRequest.class);
        verify(identityHubClient).createParticipantContext(captor.capture());
        return captor.getValue();
    }

    private void givenContextCreated(ParticipantContext context) {
        var did = context.kind() == ParticipantKind.SYSTEM
                ? ParticipantIdentifierScheme.systemDid(SS_HOST)
                : ParticipantIdentifierScheme.memberDid(context.memberId(), SS_HOST);
        when(identityHubClient.contextDid(context.participantId())).thenReturn(Optional.of(did));
    }
}
