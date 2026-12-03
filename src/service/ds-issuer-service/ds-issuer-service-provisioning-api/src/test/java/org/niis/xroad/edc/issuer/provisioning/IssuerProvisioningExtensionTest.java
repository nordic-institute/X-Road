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
package org.niis.xroad.edc.issuer.provisioning;

import io.grpc.stub.StreamObserver;
import org.eclipse.edc.identityhub.spi.did.DidDocumentService;
import org.eclipse.edc.identityhub.spi.keypair.KeyPairService;
import org.eclipse.edc.identityhub.spi.keypair.model.KeyPairResource;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyDescriptor;
import org.eclipse.edc.issuerservice.spi.issuance.attestation.AttestationDefinitionService;
import org.eclipse.edc.issuerservice.spi.issuance.credentialdefinition.CredentialDefinitionService;
import org.eclipse.edc.keys.spi.PrivateKeyResolver;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.edc.extension.rpc.GrpcServiceRegistry;
import org.niis.xroad.edc.issuer.provisioning.proto.AddIssuerKeyReq;
import org.niis.xroad.edc.issuer.provisioning.proto.AddIssuerKeyResp;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.ds.identity.IssuerKeyStores.CENTRAL_SERVER_SECRET_STORE_ID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.ISSUER_DID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.PARTICIPANT_CONTEXT_ID;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.alias;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.didResourceWithMethod;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.keyId;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.newKeyPair;
import static org.niis.xroad.edc.issuer.provisioning.IssuerKeyFixtures.participantContext;

@ExtendWith(MockitoExtension.class)
class IssuerProvisioningExtensionTest {

    @Mock
    private IdentityHubParticipantContextService participantContextService;
    @Mock
    private AttestationDefinitionService attestationDefinitionService;
    @Mock
    private CredentialDefinitionService credentialDefinitionService;
    @Mock
    private KeyPairService keyPairService;
    @Mock
    private DidDocumentService didDocumentService;
    @Mock
    private PrivateKeyResolver privateKeyResolver;
    @Mock
    private GrpcServiceRegistry grpcServiceRegistry;
    @Mock
    private Monitor monitor;
    @Mock
    private ServiceExtensionContext context;
    @Mock
    private StreamObserver<AddIssuerKeyResp> addKeyResponseObserver;

    private IssuerProvisioningExtension extension;

    @BeforeEach
    void setUp() throws Exception {
        extension = new IssuerProvisioningExtension();
        setField(extension, "participantContextService", participantContextService);
        setField(extension, "attestationDefinitionService", attestationDefinitionService);
        setField(extension, "credentialDefinitionService", credentialDefinitionService);
        setField(extension, "keyPairService", keyPairService);
        setField(extension, "didDocumentService", didDocumentService);
        setField(extension, "privateKeyResolver", privateKeyResolver);
        setField(extension, "grpcServiceRegistry", grpcServiceRegistry);
        setField(extension, "monitor", monitor);
    }

    @Test
    void initializeRegistersServiceOntoRegistry() {
        extension.initialize(context);

        verify(grpcServiceRegistry).register(any(IssuerProvisioningGrpcService.class));
    }

    @Test
    void initializeWiresEveryCollaboratorIntoTheIssuerKeyManager() {
        var serviceCaptor = ArgumentCaptor.forClass(IssuerProvisioningGrpcService.class);
        extension.initialize(context);
        verify(grpcServiceRegistry).register(serviceCaptor.capture());
        stubAddThatEndsInARevokeThatFails();

        serviceCaptor.getValue().addIssuerKey(AddIssuerKeyReq.newBuilder()
                .setParticipantContextId(PARTICIPANT_CONTEXT_ID)
                .setKeyStoreId(CENTRAL_SERVER_SECRET_STORE_ID)
                .build(), addKeyResponseObserver);

        verify(addKeyResponseObserver).onError(any(Throwable.class));
        verify(monitor).warning(argThat((String message) -> message.contains(keyId(1))
                && message.contains("revoke refused")));
    }

    private void stubAddThatEndsInARevokeThatFails() {
        var records = new ArrayList<KeyPairResource>();
        when(participantContextService.getParticipantContext(PARTICIPANT_CONTEXT_ID))
                .thenReturn(ServiceResult.success(participantContext()));
        when(keyPairService.query(any(QuerySpec.class))).thenAnswer(_ -> ServiceResult.success(List.copyOf(records)));
        when(keyPairService.addKeyPair(eq(PARTICIPANT_CONTEXT_ID), any(KeyDescriptor.class), eq(false))).thenAnswer(invocation -> {
            records.add(newKeyPair(invocation.getArgument(1)));
            return ServiceResult.success();
        });
        when(didDocumentService.findById(ISSUER_DID)).thenReturn(didResourceWithMethod(keyId(1)));
        when(privateKeyResolver.resolvePrivateKey(PARTICIPANT_CONTEXT_ID, alias(1)))
                .thenReturn(Result.failure("not in the vault"));
        when(keyPairService.revokeKey(any(), any())).thenReturn(ServiceResult.unexpected("revoke refused"));
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        var field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
