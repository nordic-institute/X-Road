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
package org.niis.xroad.test.apitest.core.container;

import com.github.dockerjava.api.model.Event;
import com.github.dockerjava.api.model.EventActor;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContainerOomWatcherTest {

    private static final String PROJECT = "ss-api-";
    private static final String CONTAINER = "ss-api-4f2a-signer-1";

    private final ContainerOomWatcher watcher = new ContainerOomWatcher(PROJECT);

    @Test
    void oomEventFailsRunAndNamesContainerAlsoAfterRestart() {
        watcher.onNext(containerEvent("oom", "ss-api-4f2a", CONTAINER, null));
        watcher.onNext(containerEvent("die", "ss-api-4f2a", CONTAINER, "137"));
        watcher.onNext(containerEvent("die", "ss-api-4f2a", "ss-api-4f2a-proxy-1", "143"));

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(CONTAINER)
                .hasMessageContaining("oom")
                .hasMessageContaining("1970-01-01T00:00:01Z");
    }

    @Test
    void dieWithExitOnOutOfMemoryErrorCodeFailsRun() {
        watcher.onNext(containerEvent("die", "ss-api-4f2a", CONTAINER, "3"));

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(CONTAINER)
                .hasMessageContaining("exit code 3");
    }

    @Test
    void dieFromNormalStopOrKillWithoutOomEventDoesNotFailRun() {
        watcher.onNext(containerEvent("die", "ss-api-4f2a", CONTAINER, "137"));
        watcher.onNext(containerEvent("die", "ss-api-4f2a", CONTAINER, "143"));

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void eventsOfOtherComposeProjectDoNotFailRun() {
        watcher.onNext(containerEvent("oom", "ss0-9c1d", "ss0-9c1d-proxy-1", null));
        watcher.onNext(containerEvent("die", "ss0-9c1d", "ss0-9c1d-proxy-1", "3"));
        watcher.onNext(new Event().withAction("oom").withId("0a1b2c"));

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    private static Event containerEvent(String action, String project, String container, String exitCode) {
        var attributes = exitCode == null
                ? Map.of("com.docker.compose.project", project, "name", container)
                : Map.of("com.docker.compose.project", project, "name", container, "exitCode", exitCode);
        return new Event()
                .withAction(action)
                .withId("0a1b2c")
                .withTimenano(1_000_000_000L)
                .withEventActor(new EventActor().withAttributes(attributes));
    }
}
