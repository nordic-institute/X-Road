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

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.model.Event;
import com.github.dockerjava.api.model.EventActor;
import com.github.dockerjava.api.model.EventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static org.niis.xroad.test.apitest.core.container.BaseComposeSetup.COMPOSE_PROJECT_LABEL;
import static org.niis.xroad.test.apitest.core.container.BaseComposeSetup.COMPOSE_SERVICE_LABEL;

/**
 * Collects the Docker events of a compose project that show a container ran out of memory: an {@code oom} event,
 * or a {@code die} event with the exit code of {@code -XX:+ExitOnOutOfMemoryError}. A {@code die} with any other
 * exit code (a normal stop, a restart, a kill) is not a finding. A service that runs no JVM can exit with that code
 * for another reason, so its {@code die} events are not findings. The container state resets when Docker restarts
 * the container, so only the event stream keeps the evidence. When the event stream ends before {@link #close()},
 * later events are lost, so the run fails.
 */
@Slf4j
@RequiredArgsConstructor
final class ContainerOomWatcher extends ResultCallback.Adapter<Event> {

    private static final String ACTION_OOM = "oom";
    private static final String ACTION_DIE = "die";
    private static final String EXIT_CODE_ATTRIBUTE = "exitCode";
    private static final String NAME_ATTRIBUTE = "name";
    private static final String EXIT_ON_OUT_OF_MEMORY_ERROR_EXIT_CODE = "3";

    private final String composeProjectPrefix;
    private final Set<String> servicesWithoutJvm;
    private final List<Finding> findings = new CopyOnWriteArrayList<>();
    private volatile String boundProject;
    private volatile boolean closed;
    private volatile String streamEnd;

    static ContainerOomWatcher watch(DockerClient dockerClient, String composeProjectPrefix,
                                     Set<String> servicesWithoutJvm) {
        return dockerClient.eventsCmd()
                .withEventTypeFilter(EventType.CONTAINER)
                .withEventFilter(ACTION_OOM, ACTION_DIE)
                .exec(new ContainerOomWatcher(composeProjectPrefix, servicesWithoutJvm));
    }

    @Override
    public synchronized void onNext(Event event) {
        classify(event).ifPresent(finding -> {
            log.error(finding.message());
            findings.add(finding);
        });
    }

    /**
     * Limits the watcher to the exact compose project and drops the findings of any other project.
     */
    synchronized void bindProject(String project) {
        boundProject = project;
        findings.removeIf(finding -> !project.equals(finding.project()));
    }

    @Override
    public void onError(Throwable throwable) {
        recordStreamEnd(String.valueOf(throwable));
        super.onError(throwable);
    }

    @Override
    public void onComplete() {
        recordStreamEnd("completed");
        super.onComplete();
    }

    /**
     * Stops the event stream. Stream ends after this call are not counted.
     */
    @Override
    public void close() {
        closed = true;
        try {
            super.close();
        } catch (IOException e) {
            log.warn("Failed to close the Docker event stream", e);
        }
    }

    /**
     * Fails when any container of the project ran out of memory, also when it restarted afterwards, or when the
     * event stream ended before the run did.
     */
    void failIfOutOfMemory() {
        if (!findings.isEmpty()) {
            throw new IllegalStateException("Containers ran out of memory during the run:\n"
                    + findings.stream().map(Finding::message).collect(Collectors.joining("\n")));
        }
        var reason = streamEnd;
        if (reason != null) {
            throw new IllegalStateException(("The Docker event stream ended before the run did (%s); "
                    + "out-of-memory events were not watched for the whole run.").formatted(reason));
        }
    }

    private void recordStreamEnd(String reason) {
        if (!closed) {
            streamEnd = reason;
        }
    }

    private Optional<Finding> classify(Event event) {
        var attributes = Optional.ofNullable(event.getActor())
                .map(EventActor::getAttributes)
                .orElse(Map.of());
        var project = attributes.get(COMPOSE_PROJECT_LABEL);
        if (!isProjectOfStack(project)) {
            return Optional.empty();
        }
        var action = Optional.ofNullable(event.getAction()).orElse(event.getStatus());
        var container = attributes.getOrDefault(NAME_ATTRIBUTE, event.getId());
        if (ACTION_OOM.equals(action)) {
            return Optional.of(new Finding(project, "Container %s was killed for memory (oom event) at %s"
                    .formatted(container, time(event))));
        }
        if (ACTION_DIE.equals(action)
                && EXIT_ON_OUT_OF_MEMORY_ERROR_EXIT_CODE.equals(attributes.get(EXIT_CODE_ATTRIBUTE))
                && !runsNoJvm(attributes.get(COMPOSE_SERVICE_LABEL))) {
            return Optional.of(new Finding(project,
                    "Container %s exited on a Java OutOfMemoryError (die event, exit code %s) at %s"
                            .formatted(container, EXIT_ON_OUT_OF_MEMORY_ERROR_EXIT_CODE, time(event))));
        }
        return Optional.empty();
    }

    private boolean runsNoJvm(String service) {
        return service != null && servicesWithoutJvm.contains(service);
    }

    /**
     * Before {@link #bindProject} any project that starts with the prefix may be this stack's; afterwards only the
     * bound project is.
     */
    private boolean isProjectOfStack(String project) {
        if (project == null) {
            return false;
        }
        var bound = boundProject;
        return bound != null ? bound.equals(project) : project.startsWith(composeProjectPrefix);
    }

    private static String time(Event event) {
        if (event.getTimeNano() != null) {
            return Instant.ofEpochSecond(0, event.getTimeNano()).toString();
        }
        return event.getTime() != null ? Instant.ofEpochSecond(event.getTime()).toString() : "unknown time";
    }

    private record Finding(String project, String message) {
    }
}
