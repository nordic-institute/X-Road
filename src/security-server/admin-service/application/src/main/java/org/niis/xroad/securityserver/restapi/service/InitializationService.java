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
import ee.ria.xroad.common.util.PasswordPolicy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.niis.xroad.common.core.exception.WarningDeviation;
import org.niis.xroad.common.exception.BadRequestException;
import org.niis.xroad.common.exception.ConflictException;
import org.niis.xroad.common.exception.InternalServerErrorException;
import org.niis.xroad.common.identifiers.jpa.entity.ClientIdEntity;
import org.niis.xroad.common.identifiers.jpa.entity.MemberIdEntity;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.restapi.config.audit.AuditDataHelper;
import org.niis.xroad.restapi.service.ConfigurablePropertiesService;
import org.niis.xroad.restapi.service.UnhandledWarningsException;
import org.niis.xroad.securityserver.restapi.dto.InitializationStatus;
import org.niis.xroad.securityserver.restapi.dto.TokenInitStatusInfo;
import org.niis.xroad.serverconf.IsAuthentication;
import org.niis.xroad.serverconf.impl.entity.ClientEntity;
import org.niis.xroad.serverconf.impl.entity.ServerConfEntity;
import org.niis.xroad.serverconf.model.Client;
import org.niis.xroad.signer.client.SignerRpcClient;
import org.niis.xroad.signer.common.config.SignerConfigKeys;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import java.util.ArrayList;
import java.util.List;

import static org.niis.xroad.restapi.config.audit.RestApiAuditProperty.OWNER_IDENTIFIER;
import static org.niis.xroad.restapi.config.audit.RestApiAuditProperty.SERVER_CODE;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_MEMBER_CLASS_EXISTS;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_MEMBER_CLASS_NOT_PROVIDED;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_MEMBER_CODE_EXISTS;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_MEMBER_CODE_NOT_PROVIDED;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_PIN_EXISTS;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_PIN_NOT_PROVIDED;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_SERVERCODE_EXISTS;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.ERROR_METADATA_SERVERCODE_NOT_PROVIDED;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.WARNING_INIT_SERVER_ID_EXISTS;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.WARNING_SERVERCODE_EXISTS;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.WARNING_SERVER_OWNER_EXISTS;
import static org.niis.xroad.restapi.exceptions.DeviationCodes.WARNING_SOFTWARE_TOKEN_INITIALIZED;
import static org.niis.xroad.securityserver.restapi.exceptions.ErrorMessage.ANCHOR_NOT_FOUND;
import static org.niis.xroad.securityserver.restapi.exceptions.ErrorMessage.INIT_UNREGISTERED_OWNER;
import static org.niis.xroad.securityserver.restapi.exceptions.ErrorMessage.INVALID_INIT_PARAMS;
import static org.niis.xroad.securityserver.restapi.exceptions.ErrorMessage.SERVER_ALREADY_FULLY_INITIALIZED;
import static org.niis.xroad.securityserver.restapi.exceptions.ErrorMessage.SOFTWARE_TOKEN_INIT_FAILED;

/**
 * service for initializing the security server
 */
@Slf4j
@Service
@Transactional
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class InitializationService {
    private final SystemService systemService;
    private final ServerConfService serverConfService;
    private final TokenService tokenService;
    private final GlobalConfProvider globalConfProvider;
    private final ClientService clientService;
    private final SignerRpcClient signerRpcClient;
    private final AuditDataHelper auditDataHelper;
    private final TokenPinValidator tokenPinValidator;
    private final SecurityServerBackupService securityServerBackupService;
    private final EncryptionInitializationService encryptionInitializationService;
    private final ConfigurablePropertiesService configurablePropertiesService;

    /**
     * Check the whole init status of the Security Server. The init status consists of the following:
     * 1. is anchor imported - whether or not a configuration anchor has been imported
     * 2. is server code initialized - whether or not a server code has been initialized
     * 3. is server owner initialized - whether or not a server owner has been initialized
     * 4. software token initialization status - whether or not a software token exists AND
     * it's status != TokenStatusInfo.NOT_INITIALIZED. If an exception is thrown when querying signer, software token
     * init status will be UNKNOWN
     *
     * @return
     */
    public InitializationStatus getSecurityServerInitializationStatus() {
        boolean isAnchorImported = systemService.isAnchorImported();
        boolean isServerCodeInitialized = serverConfService.isServerCodeInitialized();
        boolean isServerOwnerInitialized = serverConfService.isServerOwnerInitialized();
        TokenInitStatusInfo tokenInitStatus = tokenService.getSoftwareTokenInitStatus();
        InitializationStatus initializationStatus = new InitializationStatus();
        initializationStatus.setAnchorImported(isAnchorImported);
        initializationStatus.setServerCodeInitialized(isServerCodeInitialized);
        initializationStatus.setServerOwnerInitialized(isServerOwnerInitialized);
        initializationStatus.setSoftwareTokenInitStatusInfo(tokenInitStatus);
        initializationStatus.setTokenPinPolicyEnforced(isTokenPinPolicyEnforced());
        initializationStatus.setSoftwareTokenAutologinEnabled(isSoftwareTokenAutologinEnabled());
        return initializationStatus;
    }

    private Boolean isTokenPinPolicyEnforced() {
        try {
            return signerRpcClient.isEnforcedTokenPinPolicy();
        } catch (Exception e) {
            log.warn("Could not determine whether token pin policy is enforced", e);
        }
        return null;
    }

    private Boolean isSoftwareTokenAutologinEnabled() {
        return configurablePropertiesService.getEffectiveValue(SignerConfigKeys.AUTOLOGIN_ENABLED.key())
                .map(Boolean::parseBoolean)
                .orElse(null);
    }

    /**
     * Initialize a new Security Server with the provided parameters. Supports partial initialization which means
     * that if e.g. software token has already been initialized, it will not get initialized again, therefore the
     * parameter <code>String softwareTokenPin</code> can be <code>null</code>.
     *
     * @param securityServerCode server code for the new Security Server
     * @param ownerMemberClass   member class of the new owner member
     * @param ownerMemberCode    member code of the new owner member
     * @param softwareTokenPin   pin code for the initial software token (softToken-0)
     * @param ignoreWarnings     whether to skip initialization warnings all in all
     * @param enableSoftwareTokenAutologin whether to enable software token autologin. {@code null} leaves the
     *                           current autologin setting unchanged (skip). {@code true} also logs in to a
     *                           software token that was initialized in the same call
     * @throws AnchorFileNotFoundException            if an anchor has not been imported
     * @throws UnhandledWarningsException             if a server code already initialized
     *                                                OR server owner already initialized
     *                                                OR if a software token has already been initialized
     *                                                OR provided server code already in use
     * @throws WeakPinException                       if the pin does not meet the length and complexity requirements
     *                                                (if token pin policy is enforced by properties)
     * @throws InvalidCharactersException             if the provided pin code does not follow the TokenPinPolicy
     *                                                (if token pin policy is enforced by properties).
     *                                                In other words pin code contains invalid characters (not ascii)
     * @throws SoftwareTokenInitException             if something goes wrong with the token init
     * @throws InvalidInitParamsException             if empty or missing or redundant parameters are provided
     * @throws UnregisteredOwnerException             if the owner member is not registered in global configuration.
     *                                                This is an error, not a warning, and cannot be ignored
     * @throws ServerAlreadyFullyInitializedException if the server has already been fully initialized
     */
    public void initialize(String securityServerCode, String ownerMemberClass, String ownerMemberCode,
                           String softwareTokenPin, boolean ignoreWarnings,
                           Boolean enableSoftwareTokenAutologin) throws UnhandledWarningsException {
        if (!systemService.isAnchorImported()) {
            throw new AnchorNotFoundException("Configuration anchor was not found.");
        }
        boolean isServerCodeInitialized = serverConfService.isServerCodeInitialized();
        boolean isServerOwnerInitialized = serverConfService.isServerOwnerInitialized();
        boolean isSoftwareTokenInitialized = tokenService.isSoftwareTokenInitialized();
        if (isServerCodeInitialized && isServerOwnerInitialized && isSoftwareTokenInitialized) {
            throw new ServerAlreadyFullyInitializedException("Security server has already been fully initialized");
        }
        verifyInitializationPrerequisites(securityServerCode, ownerMemberClass, ownerMemberCode, softwareTokenPin,
                isServerCodeInitialized, isServerOwnerInitialized, isSoftwareTokenInitialized);
        String instanceIdentifier = globalConfProvider.getInstanceIdentifier();
        ClientIdEntity ownerClientId = null;
        if (isServerOwnerInitialized) {
            ownerClientId = serverConfService.getSecurityServerOwnerIdEntity();
        } else {
            ownerClientId = MemberIdEntity.create(instanceIdentifier, ownerMemberClass, ownerMemberCode);
        }
        auditDataHelper.put(OWNER_IDENTIFIER, ownerClientId);
        auditDataHelper.put(SERVER_CODE, securityServerCode);
        if (!isServerOwnerInitialized) {
            // Must run before any state is persisted and regardless of ignoreWarnings: an owner that is not
            // registered in the Central Server can never register the Security Server's auth certificate, and the
            // owner cannot be changed or deleted afterwards, which leaves the server unrecoverable (#3892).
            verifyOwnerIsRegistered(ownerClientId);
        }
        if (!ignoreWarnings) {
            checkForWarnings(ownerClientId, securityServerCode);
        }

        // Both software token initialisation and GPG key generation are non transactional
        // when second one fails server server moves to unusable state

        // --- Start the init ---
        ServerConfEntity serverConf = createInitialServerConf(ownerClientId, securityServerCode);
        if (!isSoftwareTokenInitialized) {
            initializeSoftwareToken(softwareTokenPin);
        }
        if (enableSoftwareTokenAutologin != null) {
            updateSoftwareTokenAutologin(enableSoftwareTokenAutologin);
            if (enableSoftwareTokenAutologin && !isSoftwareTokenInitialized) {
                loginToSoftwareToken(softwareTokenPin);
            }
        }

        // the same algorithm is used in get_security_server_id.sh script
        String keyRealName = ownerClientId.getXRoadInstance() + "/" + ownerClientId.getMemberClass() + "/"
                + ownerClientId.getMemberCode() + "/" + serverConf.getServerCode();
        prepareEncryption(keyRealName);
    }

    /**
     * Verify that when initializing a new security server, all required parameters are provided.
     * If old values DO NOT exist -> new values must be provided.
     * If old values DO exists -> new values are not allowed
     *
     * @param securityServerCode
     * @param ownerMemberClass
     * @param ownerMemberCode
     * @param softwareTokenPin
     * @param isServerCodeInitialized
     * @param isServerOwnerInitialized
     * @param isSoftwareTokenInitialized
     * @throws InvalidInitParamsException if null, empty or redundant init parameters provided
     */
    @SuppressWarnings("squid:S3776") // cognitive complexity 17/15 (because of IF's and logical AND's)
    private void verifyInitializationPrerequisites(String securityServerCode, String ownerMemberClass,
                                                   String ownerMemberCode, String softwareTokenPin,
                                                   boolean isServerCodeInitialized,
                                                   boolean isServerOwnerInitialized,
                                                   boolean isSoftwareTokenInitialized) throws InvalidInitParamsException {
        List<String> errorMetadata = new ArrayList<>();
        /*
         * Example case:
         * If server code does not exist -> securityServerCode param is required in the request.
         * If server code already exists -> securityServerCode param is not allowed in the request.
         */

        boolean isEmptySecurityServerCode = StringUtils.isEmpty(securityServerCode);
        boolean isEmptyOwnerMemberClass = StringUtils.isEmpty(ownerMemberClass);
        boolean isEmptyOwnerMemberCode = StringUtils.isEmpty(ownerMemberCode);
        boolean isEmptySoftwareTokenPin = StringUtils.isEmpty(softwareTokenPin);

        boolean shouldProvideServerCode = isEmptySecurityServerCode && !isServerCodeInitialized;
        if (shouldProvideServerCode) {
            errorMetadata.add(ERROR_METADATA_SERVERCODE_NOT_PROVIDED);
        }

        boolean shouldNotProvideServerCode = !isEmptySecurityServerCode && isServerCodeInitialized;
        if (shouldNotProvideServerCode) {
            errorMetadata.add(ERROR_METADATA_SERVERCODE_EXISTS);
        }

        boolean shouldProvideOwnerMemberClass = isEmptyOwnerMemberClass && !isServerOwnerInitialized;
        if (shouldProvideOwnerMemberClass) {
            errorMetadata.add(ERROR_METADATA_MEMBER_CLASS_NOT_PROVIDED);
        }

        boolean shouldNotProvideOwnerMemberClass = !isEmptyOwnerMemberClass && isServerOwnerInitialized;
        if (shouldNotProvideOwnerMemberClass) {
            errorMetadata.add(ERROR_METADATA_MEMBER_CLASS_EXISTS);
        }

        boolean shouldProvideOwnerMemberCode = isEmptyOwnerMemberCode && !isServerOwnerInitialized;
        if (shouldProvideOwnerMemberCode) {
            errorMetadata.add(ERROR_METADATA_MEMBER_CODE_NOT_PROVIDED);
        }

        boolean shouldNotProvideOwnerMemberCode = !isEmptyOwnerMemberCode && isServerOwnerInitialized;
        if (shouldNotProvideOwnerMemberCode) {
            errorMetadata.add(ERROR_METADATA_MEMBER_CODE_EXISTS);
        }

        boolean shouldProvideSoftwareTokenPin = isEmptySoftwareTokenPin && !isSoftwareTokenInitialized;
        if (shouldProvideSoftwareTokenPin) {
            errorMetadata.add(ERROR_METADATA_PIN_NOT_PROVIDED);
        }

        boolean shouldNotProvideSoftwareTokenPin = !isEmptySoftwareTokenPin && isSoftwareTokenInitialized;
        if (shouldNotProvideSoftwareTokenPin) {
            errorMetadata.add(ERROR_METADATA_PIN_EXISTS);
        }

        if (!errorMetadata.isEmpty()) {
            throw new InvalidInitParamsException("Empty, missing or redundant parameters provided for initialization",
                    errorMetadata);
        }
    }

    /**
     * Helper to create a software token
     *
     * @param softwareTokenPin the pin of the token
     * @throws InvalidCharactersException if the pin includes characters outside of ascii (range 32 - 126)
     * @throws WeakPinException           if the pin does not meet the requirements set in {@link PasswordPolicy}
     * @throws SoftwareTokenInitException if token init fails
     */
    private void initializeSoftwareToken(String softwareTokenPin) throws InvalidCharactersException, WeakPinException,
                                                                         SoftwareTokenInitException {
        char[] pin = softwareTokenPin.toCharArray();
        tokenPinValidator.validateSoftwareTokenPin(pin);
        try {
            signerRpcClient.initSoftwareToken(pin);
        } catch (Exception e) {
            // not good
            throw new SoftwareTokenInitException("Error initializing software token", e);
        }
    }

    /**
     * Helper to enable or disable software token autologin via the same configurable-properties mechanism
     * used by Settings -&gt; System Parameters. Takes effect once the signer service is next restarted.
     *
     * @param enableSoftwareTokenAutologin whether autologin should be enabled
     */
    private void updateSoftwareTokenAutologin(boolean enableSoftwareTokenAutologin) {
        String autologinKey = SignerConfigKeys.AUTOLOGIN_ENABLED.key();
        configurablePropertiesService.updateConfigurableProperty(
                autologinKey, String.valueOf(enableSoftwareTokenAutologin));
    }

    /**
     * Logs in to the software token so that the signer stores the pin for autologin. A failure is logged and does
     * not fail the initialization. The token can be logged in manually.
     */
    private void loginToSoftwareToken(String softwareTokenPin) {
        char[] pin = softwareTokenPin.toCharArray();
        try {
            signerRpcClient.activateToken(PossibleActionsRuleEngine.SOFTWARE_TOKEN_ID, pin);
        } catch (Exception e) {
            log.warn("Software token autologin was enabled, but logging in to the token failed", e);
        }
    }

    /**
     * Helper to create the initial server conf with a new server code and owner. If an existing server conf is found
     * and it already has a server code or an owner -> the existing values will not be overridden
     *
     * @param ownerClientId      ownerClientId
     * @param securityServerCode securityServerCode
     * @return ServerConfEntity
     */
    ServerConfEntity createInitialServerConf(ClientIdEntity ownerClientId, String securityServerCode) {
        ServerConfEntity serverConfEntity = serverConfService.getOrCreateServerConfEntity();

        if (ObjectUtils.isEmpty(serverConfEntity.getServerCode())) {
            serverConfEntity.setServerCode(securityServerCode);
        }

        if (serverConfEntity.getOwner() == null) {
            ClientEntity ownerClient = getInitialClient(ownerClientId, serverConfEntity);
            serverConfEntity.setOwner(ownerClient);
        }
        return serverConfEntity;
    }

    /**
     * Verify that the new owner member is registered in the global configuration
     *
     * @param ownerClientId owner member id
     * @throws UnregisteredOwnerException if the owner member is not found in the global configuration
     */
    private void verifyOwnerIsRegistered(ClientId ownerClientId) {
        if (StringUtils.isEmpty(globalConfProvider.getMemberName(ownerClientId))) {
            throw new UnregisteredOwnerException(ownerClientId.toShortString());
        }
    }

    /**
     * Check for warnings. Warnings include:
     * - if server code has already been initialized
     * - if server owner has already been initialized
     * - if software token has already been initialized
     * - if the provided server id already exists in global conf
     *
     * @param ownerClientId
     * @param securityServerCode
     * @throws UnhandledWarningsException
     */
    private void checkForWarnings(ClientId ownerClientId, String securityServerCode)
            throws UnhandledWarningsException {
        boolean isServerCodeInitialized = serverConfService.isServerCodeInitialized();
        boolean isServerOwnerInitialized = serverConfService.isServerOwnerInitialized();
        boolean isSoftwareTokenInitialized = tokenService.isSoftwareTokenInitialized();
        List<WarningDeviation> warnings = new ArrayList<>();
        if (isServerCodeInitialized) {
            warnings.add(new WarningDeviation(WARNING_SERVERCODE_EXISTS));
        }
        if (isServerOwnerInitialized) {
            warnings.add(new WarningDeviation(WARNING_SERVER_OWNER_EXISTS));
        }
        if (isSoftwareTokenInitialized) {
            warnings.add(new WarningDeviation(WARNING_SOFTWARE_TOKEN_INITIALIZED));
        }
        if (!isServerCodeInitialized) {
            SecurityServerId.Conf serverId = SecurityServerId.Conf.create(ownerClientId, securityServerCode);
            if (globalConfProvider.existsSecurityServer(serverId)) {
                WarningDeviation memberWarning = new WarningDeviation(WARNING_INIT_SERVER_ID_EXISTS,
                        serverId.toShortString());
                warnings.add(memberWarning);
            }
        }
        if (!warnings.isEmpty()) {
            throw new UnhandledWarningsException(warnings);
        }
    }

    /**
     * Helper to create an initial client
     *
     * @param clientId
     * @param serverConf
     * @return
     */
    private ClientEntity getInitialClient(ClientIdEntity clientId, ServerConfEntity serverConf) {
        ClientEntity localClient = clientService.getLocalClientEntity(clientId);
        if (localClient == null) {
            localClient = clientService.addClient(clientId, serverConf, IsAuthentication.SSLAUTH, Client.STATUS_SAVED);
        }
        return localClient;
    }

    private void prepareEncryption(String nameReal) {
        log.info("Generating GPG key pair for {}", nameReal);
        securityServerBackupService.generateGpgKey(nameReal);
        encryptionInitializationService.initializeMessageLogArchivalEncryption(nameReal);
        encryptionInitializationService.initializeMessageLogDatabaseEncryption();
    }

    /**
     * If missing or empty or redundant params are provided for the init
     */
    public static class InvalidInitParamsException extends BadRequestException {
        public InvalidInitParamsException(String msg, List<String> metadata) {
            super(msg, INVALID_INIT_PARAMS.build(metadata));
        }
    }

    /**
     * If the owner member is not registered in the global configuration
     */
    public static class UnregisteredOwnerException extends BadRequestException {
        public UnregisteredOwnerException(String ownerId) {
            super("Cannot initialize Security Server: owner member " + ownerId
                    + " is not registered in the global configuration", INIT_UNREGISTERED_OWNER.build(ownerId));
        }
    }

    /**
     * If the software token init fails
     */
    public static class SoftwareTokenInitException extends InternalServerErrorException {
        public SoftwareTokenInitException(String msg, Throwable t) {
            super(msg, t, SOFTWARE_TOKEN_INIT_FAILED.build());
        }
    }

    /**
     * If the server has already been fully initialized
     */
    public static class ServerAlreadyFullyInitializedException extends ConflictException {
        public ServerAlreadyFullyInitializedException(String msg) {
            super(msg, SERVER_ALREADY_FULLY_INITIALIZED.build());
        }
    }

    public static class AnchorNotFoundException extends ConflictException {

        public AnchorNotFoundException(String msg) {
            super(msg, ANCHOR_NOT_FOUND.build());
        }
    }
}
