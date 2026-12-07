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

import ee.ria.xroad.common.util.CertUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.acme.spring.connectortls.ConnectorTlsAcmeHostContext;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;
import org.niis.xroad.restapi.dstls.DsTlsCertificateStoredEvent;
import org.niis.xroad.restapi.service.DsTlsCertificateService;
import org.niis.xroad.securityserver.restapi.config.AdminServiceProperties;
import org.niis.xroad.securityserver.restapi.scheduling.DataspaceParticipantProvisioningTrigger;
import org.niis.xroad.securityserver.restapi.service.IdentityHubHostResolver;
import org.niis.xroad.securityserver.restapi.util.MailNotificationHelper;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static java.util.Objects.requireNonNullElse;

/**
 * The Security Server's own {@link ConnectorTlsAcmeHostContext}: the public hostname comes from the
 * {@link IdentityHubHostResolver} (the configured DataSpace IdentityHub URL, else the registered address), the
 * ACME account/EAB alias is the fixed {@value #DS_TLS_ACME_ALIAS}, and outcomes are reported via email through
 * {@link MailNotificationHelper}. Whether the renewal scheduler runs at all is a separate, bean-wiring-time
 * decision made by {@link ConnectorTlsAcmeCertificateRenewalSchedulingConfig}, not this class.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class SecurityServerConnectorTlsAcmeHostContext implements ConnectorTlsAcmeHostContext {

    static final String DS_TLS_ACME_ALIAS = "dataspace-tls";

    private static final List<String> NO_CONTACTS = List.of();

    private final AdminServiceProperties adminServiceProperties;
    private final MailNotificationHelper mailNotificationHelper;
    private final GlobalConfProvider globalConfProvider;
    private final DsTlsCertificateService connectorTlsCertificateService;
    private final IdentityHubHostResolver identityHubHostResolver;
    private final DataspaceParticipantProvisioningTrigger provisioningTrigger;

    /**
     * @return the host of the configured DataSpace IdentityHub URL, else the address this Security Server is
     *     registered with in global configuration, or {@code null} when neither is known — the same value
     *     {@code DataspaceProvisioningService} uses for the identity hub host.
     * @throws IllegalArgumentException if the configured IdentityHub URL has no host or, with the URL unset, the
     *     registered address is not ASCII
     */
    @Override
    public String getPublicHostname() {
        try {
            var host = identityHubHostResolver.resolve();
            if (host.isEmpty()) {
                log.debug("DS TLS ACME unavailable: {}", IdentityHubHostResolver.UNRESOLVED_REASON);
            }
            return host.orElse(null);
        } catch (XrdRuntimeException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    /**
     * @return the address this Security Server is registered with in global configuration, followed by the host
     *     of the configured identity hub URL when that differs, both lower case without a trailing dot; an empty
     *     set while it has no registered address. The iteration order is stable: the registered address is always
     *     first.
     * @throws XrdRuntimeException if the registered address or the configured identity hub URL is not valid as a
     *     host
     */
    @Override
    public Set<String> getRequiredHostnames() {
        var registered = identityHubHostResolver.resolveRegisteredHost();
        if (registered.isEmpty()) {
            return Set.of();
        }
        Set<String> names = new LinkedHashSet<>();
        names.add(CertUtils.canonicalHostName(registered.get()));
        identityHubHostResolver.resolveOverrideHost().map(CertUtils::canonicalHostName).ifPresent(names::add);
        return Collections.unmodifiableSet(names);
    }

    /**
     * Retries the publication at once when the stored certificate covers every required name. A certificate that
     * leaves a name uncovered changes nothing, since the Central Server still cannot resolve the DID. Never
     * throws: the certificate is already stored.
     */
    @EventListener
    public void onCertificateStored(DsTlsCertificateStoredEvent event) {
        try {
            var required = getRequiredHostnames();
            if (!required.isEmpty() && connectorTlsCertificateService.getUncoveredHostnames(required).isEmpty()) {
                log.info("The stored DS TLS certificate covers {}, retrying the dataspace publication", required);
                provisioningTrigger.retryPublicationAsync();
            }
        } catch (RuntimeException e) {
            log.warn("Could not check whether the stored DS TLS certificate covers the required names, "
                    + "the publication retries on its own schedule", e);
        }
    }

    @Override
    public boolean isCoverageReissueEnabled() {
        return true;
    }

    @Override
    public String getConfiguredHostnameSource() {
        return adminServiceProperties.getDataspace().getIdentityHubUrl();
    }

    /**
     * @return every DS TLS certification authority approved in globalconf — the same source
     *     {@code CertificateAuthorityService} and the DS TLS trust manager already read.
     */
    @Override
    public List<ApprovedConnectorTlsCAInfo> getConnectorTlsCertificationAuthorities() {
        return List.copyOf(globalConfProvider.getApprovedConnectorTlsCAs(globalConfProvider.getInstanceIdentifier()));
    }

    @Override
    public String getEabAlias() {
        return DS_TLS_ACME_ALIAS;
    }

    @Override
    public List<String> getAccountContacts() {
        return requireNonNullElse(adminServiceProperties.getDataspace().getTlsCertificateContacts(), NO_CONTACTS);
    }

    @Override
    public void notifyEnrollmentSuccess(String hostname, boolean isRenewal) {
        mailNotificationHelper.sendDsTlsAcmeSuccessNotification(hostname, isRenewal);
    }

    @Override
    public void notifyManualCertificateNotCovering(Set<String> missingNames) {
        mailNotificationHelper.sendDsTlsManualCertificateNotCoveringNotification(missingNames);
    }

    @Override
    public void notifyEnrollmentFailure(String hostname, String errorDescription) {
        boolean isRenewal = connectorTlsCertificateService.getEnrollmentStatus().method() != null;
        mailNotificationHelper.sendDsTlsAcmeFailureNotification(hostname, isRenewal, errorDescription);
    }
}
