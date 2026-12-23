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
import org.niis.xroad.signer.api.dto.TokenInfo;
import org.niis.xroad.signer.core.tokenmanager.TokenLookup;
import org.niis.xroad.signer.core.tokenmanager.TokenManager;
import org.niis.xroad.signer.core.tokenmanager.token.AbstractTokenWorker;
import org.niis.xroad.signer.core.tokenmanager.token.TokenDefinition;
import uk.org.webcompere.systemstubs.environment.EnvironmentVariables;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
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
    private static final String THIRD_TOKEN_ID = "third-token";
    private static final String REFRESH_FAILED = "refresh failed";

    @SystemStub
    private final EnvironmentVariables variables = new EnvironmentVariables();

    private final TokenManager tokenManager = mock(TokenManager.class);
    private final TokenLookup tokenLookup = mock(TokenLookup.class);
    private final ModuleType moduleType = mock(ModuleType.class);

    private final TokenDefinition unsavedDefinition = tokenDefinition(UNSAVED_TOKEN_ID);
    private final TokenDefinition savedDefinition = tokenDefinition(SAVED_TOKEN_ID);
    private final TokenInfo unsavedInfo = mock(TokenInfo.class);
    private final TokenInfo savedInfo = mock(TokenInfo.class);
    private final TokenDefinition thirdDefinition = tokenDefinition(THIRD_TOKEN_ID);
    private final TokenInfo thirdInfo = mock(TokenInfo.class);

    private final AbstractTokenWorker unsavedWorker = mock(AbstractTokenWorker.class);
    private final AbstractTokenWorker savedWorker = mock(AbstractTokenWorker.class);
    private final AbstractTokenWorker thirdWorker = mock(AbstractTokenWorker.class);

    private final TestModuleWorker moduleWorker = new TestModuleWorker(moduleType, tokenManager, tokenLookup,
            List.of(unsavedDefinition, savedDefinition),
            Map.of(UNSAVED_TOKEN_ID, unsavedWorker, SAVED_TOKEN_ID, savedWorker, THIRD_TOKEN_ID, thirdWorker));

    @BeforeEach
    void setUp() {
        variables.remove(NODE_TYPE_ENV_VARIABLE);
        when(tokenLookup.getTokenInfo(SAVED_TOKEN_ID)).thenReturn(savedInfo);
        when(tokenManager.createToken(unsavedDefinition)).thenReturn(unsavedInfo);
        when(tokenLookup.getTokenInfo(THIRD_TOKEN_ID)).thenReturn(thirdInfo);
    }

    @Test
    void secondaryCreatesNoWorkerForTokenWithoutRowAndProcessesOthers() throws Exception {
        variables.set(NODE_TYPE_ENV_VARIABLE, "secondary");

        moduleWorker.refresh();

        verify(tokenManager, never()).createToken(unsavedDefinition);
        assertThat(moduleWorker.createdFor).containsExactly(savedInfo);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).isEmpty();
        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).isPresent();
        verify(savedWorker).start();
        verify(savedWorker).refresh();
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
        verify(unsavedWorker).start();
        verify(unsavedWorker).refresh();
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
        doThrow(new IllegalStateException(REFRESH_FAILED)).when(unsavedWorker).refresh();

        moduleWorker.refresh();
        moduleWorker.refresh();

        assertThat(moduleWorker.createdFor).hasSize(2);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).containsSame(unsavedWorker);
        verify(unsavedWorker).start();
        verify(unsavedWorker, times(2)).refresh();
    }

    @Test
    void failingRefreshDoesNotStopOtherTokens() throws Exception {
        doThrow(new IllegalStateException(REFRESH_FAILED)).when(unsavedWorker).refresh();

        moduleWorker.refresh();

        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).containsSame(savedWorker);
        verify(savedWorker).start();
        verify(savedWorker).refresh();
    }

    @Test
    void failingRefreshStillStopsWorkerOfLostToken() throws Exception {
        moduleWorker.refresh();
        doThrow(new IllegalStateException(REFRESH_FAILED)).when(thirdWorker).refresh();
        moduleWorker.list(savedDefinition, thirdDefinition);

        moduleWorker.refresh();

        verify(unsavedWorker).destroy();
        verify(savedWorker, never()).destroy();
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).isEmpty();
        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).containsSame(savedWorker);
        assertThat(moduleWorker.getTokenById(THIRD_TOKEN_ID)).containsSame(thirdWorker);
    }

    @Test
    void pkcs11FailureOnRefreshProcessesOtherTokensThenReloadsModule() throws Exception {
        doThrow(new PKCS11Exception(1L)).doNothing().when(unsavedWorker).refresh();

        moduleWorker.refresh();

        verify(savedWorker, times(2)).refresh();
        verify(unsavedWorker).reload();
        verify(savedWorker).reload();
        assertThat(moduleWorker.createdFor).hasSize(2);
        assertThat(moduleWorker.getTokenById(UNSAVED_TOKEN_ID)).containsSame(unsavedWorker);
        assertThat(moduleWorker.getTokenById(SAVED_TOKEN_ID)).containsSame(savedWorker);
    }

    private static TokenDefinition tokenDefinition(String id) {
        TokenDefinition definition = mock(TokenDefinition.class);
        when(definition.getId()).thenReturn(id);
        when(definition.moduleType()).thenReturn("testModule");
        return definition;
    }

    private static final class TestModuleWorker extends AbstractModuleWorker {
        private final List<TokenInfo> createdFor = new ArrayList<>();
        private final Map<String, AbstractTokenWorker> workersByTokenId;
        private List<TokenDefinition> definitions;

        TestModuleWorker(ModuleType moduleType, TokenManager tokenManager, TokenLookup tokenLookup,
                         List<TokenDefinition> definitions, Map<String, AbstractTokenWorker> workersByTokenId) {
            super(moduleType, tokenManager, tokenLookup);
            this.definitions = definitions;
            this.workersByTokenId = workersByTokenId;
        }

        void list(TokenDefinition... listed) {
            definitions = List.of(listed);
        }

        @Override
        protected List<TokenDefinition> listTokens() {
            return definitions;
        }

        @Override
        protected AbstractTokenWorker createWorker(TokenInfo tokenInfo, TokenDefinition tokenDefinition) {
            createdFor.add(tokenInfo);
            return workersByTokenId.get(tokenDefinition.getId());
        }
    }
}
