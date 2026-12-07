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

import org.eclipse.edc.iam.did.spi.resolution.DidResolverRegistry;
import org.eclipse.edc.identityhub.spi.credential.request.store.HolderCredentialRequestStore;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.CredentialRequestManager;
import org.eclipse.edc.identityhub.spi.verifiablecredentials.store.CredentialStore;
import org.eclipse.edc.participantcontext.spi.config.service.ParticipantContextConfigService;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.edc.sql.QueryExecutor;
import org.eclipse.edc.transaction.datasource.spi.DataSourceRegistry;
import org.eclipse.edc.transaction.spi.TransactionContext;
import org.niis.xroad.common.rpc.server.RpcResponseHandler;
import org.niis.xroad.ds.identityhub.memberid.ParticipantMemberIdConfig;
import org.niis.xroad.edc.extension.rpc.GrpcServiceRegistry;

import java.time.Clock;

/**
 * EDC ServiceExtension that registers the IdentityHub provisioning gRPC service onto the runtime's shared gRPC server.
 */
@Extension(value = IdentityHubProvisioningExtension.EXTENSION_NAME)
public class IdentityHubProvisioningExtension implements ServiceExtension {

    public static final String EXTENSION_NAME = "X-Road IdentityHub Provisioning gRPC Extension";

    @Inject
    private IdentityHubParticipantContextService participantContextService;

    @Inject
    private ParticipantContextConfigService participantContextConfigService;

    @Inject
    private CredentialRequestManager credentialRequestManager;

    @Inject
    private CredentialStore credentialStore;

    @Inject
    private HolderCredentialRequestStore holderCredentialRequestStore;

    @Inject
    private Clock clock;

    @Inject
    private DataSourceRegistry dataSourceRegistry;

    @Inject
    private TransactionContext transactionContext;

    @Inject
    private TypeManager typeManager;

    @Inject
    private QueryExecutor queryExecutor;

    @Inject
    private DidResolverRegistry didResolverRegistry;

    @Inject
    private GrpcServiceRegistry grpcServiceRegistry;

    @Inject
    private Monitor monitor;

    private IdentityHubProvisioningGrpcService grpcService;

    @Override
    public String name() {
        return EXTENSION_NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var recordsPurger = new ParticipantCredentialRecordsPurger(credentialStore, dataSourceRegistry,
                DataSourceRegistry.DEFAULT_DATASOURCE, transactionContext, typeManager::getMapper, queryExecutor);
        var credentialStateLookup = new CredentialStateLookup(credentialStore, monitor);
        var membershipCredentialBackoff = new MembershipCredentialBackoff(holderCredentialRequestStore, clock);
        grpcService = new IdentityHubProvisioningGrpcService(
                participantContextService, new ParticipantMemberIdConfig(participantContextConfigService),
                credentialRequestManager, recordsPurger, credentialStateLookup,
                new MembershipCredentialStatusLookup(holderCredentialRequestStore, credentialStateLookup,
                        membershipCredentialBackoff, monitor),
                membershipCredentialBackoff,
                didResolverRegistry, new RpcResponseHandler(), monitor);
        grpcServiceRegistry.register(grpcService);
        monitor.info("Initialized extension: " + EXTENSION_NAME);
    }

    @Override
    public void shutdown() {
        if (grpcService != null) {
            grpcService.close();
        }
    }
}
