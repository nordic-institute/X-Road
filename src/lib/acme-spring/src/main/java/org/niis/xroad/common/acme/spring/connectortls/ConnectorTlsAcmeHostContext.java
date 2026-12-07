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
package org.niis.xroad.common.acme.spring.connectortls;

import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;

import java.util.List;
import java.util.Set;

/**
 * Every product-specific concern the shared DS TLS ACME enrollment/renewal worker depends on, so that the
 * worker and its supporting classes stay free of any Security-Server- or Central-Server-specific config,
 * hostname source, or notification mechanism. Each product supplies its own implementation.
 */
public interface ConnectorTlsAcmeHostContext {

    /**
     * @return this server's public DataSpace-facing hostname. It is the name an order falls back to when no
     *     required host name is listed (and, in the worker, when a certificate carries no DNS name). It is
     *     {@code null} when DS TLS ACME enrollment is not currently enabled for this product: not a
     *     failure, the caller should skip this cycle. May throw {@link IllegalArgumentException} if the
     *     underlying configuration is present but malformed.
     */
    String getPublicHostname();

    /**
     * @return whether the shared worker must pause its renewal cycle while {@code GlobalConfProvider.isValid()}
     *     is {@code false}. Defaults to {@code true}, preserving the Security Server's genuine dependency on
     *     globalconf distribution to find its designated DS TLS CA. A product that determines its CA from its
     *     own data source, independent of globalconf, overrides this to {@code false}.
     */
    default boolean requiresValidGlobalConf() {
        return true;
    }

    /**
     * @return every DS TLS certification authority this product currently has approved/designated. The shared
     *     worker filters this list down to the ACME-capable entries (those with a non-blank ACME directory
     *     URL) and applies the zero/one/many designation rules itself — this method only supplies the raw,
     *     product-specific data source (globalconf distribution for the Security Server, a directly-read
     *     database table for the Central Server).
     */
    List<ApprovedConnectorTlsCAInfo> getConnectorTlsCertificationAuthorities();

    /**
     * @return the canonical host names the DS TLS certificate must cover; empty when the product does not
     *     define any. May throw if the underlying configuration is present but malformed.
     */
    default Set<String> getRequiredHostnames() {
        return Set.of();
    }

    /**
     * @return whether the shared worker reissues an ACME-issued certificate at once when it does not cover
     *     {@link #getRequiredHostnames()}, even when renewal is not due, and reports a manually uploaded
     *     certificate that does not cover them. Defaults to {@code false}.
     */
    default boolean isCoverageReissueEnabled() {
        return false;
    }

    /**
     * @return the raw, possibly-unparseable configuration value {@link #getPublicHostname()} resolves from,
     *     used to identify the affected host in a failure notification when hostname resolution itself throws.
     *     Defaults to {@code null} (no better value available).
     */
    default String getConfiguredHostnameSource() {
        return null;
    }

    /**
     * @return the fixed, non-member ACME account/EAB alias this product's DS TLS certificate enrolls/renews
     *     under
     */
    String getEabAlias();

    /**
     * @return the ACME account contact addresses (e.g. {@code mailto:...}) to register with the CA, or an
     *     empty list if none are configured
     */
    default List<String> getAccountContacts() {
        return List.of();
    }

    /**
     * Called after a cycle successfully enrolls or renews the DS TLS certificate.
     */
    void notifyEnrollmentSuccess(String hostname, boolean isRenewal);

    /**
     * Called once for each new set of required names that a manually uploaded certificate does not cover. The
     * certificate is never replaced automatically. Defaults to doing nothing.
     *
     * @param missingNames the supported required names the certificate does not cover
     */
    default void notifyManualCertificateNotCovering(Set<String> missingNames) {
    }

    /**
     * Called after a cycle's enrollment/renewal outcome changes to a failure.
     */
    void notifyEnrollmentFailure(String hostname, String errorDescription);
}
