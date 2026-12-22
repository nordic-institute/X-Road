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

package org.niis.xroad.signer.core.tokenmanager.module;

import iaik.pkcs.pkcs11.wrapper.PKCS11Exception;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;
import org.niis.xroad.signer.api.dto.TokenInfo;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenManager;
import org.niis.xroad.signer.core.tokenmanager.token.AbstractTokenWorker;
import org.niis.xroad.signer.core.tokenmanager.token.TokenDefinition;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.niis.xroad.common.properties.NodeProperties.NODE_TYPE_ENV_VARIABLE;

@ExtendWith(SystemStubsExtension.class)
class AbstractModuleWorkerTest {

    private static final String UNSAVED_TOKEN_ID = "unsaved-token";
    private static final String SAVED_TOKEN_ID = "saved-token";

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    private final TokenManager tokenManager = mock(TokenManager.class);
    private final TokenLookup tokenLookup = mock(TokenLookup.class);
    private final ModuleType moduleType = mock(ModuleType.class);

    private final TokenDefinition unsavedDefinition = tokenDefinition(UNSAVED_TOKEN_ID);
    private final TokenDefinition savedDefinition = tokenDefinition(SAVED_TOKEN_ID);
    private final TokenInfo unsavedInfo = mock(TokenInfo.class);
    private final TokenInfo savedInfo = mock(TokenInfo.class);

    private final TestModuleWorker moduleWorker = new TestModuleWorker(moduleType, tokenManager, tokenLookup,
            List.of(unsavedDefinition, savedDefinition));

    @BeforeEach
    void setUp() {
        variables.remove(NODE_TYPE_ENV_VARIABLE);
        when(tokenLookup.getTokenInfo(SAVED_TOKEN_ID)).thenReturn(savedInfo);
        when(tokenManager.createToken(unsavedDefinition)).thenReturn(unsavedInfo);
    }

    @Test
    void secondaryCreatesNoWorkerForTokenWithoutRowAndProcessesOthers() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, "secondary");

        moduleWorker.refresh();

        verify(tokenManager, never()).createToken(unsavedDefinition);
        assertThat(moduleWorker.createdFor).containsExactly(savedInfo);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).isEmpty();
        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).isPresent();
        verify(moduleWorker.workers.getFirst()).start();
        verify(moduleWorker.workers.getFirst()).refresh();
    }

    @Test
    void secondaryCreatesWorkerOnceTokenRowExists() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, "secondary");
        moduleWorker.refresh();

        when(tokenLookup.getTokenInfo(UNSAVED_TOKEN_ID)).thenReturn(unsavedInfo);
        moduleWorker.refresh();

        verify(tokenManager, never()).createToken(unsavedDefinition);
        verify(tokenManager).enableToken(unsavedDefinition);
        assertThat(moduleWorker.createdFor).containsExactly(savedInfo, unsavedInfo);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).isPresent();
        verify(moduleWorker.workers.getLast()).start();
        verify(moduleWorker.workers.getLast()).refresh();
    }

    @Test
    void primaryCreatesTokenWithoutRow() {
        variables.set(NODE_TYPE_ENV_VARIABLE, "primary");

        moduleWorker.refresh();

        verify(tokenManager).createToken(unsavedDefinition);
        assertThat(moduleWorker.createdFor).containsExactlyInAnyOrder(savedInfo, unsavedInfo);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).isPresent();
        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).isPresent();
    }

    @Test
    void failingRefreshKeepsWorkerRegisteredAndReusesItOnNextPass() throws Exception {
        moduleWorker.failRefreshFor(UNSAVED_TOKEN_ID);

        moduleWorker.refresh();
        moduleWorker.refresh();

        assertThat(moduleWorker.createdFor).hasSize(2);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).containsSame(moduleWorker.workers.getFirst());
        verify(moduleWorker.workers.getFirst()).start();
        verify(moduleWorker.workers.getFirst(), times(2)).refresh();
    }

    @Test
    void failingRefreshDoesNotStopOtherTokens() throws Exception {
        moduleWorker.failRefreshFor(UNSAVED_TOKEN_ID);

        moduleWorker.refresh();

        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).containsSame(moduleWorker.workers.getLast());
        verify(moduleWorker.workers.getLast()).start();
        verify(moduleWorker.workers.getLast()).refresh();
    }

    @Test
    void pkcs11FailureOnRefreshProcessesOtherTokensThenReloadsModule() throws Exception {
        moduleWorker.failFirstRefreshWithPkcs11For(UNSAVED_TOKEN_ID);

        moduleWorker.refresh();

        final AbstractTokenWorker failingWorker = moduleWorker.workers.getFirst();
        final AbstractTokenWorker otherWorker = moduleWorker.workers.getLast();
        final InOrder inOrder = inOrder(failingWorker, otherWorker);
        inOrder.verify(otherWorker).refresh();
        inOrder.verify(failingWorker).reload();
        inOrder.verify(otherWorker).reload();
        assertThat(moduleWorker.createdFor).hasSize(2);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).containsSame(failingWorker);
        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).containsSame(otherWorker);
    }

    private static TokenDefinition tokenDefinition(String id) {
        TokenDefinition definition = mock(TokenDefinition.class);
        when(definition.getId()).thenReturn(id);
        when(definition.moduleType()).thenReturn("testModule");
        return definition;
    }

    private static Object throwOnRefresh(InvocationOnMock invocation) throws Throwable {
        if ("refresh".equals(invocation.getMethod().getName())) {
            throw new IllegalStateException("refresh failed");
        }
        return RETURNS_DEFAULTS.answer(invocation);
    }

    private static Answer<Object> pkcs11FailureOnFirstRefresh() {
        final AtomicBoolean failed = new AtomicBoolean();
        return invocation -> {
            if ("refresh".equals(invocation.getMethod().getName()) && failed.compareAndSet(false, true)) {
                throw new PKCS11Exception(1L);
            }
            return RETURNS_DEFAULTS.answer(invocation);
        };
    }

    private static final class TestModuleWorker extends AbstractModuleWorker {
        private final List<TokenDefinition> definitions;
        private final List<TokenInfo> createdFor = new ArrayList<>();
        private final List<AbstractTokenWorker> workers = new ArrayList<>();
        private final Map<String, Answer<Object>> refreshAnswers = new HashMap<>();

        TestModuleWorker(ModuleType moduleType, TokenManager tokenManager, TokenLookup tokenLookup,
                         List<TokenDefinition> definitions) {
            super(moduleType, tokenManager, tokenLookup);
            this.definitions = definitions;
        }

        void failRefreshFor(String tokenId) {
            refreshAnswers.put(tokenId, AbstractModuleWorkerTest::throwOnRefresh);
        }

        void failFirstRefreshWithPkcs11For(String tokenId) {
            refreshAnswers.put(tokenId, pkcs11FailureOnFirstRefresh());
        }

        @Override
        protected List<TokenDefinition> listTokens() {
            return definitions;
        }

        @Override
        protected AbstractTokenWorker createWorker(TokenInfo tokenInfo, TokenDefinition tokenDefinition) {
            AbstractTokenWorker worker = mock(AbstractTokenWorker.class,
                    refreshAnswers.getOrDefault(tokenDefinition.getId(), RETURNS_DEFAULTS));
            createdFor.add(tokenInfo);
            workers.add(worker);
            return worker;
        }
    }
}
