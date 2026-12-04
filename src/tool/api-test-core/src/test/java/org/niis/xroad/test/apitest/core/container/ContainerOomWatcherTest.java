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

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.niis.xroad.test.apitest.core.container.BaseComposeSetup.COMPOSE_PROJECT_LABEL;
import static org.niis.xroad.test.apitest.core.container.BaseComposeSetup.COMPOSE_SERVICE_LABEL;

class ContainerOomWatcherTest {

    private static final String PREFIX = "op-monitor-";
    private static final String PROJECT = PREFIX + "4f2a1b";
    private static final String CONTAINER = PROJECT + "-signer-1";
    private static final String SIBLING_PROJECT = PREFIX + "9c1d2e";
    private static final String SIBLING_CONTAINER = SIBLING_PROJECT + "-signer-1";

    private static final String NON_JVM_SERVICE = "hurl";
    private static final String JVM_SERVICE = "signer";

    private final ContainerOomWatcher watcher = new ContainerOomWatcher(PREFIX, Set.of(NON_JVM_SERVICE));

    @Test
    void oomEventFailsRunAndNamesContainer() {
        watcher.onNext(containerEvent("oom", PROJECT, CONTAINER, null));

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(CONTAINER)
                .hasMessageContaining("oom");
    }

    @Test
    void dieWithExitOnOutOfMemoryErrorCodeFailsRun() {
        watcher.onNext(containerEvent("die", PROJECT, CONTAINER, "3"));

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(CONTAINER)
                .hasMessageContaining("exit code 3");
    }

    @Test
    void dieFromNormalStopOrKillWithoutOomEventDoesNotFailRun() {
        watcher.onNext(containerEvent("die", PROJECT, CONTAINER, "137"));
        watcher.onNext(containerEvent("die", PROJECT, CONTAINER, "143"));

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void eventsOfOtherComposeProjectDoNotFailRun() {
        watcher.onNext(containerEvent("oom", "ss0-9c1d2e", "ss0-9c1d2e-proxy-1", null));
        watcher.onNext(containerEvent("die", "ss0-9c1d2e", "ss0-9c1d2e-proxy-1", "3"));

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void siblingProjectWithSamePrefixDoesNotFailRunOnceBound() {
        watcher.bindProject(PROJECT);

        watcher.onNext(containerEvent("oom", SIBLING_PROJECT, SIBLING_CONTAINER, null));

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void oomOfOwnProjectBeforeBindingStillFailsRunAfterBinding() {
        watcher.onNext(containerEvent("oom", PROJECT, CONTAINER, null));

        watcher.bindProject(PROJECT);

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(CONTAINER);
    }

    @Test
    void siblingOomReceivedBeforeBindingIsDroppedOnBinding() {
        watcher.onNext(containerEvent("oom", SIBLING_PROJECT, SIBLING_CONTAINER, null));

        watcher.bindProject(PROJECT);

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void eventWithoutActorDoesNotFailRun() {
        watcher.onNext(new Event().withAction("oom").withId("0a1b2c"));

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void streamErrorBeforeCloseFailsRunAndNamesStreamEndAndError() {
        watcher.onError(new IOException("connection reset"));

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("event stream ended before the run did")
                .hasMessageContaining("connection reset")
                .hasMessageContaining("not watched for the whole run");
    }

    @Test
    void streamCompletionBeforeCloseFailsRun() {
        watcher.onComplete();

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("event stream ended before the run did")
                .hasMessageContaining("completed");
    }

    @Test
    void streamEndAfterCloseDoesNotFailRun() {
        watcher.close();
        watcher.onError(new IOException("connection reset"));
        watcher.onComplete();

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void oomFindingIsStillReportedWhenStreamEndedEarly() {
        watcher.onNext(containerEvent("oom", PROJECT, CONTAINER, null));
        watcher.onComplete();

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Containers ran out of memory")
                .hasMessageContaining(CONTAINER);
    }

    @Test
    void dieWithExitCodeThreeFromServiceWithoutJvmDoesNotFailRun() {
        watcher.onNext(containerEvent("die", PROJECT, PROJECT + "-hurl-1", "3", NON_JVM_SERVICE));

        assertThatCode(watcher::failIfOutOfMemory).doesNotThrowAnyException();
    }

    @Test
    void oomEventFromServiceWithoutJvmFailsRun() {
        watcher.onNext(containerEvent("oom", PROJECT, PROJECT + "-hurl-1", null, NON_JVM_SERVICE));

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(PROJECT + "-hurl-1");
    }

    @Test
    void dieWithExitCodeThreeFromServiceOutsideNonJvmSetFailsRun() {
        watcher.onNext(containerEvent("die", PROJECT, CONTAINER, "3", JVM_SERVICE));

        assertThatThrownBy(watcher::failIfOutOfMemory)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(CONTAINER);
    }

    private static Event containerEvent(String action, String project, String container, String exitCode) {
        return containerEvent(action, project, container, exitCode, null);
    }

    private static Event containerEvent(String action, String project, String container, String exitCode,
                                        String service) {
        var attributes = new HashMap<>(Map.of(COMPOSE_PROJECT_LABEL, project, "name", container));
        if (exitCode != null) {
            attributes.put("exitCode", exitCode);
        }
        if (service != null) {
            attributes.put(COMPOSE_SERVICE_LABEL, service);
        }
        return new Event()
                .withAction(action)
                .withId("0a1b2c")
                .withTimenano(1_000_000_000L)
                .withEventActor(new EventActor().withAttributes(attributes));
    }
}
