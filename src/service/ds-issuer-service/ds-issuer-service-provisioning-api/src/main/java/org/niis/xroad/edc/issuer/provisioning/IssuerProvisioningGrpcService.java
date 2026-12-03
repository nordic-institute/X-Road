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
import lombok.RequiredArgsConstructor;
import org.eclipse.edc.iam.did.spi.document.Service;
import org.eclipse.edc.identityhub.spi.did.DidDocumentService;
import org.eclipse.edc.identityhub.spi.did.model.DidState;
import org.eclipse.edc.identityhub.spi.keypair.KeyPairService;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyDescriptor;
import org.eclipse.edc.identityhub.spi.participantcontext.model.KeyPairUsage;
import org.eclipse.edc.identityhub.spi.participantcontext.model.ParticipantManifest;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.model.VerifiableCredentialResource;
import org.eclipse.edc.issuerservice.spi.credentials.CredentialStatusService;
import org.eclipse.edc.issuerservice.spi.issuance.attestation.AttestationDefinitionService;
import org.eclipse.edc.issuerservice.spi.issuance.credentialdefinition.CredentialDefinitionService;
import org.eclipse.edc.issuerservice.spi.issuance.model.AttestationDefinition;
import org.eclipse.edc.issuerservice.spi.issuance.model.CredentialDefinition;
import org.eclipse.edc.issuerservice.spi.issuance.model.MappingDefinition;
import org.eclipse.edc.keys.spi.PrivateKeyResolver;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.query.Criterion;
import org.eclipse.edc.spi.query.QuerySpec;
import org.eclipse.edc.spi.result.ServiceFailure;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.common.rpc.server.RpcResponseHandler;
import org.niis.xroad.edc.issuer.provisioning.proto.AddIssuerKeyReq;
import org.niis.xroad.edc.issuer.provisioning.proto.AddIssuerKeyResp;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignCause;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignOutcome;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CanSignResp;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateAttestationDefinitionReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateAttestationDefinitionResp;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateCredentialDefinitionReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateCredentialDefinitionResp;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateParticipantContextReq;
import org.niis.xroad.edc.issuer.provisioning.proto.CreateParticipantContextResp;
import org.niis.xroad.edc.issuer.provisioning.proto.IssuerProvisioningServiceGrpc;
import org.niis.xroad.edc.issuer.provisioning.proto.ListIssuerKeysReq;
import org.niis.xroad.edc.issuer.provisioning.proto.ListIssuerKeysResp;
import org.niis.xroad.edc.issuer.provisioning.proto.RevokeCredentialReq;
import org.niis.xroad.edc.issuer.provisioning.proto.RevokeCredentialResp;

import java.util.List;
import java.util.Map;

import static org.niis.xroad.common.core.exception.ErrorCode.DSP_PARTICIPANT_CONTEXT_FAILED;
import static org.niis.xroad.common.core.exception.ErrorCode.DSP_PROVISIONING_FAILED;
import static org.niis.xroad.common.core.exception.ErrorCode.PARTICIPANT_CONTEXT_CONFLICT;
import static org.niis.xroad.edc.extension.rpc.EdcProvisioningHelper.failure;
import static org.niis.xroad.edc.extension.rpc.EdcProvisioningHelper.requireSuccessOrConflict;
import static org.niis.xroad.edc.extension.rpc.EdcProvisioningHelper.validateManifestFields;

/**
 * gRPC service that provisions the issuer participant context, attestation definitions and credential
 * definitions by delegating to the EDC issuer-service services directly (no REST admin API).
 *
 * <p>No {@code CreateHolder} RPC is defined here. The issuer runs with
 * {@code edc.issuance.anonymous.allowed=true}, so {@code DcpHolderTokenVerifier} auto-creates
 * an anonymous holder per requesting DID; no holder is ever explicitly provisioned.
 * Re-check this assumption on each EDC version upgrade.
 */
@RequiredArgsConstructor
class IssuerProvisioningGrpcService extends IssuerProvisioningServiceGrpc.IssuerProvisioningServiceImplBase {

    private static final String ISSUER_SERVICE_TYPE = "IssuerService";
    private static final String ISSUER_SERVICE_ID_SUFFIX = "-issuer-service";
    private static final String ADMIN_ROLE = "admin";
    private static final String MGMT_HOLDER_DID_SUFFIX = ":mgmt";
    private static final String EQ_OPERATOR = "=";
    private static final String LT_OPERATOR = "<";

    private final IdentityHubParticipantContextService participantContextService;
    private final AttestationDefinitionService attestationDefinitionService;
    private final CredentialDefinitionService credentialDefinitionService;
    private final CredentialStatusService credentialStatusService;
    private final KeyPairService keyPairService;
    private final DidDocumentService didDocumentService;
    private final PrivateKeyResolver privateKeyResolver;
    private final IssuerKeyManager issuerKeyManager;
    private final RpcResponseHandler responseHandler;
    private final Monitor monitor;

    @Override
    public void createParticipantContext(CreateParticipantContextReq request,
                                         StreamObserver<CreateParticipantContextResp> responseObserver) {
        responseHandler.handleRequest(responseObserver, () -> createParticipantContextInternal(request));
    }

    @Override
    public void createAttestationDefinition(CreateAttestationDefinitionReq request,
                                            StreamObserver<CreateAttestationDefinitionResp> responseObserver) {
        responseHandler.handleRequest(responseObserver, () -> createAttestationDefinitionInternal(request));
    }

    @Override
    public void createCredentialDefinition(CreateCredentialDefinitionReq request,
                                           StreamObserver<CreateCredentialDefinitionResp> responseObserver) {
        responseHandler.handleRequest(responseObserver, () -> createCredentialDefinitionInternal(request));
    }

    @Override
    public void revokeCredential(RevokeCredentialReq request, StreamObserver<RevokeCredentialResp> responseObserver) {
        responseHandler.handleRequest(responseObserver, () -> revokeCredentialInternal(request));
    }

    @Override
    public void canSign(CanSignReq request, StreamObserver<CanSignResp> responseObserver) {
        responseHandler.handleRequest(responseObserver, () -> canSignInternal(request));
    }

    @Override
    public void listIssuerKeys(ListIssuerKeysReq request, StreamObserver<ListIssuerKeysResp> responseObserver) {
        responseHandler.handleRequest(responseObserver, () -> ListIssuerKeysResp.newBuilder()
                .addAllKeys(issuerKeyManager.listKeys(request.getParticipantContextId()))
                .build());
    }

    @Override
    public void addIssuerKey(AddIssuerKeyReq request, StreamObserver<AddIssuerKeyResp> responseObserver) {
        responseHandler.handleRequest(responseObserver, () -> AddIssuerKeyResp.newBuilder()
                .setKey(issuerKeyManager.addKey(request.getParticipantContextId(), request.getKeyStoreId()))
                .build());
    }

    private CreateParticipantContextResp createParticipantContextInternal(CreateParticipantContextReq request) {
        validateManifestFields(request.getParticipantContextId(), request.getDid());
        var manifest = ParticipantManifest.Builder.newInstance()
                .participantContextId(request.getParticipantContextId())
                .did(request.getDid())
                .active(true)
                .scopes(List.of(ADMIN_ROLE))
                .serviceEndpoint(new Service(
                        request.getParticipantContextId() + ISSUER_SERVICE_ID_SUFFIX,
                        ISSUER_SERVICE_TYPE,
                        request.getIssuerServiceUrl()))
                .key(KeyDescriptor.Builder.newInstance()
                        .keyId(request.getKeyId())
                        .privateKeyAlias(request.getPrivateKeyAlias())
                        .keyGeneratorParams(IssuerKeyManager.KEY_GENERATOR_PARAMS)
                        .build())
                .build();

        var result = participantContextService.createParticipantContext(manifest);
        if (result.succeeded()) {
            return CreateParticipantContextResp.getDefaultInstance();
        }
        if (result.reason() == ServiceFailure.Reason.CONFLICT) {
            throw failure(PARTICIPANT_CONTEXT_CONFLICT, request.getParticipantContextId(), result.getFailureDetail());
        }
        throw failure(DSP_PARTICIPANT_CONTEXT_FAILED, request.getParticipantContextId(), result.getFailureDetail());
    }

    private CreateAttestationDefinitionResp createAttestationDefinitionInternal(CreateAttestationDefinitionReq request) {
        var attestationDefinition = AttestationDefinition.Builder.newInstance()
                .id(request.getAttestationDefinitionId())
                .participantContextId(request.getParticipantContextId())
                .attestationType(request.getAttestationType())
                .configuration(Map.of())
                .build();

        var result = attestationDefinitionService.createAttestation(attestationDefinition);
        requireSuccessOrConflict(result, DSP_PROVISIONING_FAILED, request.getAttestationDefinitionId());
        return CreateAttestationDefinitionResp.getDefaultInstance();
    }

    private CreateCredentialDefinitionResp createCredentialDefinitionInternal(CreateCredentialDefinitionReq request) {
        var mappings = request.getMappingsList().stream()
                .map(m -> new MappingDefinition(m.getInput(), m.getOutput(), m.getRequired()))
                .toList();

        var credentialDefinition = CredentialDefinition.Builder.newInstance()
                .id(request.getCredentialDefinitionId())
                .participantContextId(request.getParticipantContextId())
                .credentialType(request.getCredentialType())
                .format(request.getFormat())
                .jsonSchema(request.getJsonSchema())
                .jsonSchemaUrl(request.getJsonSchemaUrl())
                .validity(request.getValiditySeconds())
                .attestations(request.getAttestationsList())
                .mappings(mappings)
                .build();

        var result = credentialDefinitionService.createCredentialDefinition(credentialDefinition);
        requireSuccessOrConflict(result, DSP_PROVISIONING_FAILED, request.getCredentialDefinitionId());
        return CreateCredentialDefinitionResp.getDefaultInstance();
    }

    private RevokeCredentialResp revokeCredentialInternal(RevokeCredentialReq request) {
        validateRevokeFields(request);
        monitor.info("Issuer: revoke request received for holder %s issued before %d"
                .formatted(request.getHolderDid(), request.getIssuedBefore()));

        var queryResult = credentialStatusService.queryCredentials(hostCredentialQuery(request));
        requireSuccessOrConflict(queryResult, DSP_PROVISIONING_FAILED, request.getParticipantContextId());

        var credentialIds = queryResult.getContent().stream()
                .filter(resource -> resource.getVerifiableCredential() != null
                        && resource.getVerifiableCredential().credential() != null)
                .filter(resource -> resource.getVerifiableCredential().credential().getCredentialSubject().stream()
                        .noneMatch(subject -> subject.getId() != null && subject.getId().endsWith(MGMT_HOLDER_DID_SUFFIX)))
                .map(VerifiableCredentialResource::getId)
                .toList();

        for (var credentialId : credentialIds) {
            var revokeResult = credentialStatusService.revokeCredential(request.getParticipantContextId(), credentialId);
            requireSuccessOrConflict(revokeResult, DSP_PROVISIONING_FAILED, credentialId);
            monitor.debug("Issuer: revoked credential %s".formatted(credentialId));
        }

        if (credentialIds.isEmpty()) {
            monitor.info("Issuer: no credentials matched holder %s".formatted(request.getHolderDid()));
        } else {
            monitor.info("Issuer: revoked %d credential(s) for holder %s".formatted(credentialIds.size(), request.getHolderDid()));
        }

        return RevokeCredentialResp.newBuilder().setRevokedCount(credentialIds.size()).build();
    }

    private CanSignResp canSignInternal(CanSignReq request) {
        var participantContextId = request.getParticipantContextId();
        var contextResult = participantContextService.getParticipantContext(participantContextId);
        if (contextResult.failed()) {
            return CanSignResp.newBuilder().setOutcome(CanSignOutcome.ABSENT).build();
        }

        var keyResult = keyPairService.getActiveKeyPairForUsage(participantContextId, KeyPairUsage.CREDENTIAL_SIGNING);
        if (keyResult.failed()) {
            return cannotSign(CanSignCause.NO_ACTIVE_KEY);
        }

        var privateKeyResult = privateKeyResolver.resolvePrivateKey(participantContextId, keyResult.getContent().getPrivateKeyAlias());
        if (privateKeyResult.failed()) {
            return cannotSign(CanSignCause.KEY_SECRET_NOT_READABLE);
        }

        var did = contextResult.getContent().getDid();
        var didResource = didDocumentService.findById(did);
        if (didResource == null || didResource.getStateAsEnum() != DidState.PUBLISHED) {
            return cannotSign(CanSignCause.DID_NOT_PUBLISHED);
        }

        return CanSignResp.newBuilder().setOutcome(CanSignOutcome.CAN_SIGN).setDid(did).build();
    }

    private static CanSignResp cannotSign(CanSignCause cause) {
        return CanSignResp.newBuilder().setOutcome(CanSignOutcome.CANNOT_SIGN).setCause(cause).build();
    }

    private QuerySpec hostCredentialQuery(RevokeCredentialReq request) {
        return QuerySpec.Builder.newInstance()
                .filter(Criterion.criterion("participantContextId", EQ_OPERATOR, request.getParticipantContextId()))
                .filter(Criterion.criterion("holderId", EQ_OPERATOR, request.getHolderDid()))
                .filter(Criterion.criterion("timestamp", LT_OPERATOR, request.getIssuedBefore()))
                .limit(Integer.MAX_VALUE)
                .build();
    }

    private void validateRevokeFields(RevokeCredentialReq request) {
        request.getParticipantContextId();
        if (request.getParticipantContextId().isBlank()) {
            throw XrdRuntimeException.systemException(DSP_PROVISIONING_FAILED, "participantContextId must not be blank");
        }
        request.getHolderDid();
        if (request.getHolderDid().isBlank()) {
            throw XrdRuntimeException.systemException(DSP_PROVISIONING_FAILED, "holderDid must not be blank");
        }
        if (request.getIssuedBefore() <= 0) {
            throw XrdRuntimeException.systemException(DSP_PROVISIONING_FAILED, "issuedBefore must be positive");
        }
    }

}
