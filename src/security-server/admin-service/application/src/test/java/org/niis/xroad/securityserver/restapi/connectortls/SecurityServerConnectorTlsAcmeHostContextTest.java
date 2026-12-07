/*
 * The MIT License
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
package org.niis.xroad.securityserver.restapi.connectortls;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.niis.xroad.common.vault.DsTlsEnrollmentMethod;
import org.niis.xroad.common.vault.DsTlsEnrollmentStatus;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;
import org.niis.xroad.restapi.dstls.DsTlsCertificateStoredEvent;
import org.niis.xroad.restapi.service.DsTlsCertificateService;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties;
import org.niis.xroad.securityserver.restapi.scheduling.DataspaceParticipantProvisioningWorker;
import org.niis.xroad.securityserver.restapi.service.IdentityHubHostResolver;
import org.niis.xroad.securityserver.restapi.util.MailNotificationHelper;
import org.niis.xroad.serverconf.impl.ownserver.OwnAddress;
import org.niis.xroad.serverconf.impl.ownserver.OwnSecurityServerResolver;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityServerConnectorTlsAcmeHostContextTest {

    @Mock
    private AdminServiceProperties adminServiceProperties;
    @Mock
    private AdminServiceProperties.Dataspace dataspace;
    @Mock
    private MailNotificationHelper mailNotificationHelper;
    @Mock
    private GlobalConfProvider globalConfProvider;
    @Mock
    private DsTlsCertificateService connectorTlsCertificateService;
    @Mock
    private OwnSecurityServerResolver ownSecurityServerResolver;
    @Mock
    private DataspaceParticipantProvisioningWorker provisioningTrigger;

    private SecurityServerConnectorTlsAcmeHostContext hostContext;

    @BeforeEach
    void setUp() {
        lenient().when(adminServiceProperties.getDataspace()).thenReturn(dataspace);
        hostContext = new SecurityServerConnectorTlsAcmeHostContext(adminServiceProperties, mailNotificationHelper,
                globalConfProvider, connectorTlsCertificateService,
                new IdentityHubHostResolver(adminServiceProperties, ownSecurityServerResolver), provisioningTrigger);
    }

    @Test
    void getPublicHostnameShouldReturnNullWhenNeitherTheUrlNorARegisteredAddressIsKnown() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.NotRegistered(null));

        assertThat(hostContext.getPublicHostname()).isNull();
    }

    @Test
    void getPublicHostnameShouldReturnNullWhenTheUrlIsBlankAndNoAddressIsRegistered() {
        when(dataspace.getIdentityHubUrl()).thenReturn("   ");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.NotRegistered(null));

        assertThat(hostContext.getPublicHostname()).isNull();
    }

    @Test
    void getPublicHostnameShouldReturnTheRegisteredAddressWhenNoIdentityHubUrlIsConfigured() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "ss.example.org"));

        assertThat(hostContext.getPublicHostname()).isEqualTo("ss.example.org");
    }

    @Test
    void getPublicHostnameShouldPreferTheConfiguredUrlOverTheRegisteredAddress() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://ds.example.org:7182");

        assertThat(hostContext.getPublicHostname()).isEqualTo("ds.example.org");
        verifyNoInteractions(ownSecurityServerResolver);
    }

    @Test
    void getPublicHostnameShouldThrowWhenTheConfiguredUrlHasNoHost() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://");

        assertThatIllegalArgumentException().isThrownBy(() -> hostContext.getPublicHostname());
    }

    @Test
    void getRequiredHostnamesShouldBeTheRegisteredAddressOnlyWhenNoIdentityHubUrlIsConfigured() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "SS.Example.org"));

        assertThat(hostContext.getRequiredHostnames()).containsExactly("ss.example.org");
    }

    @Test
    void getRequiredHostnamesShouldListTheRegisteredAddressFirstThenTheOverrideHost() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://Ds.Example.org:7183");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "ss.example.org"));

        assertThat(hostContext.getRequiredHostnames()).containsExactly("ss.example.org", "ds.example.org");
    }

    @Test
    void getRequiredHostnamesShouldHaveOneNameWhenTheOverrideEqualsTheRegisteredAddress() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://SS.example.org:7183");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "ss.example.org"));

        assertThat(hostContext.getRequiredHostnames()).containsExactly("ss.example.org");
    }

    @Test
    void getRequiredHostnamesShouldGiveOneCanonicalNameWhenTheRegisteredAddressAndTheOverrideDifferInCaseAndTrailingDot() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://SS.Example.org.:7183");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "ss.example.org"));

        assertThat(hostContext.getRequiredHostnames()).containsExactly("ss.example.org");
    }

    @Test
    void getRequiredHostnamesShouldDropTheTrailingDotOfTheRegisteredAddressAndTheOverride() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://Ds.Example.org.:7183");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "SS.Example.org."));

        assertThat(hostContext.getRequiredHostnames()).containsExactly("ss.example.org", "ds.example.org");
    }

    @Test
    void getRequiredHostnamesShouldBeEmptyWhileTheServerIsNotRegisteredEvenWithAnOverride() {
        lenient().when(dataspace.getIdentityHubUrl()).thenReturn("https://ds.example.org:7183");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.NotRegistered(null));

        assertThat(hostContext.getRequiredHostnames()).isEmpty();
    }

    @Test
    void storingACertificateThatCoversEveryRequiredNameShouldRetryThePublicationAtOnce() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://ds.example.org:7183");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "ss.example.org"));
        when(connectorTlsCertificateService.getUncoveredHostnames(Set.of("ss.example.org", "ds.example.org")))
                .thenReturn(List.of());

        hostContext.onCertificateStored(new DsTlsCertificateStoredEvent());

        verify(provisioningTrigger).retryPublicationAsync();
    }

    @Test
    void storingACertificateThatLeavesARequiredNameUncoveredShouldNotRetryThePublication() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "ss.example.org"));
        when(connectorTlsCertificateService.getUncoveredHostnames(Set.of("ss.example.org")))
                .thenReturn(List.of("ss.example.org"));

        hostContext.onCertificateStored(new DsTlsCertificateStoredEvent());

        verify(provisioningTrigger, never()).retryPublicationAsync();
    }

    @Test
    void storingACertificateShouldNotRetryThePublicationWhileTheServerIsNotRegistered() {
        lenient().when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.NotRegistered(null));

        hostContext.onCertificateStored(new DsTlsCertificateStoredEvent());

        verify(provisioningTrigger, never()).retryPublicationAsync();
    }

    @Test
    void storingACertificateShouldNotFailWhenTheCoverageCheckFails() {
        when(dataspace.getIdentityHubUrl()).thenReturn("");
        when(ownSecurityServerResolver.address()).thenReturn(new OwnAddress.Registered(null, "ss.example.org"));
        when(connectorTlsCertificateService.getUncoveredHostnames(Set.of("ss.example.org")))
                .thenThrow(new IllegalStateException("vault down"));

        hostContext.onCertificateStored(new DsTlsCertificateStoredEvent());

        verify(provisioningTrigger, never()).retryPublicationAsync();
    }

    @Test
    void getConfiguredHostnameSourceShouldReturnTheRawIdentityHubUrl() {
        when(dataspace.getIdentityHubUrl()).thenReturn("https://");

        assertThat(hostContext.getConfiguredHostnameSource()).isEqualTo("https://");
    }

    @Test
    void getEabAliasShouldBeTheFixedConnectorTlsAlias() {
        assertThat(hostContext.getEabAlias()).isEqualTo(SecurityServerConnectorTlsAcmeHostContext.DS_TLS_ACME_ALIAS);
    }

    @Test
    void getAccountContactsShouldBeEmptyWhenUnconfigured() {
        assertThat(hostContext.getAccountContacts()).isEmpty();
    }

    @Test
    void getAccountContactsShouldReturnTheConfiguredContacts() {
        when(dataspace.getTlsCertificateContacts()).thenReturn(List.of("dstls@example.org"));

        assertThat(hostContext.getAccountContacts()).containsExactly("dstls@example.org");
    }

    @Test
    void getConnectorTlsCertificationAuthoritiesShouldReturnTheOnesApprovedInGlobalconf() {
        when(globalConfProvider.getInstanceIdentifier()).thenReturn("DEV");
        ApprovedConnectorTlsCAInfo caInfo = new ApprovedConnectorTlsCAInfo("Test CA", null, List.of(), "http://testca:8887", null, null);
        when(globalConfProvider.getApprovedConnectorTlsCAs("DEV")).thenReturn(List.of(caInfo));

        assertThat(hostContext.getConnectorTlsCertificationAuthorities()).containsExactly(caInfo);
    }

    @Test
    void notifyEnrollmentSuccessShouldDelegateToMailNotificationHelper() {
        hostContext.notifyEnrollmentSuccess("ds.example.org", true);

        verify(mailNotificationHelper).sendDsTlsAcmeSuccessNotification("ds.example.org", true);
    }

    @Test
    void notifyEnrollmentFailureShouldReportAnEnrollmentFailureWhenNoCertificateIsStoredYet() {
        when(connectorTlsCertificateService.getEnrollmentStatus()).thenReturn(new DsTlsEnrollmentStatus(null, null, "boom"));

        hostContext.notifyEnrollmentFailure("ds.example.org", "boom");

        verify(mailNotificationHelper).sendDsTlsAcmeFailureNotification("ds.example.org", false, "boom");
    }

    @Test
    void notifyEnrollmentFailureShouldReportARenewalFailureWhenACertificateIsAlreadyStored() {
        when(connectorTlsCertificateService.getEnrollmentStatus())
                .thenReturn(new DsTlsEnrollmentStatus(DsTlsEnrollmentMethod.ACME, null, "boom"));

        hostContext.notifyEnrollmentFailure("ds.example.org", "boom");

        verify(mailNotificationHelper).sendDsTlsAcmeFailureNotification("ds.example.org", true, "boom");
    }

    @Test
    void notifyManualCertificateNotCoveringShouldDelegateToMailNotificationHelper() {
        hostContext.notifyManualCertificateNotCovering(Set.of("ds.example.org"));

        verify(mailNotificationHelper).sendDsTlsManualCertificateNotCoveringNotification(Set.of("ds.example.org"));
    }
}
