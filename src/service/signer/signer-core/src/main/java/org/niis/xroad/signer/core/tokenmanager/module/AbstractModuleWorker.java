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
package org.niis.xroad.signer.core.tokenmanager.module;

import iaik.pkcs.pkcs11.TokenException;
import iaik.pkcs.pkcs11.wrapper.PKCS11Exception;
import jakarta.annotation.Nullable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.properties.NodeProperties;
import org.niis.xroad.signer.api.dto.TokenInfo;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenManager;
import org.niis.xroad.signer.core.tokenmanager.token.AbstractTokenWorker;
import org.niis.xroad.signer.core.tokenmanager.token.TokenDefinition;
import org.niis.xroad.signer.core.tokenmanager.token.WorkerWithLifecycle;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static ee.ria.xroad.common.ErrorCodes.translateException;

/**
 * Module worker base class.
 */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractModuleWorker implements WorkerWithLifecycle {
    @SuppressWarnings("java:S3077")
    private volatile Map<String, AbstractTokenWorker> tokenWorkers = Collections.emptyMap();

    @Getter
    private final ModuleType moduleType;

    protected final TokenManager tokenManager;
    protected final TokenLookup tokenLookup;

    public Optional<AbstractTokenWorker> getTokenById(String tokenId) {
        return Optional.ofNullable(tokenWorkers.get(tokenId));
    }

    @Override
    public void reload() {
        log.warn("Reloading {}.. ", getClass().getSimpleName());
        try {
            loadTokens(true);
        } catch (Exception e) {
            log.error("Error during module {} reload. It will be repeated on next scheduled module refresh..",
                    getClass().getSimpleName(), e);
            throw translateException(e);
        }
    }

    @Override
    public void refresh() {
        try {
            loadTokens(false);
        } catch (PKCS11Exception pkcs11Exception) {
            log.warn("PKCS11Exception was thrown. Reloading underlying module and token workers.", pkcs11Exception);
            reload();
        } catch (Exception e) {
            log.error("Error during update of module {}", getClass().getSimpleName(), e);
            throw translateException(e);
        }
    }

    @Override
    public void destroy() {
        stopLostTokenWorkers(tokenWorkers, List.of());
        tokenWorkers = Collections.emptyMap();
    }

    protected abstract List<TokenDefinition> listTokens() throws TokenException;

    protected abstract AbstractTokenWorker createWorker(TokenInfo tokenInfo, TokenDefinition tokenDefinition);

    private void loadTokens(boolean reload) throws TokenException {
        final Map<String, AbstractTokenWorker> newTokens = new HashMap<>();

        final List<TokenDefinition> tokens = listTokens();
        log.trace("Got {} tokens from module '{}'", tokens.size(), getClass().getSimpleName());

        PKCS11Exception pkcs11Failure = null;
        for (TokenDefinition tokenDefinition : tokens) {
            try {
                loadToken(tokenDefinition, reload, newTokens);
            } catch (PKCS11Exception e) {
                log.error("PKCS11 failure while loading token '{}#{}'", tokenDefinition.moduleType(), tokenDefinition.getId(), e);
                if (pkcs11Failure == null) {
                    pkcs11Failure = e;
                }
            } catch (RuntimeException e) {
                log.error("Failed to load token '{}#{}'", tokenDefinition.moduleType(), tokenDefinition.getId(), e);
            }
        }

        final var oldTokenWorkers = tokenWorkers;
        tokenWorkers = Collections.unmodifiableMap(newTokens);
        stopLostTokenWorkers(oldTokenWorkers, tokens);

        if (pkcs11Failure != null) {
            throw pkcs11Failure;
        }
    }

    private void loadToken(TokenDefinition tokenDefinition, boolean reload, Map<String, AbstractTokenWorker> newTokens)
            throws PKCS11Exception {
        final AbstractTokenWorker knownWorker = tokenWorkers.get(tokenDefinition.getId());
        final Optional<AbstractTokenWorker> worker = Optional.ofNullable(knownWorker)
                .or(() -> startNewWorker(tokenDefinition));
        if (worker.isEmpty()) {
            return;
        }

        newTokens.put(tokenDefinition.getId(), worker.get());
        if (knownWorker != null && reload) {
            knownWorker.reload();
        }
        worker.get().refresh();
    }

    private Optional<AbstractTokenWorker> startNewWorker(TokenDefinition tokenDefinition) {
        final TokenInfo tokenInfo = getTokenInfo(tokenDefinition);
        if (tokenInfo == null) {
            return Optional.empty();
        }
        log.debug("Adding new token '{}#{}'", tokenDefinition.moduleType(), tokenDefinition.getId());
        final AbstractTokenWorker tokenWorker = createWorker(tokenInfo, tokenDefinition);
        tokenWorker.start();
        return Optional.of(tokenWorker);
    }

    private void stopLostTokenWorkers(Map<String, AbstractTokenWorker> oldTokens, List<TokenDefinition> newTokens) {
        final Set<String> moduleTypes = newTokens.stream()
                .map(TokenDefinition::getId)
                .collect(Collectors.toSet());

        for (Map.Entry<String, AbstractTokenWorker> entry : oldTokens.entrySet()) {
            if (!moduleTypes.contains(entry.getKey())) {
                try {
                    log.trace("Stopping token worker for module '{}'", entry.getKey());
                    entry.getValue().destroy();
                } catch (Exception e) {
                    log.error("Failed to deinitialize ");
                }
            }
        }
    }

    @Nullable
    private TokenInfo getTokenInfo(TokenDefinition tokenDefinition) {
        TokenInfo info = tokenLookup.getTokenInfo(tokenDefinition.getId());

        if (info != null) {
            tokenManager.enableToken(tokenDefinition);

            return info;
        } else if (NodeProperties.isSecondaryNode()) {
            log.warn("Skipping createToken for token '{}': secondary node does not write discovered data to the database",
                    tokenDefinition.getId());
            return null;
        } else {
            return tokenManager.createToken(tokenDefinition);
        }
    }
}
