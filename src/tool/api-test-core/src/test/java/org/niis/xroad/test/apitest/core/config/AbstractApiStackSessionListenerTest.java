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
package org.niis.xroad.test.apitest.core.config;

import org.junit.jupiter.api.Test;
import org.junit.platform.launcher.LauncherSession;
import org.niis.xroad.test.apitest.core.container.BaseComposeSetup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class AbstractApiStackSessionListenerTest {

    @Test
    void stackHolderIsClearedWhenStackStopThrows() {
        var setup = mock(BaseComposeSetup.class);
        doThrow(new IllegalStateException("container ran out of memory")).when(setup).stop();
        ApiStackHolder.set(setup, new Object());
        var listener = new StubStackSessionListener();
        var session = mock(LauncherSession.class);

        assertThatThrownBy(() -> listener.launcherSessionClosed(session))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ran out of memory");

        assertThat(ApiStackHolder.setup()).isNull();
        assertThat(ApiStackHolder.seeder()).isNull();
    }

    private static final class StubStackSessionListener extends AbstractApiStackSessionListener {

        @Override
        protected BaseComposeSetup buildAndStartSetup() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Object buildAndEnsureBaseline(BaseComposeSetup setup) {
            throw new UnsupportedOperationException();
        }
    }
}
