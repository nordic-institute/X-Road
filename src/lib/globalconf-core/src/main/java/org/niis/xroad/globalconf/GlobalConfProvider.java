/*
 * The MIT License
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
package org.niis.xroad.globalconf;

import ee.ria.xroad.common.ServicePrioritizationStrategy;
import ee.ria.xroad.common.certificateprofile.AuthCertificateProfileInfo;
import ee.ria.xroad.common.certificateprofile.SignCertificateProfileInfo;
import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.GlobalGroupId;
import ee.ria.xroad.common.identifier.SecurityServerId;

import org.bouncycastle.operator.OperatorCreationException;
import org.niis.xroad.common.CostType;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.globalconf.cert.CertChain;
import org.niis.xroad.globalconf.extension.GlobalConfExtensions;
import org.niis.xroad.globalconf.model.ApprovedCAInfo;
import org.niis.xroad.globalconf.model.ApprovedConnectorTlsCAInfo;
import org.niis.xroad.globalconf.model.GlobalGroupInfo;
import org.niis.xroad.globalconf.model.MemberInfo;
import org.niis.xroad.globalconf.model.ServerSystemValues;
import org.niis.xroad.globalconf.model.SharedParameters;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.security.cert.CertificateEncodingException;
import java.security.cert.CertificateParsingException;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Global configuration provider.
 */
public interface GlobalConfProvider {

    int GLOBAL_CONF_VERSION_WITH_COST_TYPE = 6;

    /**
     * Reloads configuration from disk
     */
    void reload();

    /**
     * Returns true, if the global configuration is valid and can be used
     * for security-critical tasks.
     * Configuration is considered valid if main/home instance parameters are valid
     *
     * @return true if the global configuration is valid
     */
    boolean isValid();

    void verifyValidity();

    /**
     * @return the instance identifier for this configuration source
     */
    String getInstanceIdentifier();

    /**
     * @return the instance identifiers for all configuration sources
     */
    Set<String> getInstanceIdentifiers();

    /**
     * @param instanceIdentifiers the instance identifiers
     * @return members and subsystems of a given instance, or all members and subsystems if
     * no instance identifiers are specified
     */
    List<MemberInfo> getMembers(String... instanceIdentifiers);

    /**
     * @param clientId the client identifier
     * @return member name for the given client identifier
     */
    String getMemberName(ClientId clientId);

    /**
     * @param clientId the client identifier
     * @return subsystem name for the given client identifier
     */
    String getSubsystemName(ClientId clientId);

    /**
     * @param instanceIdentifiers the optional instance identifiers
     * @return global groups of a given instance or all global groups if no
     * instance identifiers are specified
     */
    List<GlobalGroupInfo> getGlobalGroups(String... instanceIdentifiers);

    /**
     * @param globalGroupId the global group identifier
     * @return global group description for the given global group identifier
     */
    String getGlobalGroupDescription(GlobalGroupId globalGroupId);

    /**
     * @param instanceIdentifiers the optional instance identifiers
     * @return member classes for given instance or all member classes if
     * no instance identifiers are specified
     */
    Set<String> getMemberClasses(String... instanceIdentifiers);

    /**
     * Returns address of the given service provider's proxy.
     *
     * @param serviceProvider the service provider identifier
     * @return IP address converted to string, such as "192.168.2.2".
     */
    Collection<String> getProviderAddress(ClientId serviceProvider);

    /**
     * Returns address of the given security server
     *
     * @param serverId the security server identifier
     * @return IP address converted to string, such as "192.168.2.2".
     */
    String getSecurityServerAddress(SecurityServerId serverId);

    /**
     * @param parameters the parameters
     * @param cert       the signing certificate
     * @return subject client identifier
     */
    ClientId.Conf getSubjectName(
            SignCertificateProfileInfo.Parameters parameters,
            X509Certificate cert);

    /**
     * Returns a list of OCSP responder addresses for the given member certificate.
     * Addresses are ordered based on ocsp-prioritization-strategy system property.
     *
     * @param member the member certificate
     * @param prioritizationStrategy the strategy that defines the ordering and filtering of OCSP responders
     * @return list of OCSP responder addresses
     *
     */
    List<String> getOrderedOcspResponderAddresses(X509Certificate member, ServicePrioritizationStrategy prioritizationStrategy)
            throws CertificateEncodingException, IOException;


    /**
     * Returns a list of OCSP responder addresses for the given CA certificate
     *
     * @param caCert the CA certificate
     * @return list of OCSP responder addresses
     *
     */
    List<String> getOcspResponderAddressesForCaCertificate(X509Certificate caCert) throws CertificateEncodingException, IOException;

    Map<String, CostType> getOcspResponderAddressesAndCostTypes(String instanceIdentifier, X509Certificate caCert);

    CostType getOcspResponderCostType(String instanceIdentifier, String ocspUrl);

    /**
     * @return a list of known OCSP responder certificates
     */
    List<X509Certificate> getOcspResponderCertificates();

    /**
     * @param instanceIdentifier the instance identifier
     * @param memberCert         the member certificate
     * @return the issuer certificate for the member certificate
     * @throws XrdRuntimeException if certificate encoding error or I/O error occurs
     */
    default X509Certificate getCaCertOrThrow(String instanceIdentifier, X509Certificate memberCert) {
        try {
            return getCaCert(instanceIdentifier, memberCert);
        } catch (CertificateEncodingException | IOException e) {
            throw XrdRuntimeException.systemException(e);
        }
    }

    /**
     * @param instanceIdentifier the instance identifier
     * @param memberCert         the member certificate
     * @return the issuer certificate for the member certificate
     *
     */
    X509Certificate getCaCert(String instanceIdentifier, X509Certificate memberCert) throws CertificateEncodingException, IOException;

    /**
     * @return all CA certificates.
     */
    List<X509Certificate> getAllCaCerts();

    /**
     * @return all CA certificates for a given instance
     */
    List<X509Certificate> getAllCaCerts(String instanceIdentifier);

    /**
     * @param instanceIdentifier the instance identifier
     * @param subject            the subject certificate
     * @return the top CA and any intermediate CA certificates for a
     * given end entity
     *
     */
    CertChain getCertChain(String instanceIdentifier, X509Certificate subject) throws CertificateEncodingException, IOException;

    /**
     * @param ca       the CA certificate
     * @param ocspCert the OCSP certificate
     * @return true, if the CA has the specified OCSP responder certificate,
     * false otherwise
     */
    boolean isOcspResponderCert(X509Certificate ca, X509Certificate ocspCert);

    /**
     * @return all the trusted and intermediate certificates that can be used
     * to verify the other party in establishing SSL connection.
     */
    X509Certificate[] getAuthTrustChain();

    /**
     * @param cert the authentication certificate
     * @return the security server id for the given authentication certificate
     * of null of the authentication certificate does not map to any security
     * server.
     * @throws XrdRuntimeException if certificate encoding error, I/O error or operation creation error occurs
     */
    default SecurityServerId.Conf getServerIdOrThrow(X509Certificate cert) {
        try {
            return getServerId(cert);
        } catch (CertificateEncodingException | IOException | OperatorCreationException e) {
            throw XrdRuntimeException.systemException(e);
        }
    }

    /**
     * @param cert the authentication certificate
     * @return the security server id for the given authentication certificate
     * of null of the authentication certificate does not map to any security
     * server.
     *
     */
    SecurityServerId.Conf getServerId(X509Certificate cert) throws CertificateEncodingException, IOException, OperatorCreationException;

    /**
     * @param serverId the security server id
     * @return the client id that owns the security server with the specified id
     * or null if the given id does not match an existing server
     */
    ClientId getServerOwner(SecurityServerId serverId);

    /**
     * @param cert     the certificate
     * @param memberId the member identifier
     * @return true, if cert can be used to authenticate as
     * member member
     *
     */
    boolean authCertMatchesMember(X509Certificate cert, ClientId memberId)
            throws CertificateEncodingException, IOException, OperatorCreationException;

    /**
     * @param instanceIdentifier the instance identifier
     * @return all known approved CAs
     */
    default Collection<ApprovedCAInfo> getApprovedCAs(
            String instanceIdentifier) {
        return Collections.emptyList();
    }

    /**
     * @param instanceIdentifier the instance identifier
     * @return all known approved connector TLS CAs. Separate from {@link #getApprovedCAs}: this list is never
     * consulted for member-certificate validation.
     */
    default Collection<ApprovedConnectorTlsCAInfo> getApprovedConnectorTlsCAs(
            String instanceIdentifier) {
        return Collections.emptyList();
    }

    /**
     * @param instanceIdentifier the instance identifier
     * @return the distributed credential issuer trust anchor: one DID for each credential issuer of the Central
     * Server that has not been removed. Empty when no credential issuer is trusted.
     */
    default Collection<String> getCredentialIssuerDids(
            String instanceIdentifier) {
        return Collections.emptyList();
    }

    /**
     * The dataspace readiness rule: the own instance lists at least one credential issuer in its global
     * configuration and that global configuration is valid now. Components that gate dataspace behaviour use it.
     * Read on every call so the answer follows globalconf additions and removals.
     *
     * @return true when ready. False when not ready or when any globalconf read fails (no anchor yet, no shared
     * parameters yet).
     */
    default boolean isDataspaceReady() {
        try {
            return !getCredentialIssuerDids(getInstanceIdentifier()).isEmpty() && isValid();
        } catch (RuntimeException e) {
            LoggerFactory.getLogger(GlobalConfProvider.class).debug(
                    "Data space: readiness check failed, treating the instance as not ready: {}", e.getMessage());
            return false;
        }
    }

    /**
     * @param instanceIdentifier the instance identifier
     * @return how many seconds, after a download, the last good Issuer Service data stays usable beyond its cache
     * time. 0 when the instance does not publish the setting or publishes a negative value.
     */
    default int getIssuerDataFreshnessSeconds(String instanceIdentifier) {
        return 0;
    }

    /**
     * @param instanceIdentifier the instance identifier
     * @return true when the instance refuses legacy calls. False when the instance does not publish the setting, is
     * unknown or its global configuration cannot be read.
     */
    default boolean isLegacyProtocolDisabled(String instanceIdentifier) {
        return false;
    }

    /**
     * @param serverId the Security Server identifier
     * @return the SYSTEM DID and DSP base URL published for the server, or empty when the server is unknown or has
     * no published values
     */
    default Optional<ServerSystemValues> getServerSystemValues(SecurityServerId serverId) {
        return Optional.empty();
    }

    /**
     * @param memberId a member or subsystem identifier; a subsystem is resolved to its member
     * @param serverId the Security Server identifier
     * @return the DID published for the member on the server, or empty when the server is unknown or the member has
     * no published DID on it
     */
    default Optional<String> getMemberDid(ClientId memberId, SecurityServerId serverId) {
        return Optional.empty();
    }

    /**
     * @param parameters the authentication certificate profile info parameters
     * @param cert       the certificate
     * @return auth certificate profile info for this certificate
     *
     */
    AuthCertificateProfileInfo getAuthCertificateProfileInfo(
            AuthCertificateProfileInfo.Parameters parameters,
            X509Certificate cert) throws CertificateEncodingException, IOException, CertificateParsingException;

    /**
     * @param parameters the signing certificate profile info parameters
     * @param cert       the certificate
     * @return signing certificate profile info for this certificate
     *
     */
    SignCertificateProfileInfo getSignCertificateProfileInfo(
            SignCertificateProfileInfo.Parameters parameters,
            X509Certificate cert) throws CertificateEncodingException, IOException;

    /**
     * @param instanceIdentifier the instance identifier
     * @return all approved TSPs for the given instance identifier
     */
    List<String> getApprovedTspUrls(String instanceIdentifier);

    /**
     * @param instanceIdentifier the instance identifier
     * @return all approved TSP types for the given instance identifier
     */
    List<SharedParameters.ApprovedTSA> getApprovedTsps(String instanceIdentifier);

    /**
     * @param instanceIdentifier the instance identifier
     * @param approvedTspUrl     the TSP url
     * @return approved TSP name for the given instance identifier and TSP
     * url
     */
    String getApprovedTspName(String instanceIdentifier, String approvedTspUrl);

    /**
     * @return the list of TSP certificates
     */
    List<X509Certificate> getTspCertificates();

    /**
     * @return all addresses of all members
     */
    Set<String> getKnownAddresses();

    /**
     * @param subject the client identifier
     * @param group   the global group
     * @return true, if given subject belongs to given global group
     */
    boolean isSubjectInGlobalGroup(ClientId subject, GlobalGroupId group);

    /**
     * The member-level counterpart of {@link #isSubjectInGlobalGroup}, for callers that know only the member of a
     * client, such as the DSP catalog.
     *
     * @param member the member identifier, its subsystem part (if any) ignored
     * @param group  the global group
     * @return true, if the member itself or any of its subsystems belongs to the given global group
     */
    boolean isMemberInGlobalGroup(ClientId member, GlobalGroupId group);

    /**
     * @param client         the client identifier
     * @param securityServer the security server identifier
     * @return true, if client belongs to the security server
     */
    boolean isSecurityServerClient(ClientId client,
                                   SecurityServerId securityServer);

    /**
     * @param securityServerId the security server id
     * @return true, if the given security server id exists
     */
    boolean existsSecurityServer(SecurityServerId securityServerId);

    /**
     * @return all CA certificates that are suitable for verification, that is
     * pki elements that are not marked authenticationOnly
     */
    List<X509Certificate> getVerificationCaCerts();

    /**
     * @return the address of the management request service
     */
    String getManagementRequestServiceAddress();

    /**
     * @return the service id of the management request service
     */
    ClientId getManagementRequestService();

    /**
     * @return SSL certificates of central servers
     *
     */
    X509Certificate getCentralServerSslCertificate();

    /**
     * Returns the set of source addresses for the given instance identifier.
     *
     * @param instanceIdentifier the instance identifier
     * @return the set of source addresses for the given instance
     */
    Set<String> getSourceAddresses(String instanceIdentifier);

    /**
     * Returns the configuration directory path for the given instance identifier.
     *
     * @param instanceIdentifier the instance identifier
     * @return the configuration directory path for the given instance
     */
    String getConfigurationDirectoryPath(String instanceIdentifier);

    /**
     * @return maximum allowed validity time of OCSP responses. If thisUpdate
     * field of an OCSP response is older than ocspFreshnessSeconds seconds,
     * it is no longer valid.
     */
    int getOcspFreshnessSeconds();

    /**
     * @return the timestamping interval in seconds
     */
    int getTimestampingIntervalSeconds();

    /**
     * @param instanceIdentifiers the instance identifiers
     * @return security server identifiers of the specified instance identifiers
     * or all security server identifiers if no instance identifiers are
     * specified
     */
    List<SecurityServerId.Conf> getSecurityServers(String... instanceIdentifiers);

    /**
     * Get ApprovedCAInfo matching given CA certificate
     *
     * @param instanceIdentifier instance id
     * @param cert               intermediate or top CA cert
     * @return ApprovedCAInfo (for the top CA)
     * @throws XrdRuntimeException if something went wrong, for example
     *                        {@code cert} was not an approved CA cert
     */
    ApprovedCAInfo getApprovedCA(String instanceIdentifier, X509Certificate cert);

    /**
     * Returns access to various GlobalConf extensions.
     *
     * @return the global configuration extensions
     */
    GlobalConfExtensions getGlobalConfExtensions();

    /**
     * @return the version of the global configuration
     */
    OptionalInt getVersion();

    /**
     * @return Status of the maintenance mode
     */
    Optional<SharedParameters.MaintenanceMode> getMaintenanceMode(SecurityServerId serverId);

    /**
     * @return Status of the maintenance mode
     */
    Optional<SharedParameters.MaintenanceMode> getMaintenanceMode(String instanceIdentifier, String serverAddress);

    /**
     * Finds all the security servers where client is registered
     *
     * @param clientId client id
     * @return Set of security server identifiers
     */
    Set<SecurityServerId> getClientSecurityServers(ClientId clientId);

}
