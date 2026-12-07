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
package org.niis.xroad.securityserver.restapi.scheduling;

import ee.ria.xroad.common.identifier.SecurityServerId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.niis.xroad.common.acme.spring.connectortls.ConnectorTlsAcmeCertificateRenewalWorker;
import org.niis.xroad.common.properties.NodeProperties;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties;
import org.niis.xroad.securityserver.restapi.connectortls.ConnectorTlsAcmeCertificateRenewalSchedulingConfig;
import org.niis.xroad.securityserver.restapi.repository.PendingAddressChangeRepository;
import org.niis.xroad.securityserver.restapi.service.DataspaceReIdentificationService;
import org.niis.xroad.securityserver.restapi.service.DataspaceReadinessPredicates;
import org.niis.xroad.serverconf.impl.entity.PendingAddressChangeEntity;
import org.niis.xroad.serverconf.impl.ownserver.OwnAddress;
import org.niis.xroad.serverconf.impl.ownserver.OwnSecurityServerResolver;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.transaction.PlatformTransactionManager;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.properties.NodeProperties.NODE_TYPE_ENV_VARIABLE;

@ExtendWith(SystemStubsExtension.class)
class PendingAddressChangeSchedulerWiringTest {

    private static final String NEW_ADDRESS = "ss.example.org";
    private static final SecurityServerId.Conf SERVER_ID = SecurityServerId.Conf.create("DEV", "COM", "222", "SS1");

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    private final ConnectorTlsAcmeCertificateRenewalWorker renewalWorker = mock(ConnectorTlsAcmeCertificateRenewalWorker.class);

    @Test
    void aReIdentifiedAddressChangeStartsTheConnectorTlsRenewalAtOnce() {
        variables.set(NODE_TYPE_ENV_VARIABLE, NodeProperties.NodeType.PRIMARY.name().toLowerCase());

        contextRunner().run(context -> {
            context.getBean(PendingAddressChangeGlobalConfCheck.class).check(SERVER_ID);

            verify(renewalWorker, timeout(3000)).execute(any());
            context.close();
        });
    }

    private ApplicationContextRunner contextRunner() {
        var pendingAddressChangeRepository = mock(PendingAddressChangeRepository.class);
        var pending = new PendingAddressChangeEntity();
        pending.setRequestedAddress(NEW_ADDRESS);
        pending.setRequestedAt(Instant.now());
        when(pendingAddressChangeRepository.find()).thenReturn(Optional.of(pending));

        var ownSecurityServerResolver = mock(OwnSecurityServerResolver.class);
        when(ownSecurityServerResolver.address(SERVER_ID)).thenReturn(new OwnAddress.Registered(SERVER_ID, NEW_ADDRESS));

        var readinessPredicates = mock(DataspaceReadinessPredicates.class);
        when(readinessPredicates.isDataspaceReady()).thenReturn(true);

        var adminServiceProperties = mock(AdminServiceProperties.class);
        when(adminServiceProperties.getAcmeRenewalInterval()).thenReturn(3600);
        when(adminServiceProperties.getAcmeRenewalRetryDelay()).thenReturn(60);

        return new ApplicationContextRunner()
                .withUserConfiguration(ConnectorTlsAcmeCertificateRenewalSchedulingConfig.class,
                        PendingAddressChangeGlobalConfCheck.class)
                .withBean(ConnectorTlsAcmeCertificateRenewalWorker.class, () -> renewalWorker)
                .withBean(DataspaceReadinessPredicates.class, () -> readinessPredicates)
                .withBean(PendingAddressChangeRepository.class, () -> pendingAddressChangeRepository)
                .withBean(DataspaceReIdentificationService.class, () -> mock(DataspaceReIdentificationService.class))
                .withBean(OwnSecurityServerResolver.class, () -> ownSecurityServerResolver)
                .withBean(AdminServiceProperties.class, () -> adminServiceProperties)
                .withBean(PlatformTransactionManager.class, () -> mock(PlatformTransactionManager.class));
    }
}
