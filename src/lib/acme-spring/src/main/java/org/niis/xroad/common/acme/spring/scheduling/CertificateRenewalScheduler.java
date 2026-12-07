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
package org.niis.xroad.common.acme.spring.scheduling;

import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.acme.config.AcmeSchedulingProperties;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.time.Duration;
import java.util.concurrent.ScheduledFuture;

import static java.time.temporal.ChronoUnit.SECONDS;

@Slf4j
public class CertificateRenewalScheduler implements DisposableBean {

    private final AcmeRenewalWorker acmeRenewalWorker;
    private final AcmeSchedulingProperties acmeConfig;
    private final TaskScheduler taskScheduler;
    private final boolean ownsTaskScheduler;
    private final boolean backoffEnabled;
    private ScheduledFuture<?> scheduledFuture;

    private static final Duration RECOVERY_DELAY = Duration.of(60, SECONDS);
    private static final Duration INITIAL_DELAY = Duration.of(5, SECONDS);
    private static final int MAX_BACKOFF_DOUBLINGS = 30;
    private boolean retryMode;
    private int consecutiveFailures;
    private boolean cycleRunning;
    private boolean rerunRequested;
    private boolean rescheduledDuringCycle;
    private volatile boolean shuttingDown;

    public CertificateRenewalScheduler(AcmeRenewalWorker acmeRenewalWorker, AcmeSchedulingProperties acmeConfig,
                                       TaskScheduler taskScheduler) {
        this(acmeRenewalWorker, acmeConfig, taskScheduler, false, false);
    }

    /**
     * @param backoffEnabled when true, retries after a failure double from the retry delay up to the renewal
     *                       interval; when false, every retry waits the fixed retry delay
     */
    public CertificateRenewalScheduler(AcmeRenewalWorker acmeRenewalWorker, AcmeSchedulingProperties acmeConfig,
                                       TaskScheduler taskScheduler, boolean backoffEnabled) {
        this(acmeRenewalWorker, acmeConfig, taskScheduler, false, backoffEnabled);
    }

    private CertificateRenewalScheduler(AcmeRenewalWorker acmeRenewalWorker, AcmeSchedulingProperties acmeConfig,
                                        TaskScheduler taskScheduler, boolean ownsTaskScheduler,
                                        boolean backoffEnabled) {
        this.acmeRenewalWorker = acmeRenewalWorker;
        this.acmeConfig = acmeConfig;
        this.taskScheduler = taskScheduler;
        this.ownsTaskScheduler = ownsTaskScheduler;
        this.backoffEnabled = backoffEnabled;
    }

    /**
     * Creates a {@link CertificateRenewalScheduler} backed by its own single-thread {@link ThreadPoolTaskScheduler},
     * isolated from any shared {@code TaskScheduler} used elsewhere in the application. The dedicated scheduler is
     * started immediately and is shut down when this instance is {@linkplain #destroy() destroyed}.
     */
    public static CertificateRenewalScheduler withDedicatedScheduler(AcmeRenewalWorker acmeRenewalWorker,
                                                                     AcmeSchedulingProperties acmeConfig,
                                                                     String threadNamePrefix) {
        return withDedicatedScheduler(acmeRenewalWorker, acmeConfig, threadNamePrefix, false);
    }

    /**
     * Same as {@link #withDedicatedScheduler(AcmeRenewalWorker, AcmeSchedulingProperties, String)}, with the retry
     * back-off enabled or disabled as in {@link #CertificateRenewalScheduler(AcmeRenewalWorker,
     * AcmeSchedulingProperties, TaskScheduler, boolean)}.
     */
    public static CertificateRenewalScheduler withDedicatedScheduler(AcmeRenewalWorker acmeRenewalWorker,
                                                                     AcmeSchedulingProperties acmeConfig,
                                                                     String threadNamePrefix,
                                                                     boolean backoffEnabled) {
        var scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix(threadNamePrefix);
        scheduler.initialize();
        log.info("Started dedicated ACME renewal scheduler thread '{}'", threadNamePrefix);
        return new CertificateRenewalScheduler(acmeRenewalWorker, acmeConfig, scheduler, true, backoffEnabled);
    }

    public synchronized void init() {
        reschedule(INITIAL_DELAY);
    }

    @Override
    public void destroy() {
        shuttingDown = true;
        cancelNext();
        if (ownsTaskScheduler) {
            log.info("Shutting down dedicated ACME renewal scheduler thread");
            ((ThreadPoolTaskScheduler) taskScheduler).shutdown();
        }
    }

    private Duration getNextDelay() {
        final long retryDelay = acmeConfig.getAcmeRenewalRetryDelay();
        final long interval = acmeConfig.getAcmeRenewalInterval();
        if (retryMode && retryDelay < interval) {
            if (!backoffEnabled) {
                return Duration.of(retryDelay, SECONDS);
            }
            long backoff = retryDelay << Math.min(Math.max(consecutiveFailures - 1, 0), MAX_BACKOFF_DOUBLINGS);
            return Duration.of(Math.min(backoff, interval), SECONDS);
        }
        return Duration.of(interval, SECONDS);
    }

    public synchronized void success() {
        log.info("ACME certificate renewal cycle successfully completed, continuing with normal scheduling");
        retryMode = false;
        consecutiveFailures = 0;
    }

    public synchronized void failure() {
        consecutiveFailures++;
        if (!retryMode) {
            log.info("ACME certificate renewal failed, switching to retry backoff schedule");
            retryMode = true;
            reschedule(getNextDelay());
        } else {
            log.info("ACME certificate renewal retry failed, continuing along backoff schedule");
        }
    }

    public synchronized void globalConfInvalidated() {
        log.info("ACME certificate renewal cycle failed due to invalid global configuration, "
                + "switching to global configuration recovery schedule");
        deferCycle();
        retryMode = false;
        consecutiveFailures = 0;
    }

    /**
     * Starts a renewal cycle at once instead of waiting for the next scheduled one. Called while a cycle runs, it
     * asks for exactly one more cycle after the running one ends, so two cycles never run in parallel and repeated
     * calls collapse into one extra cycle.
     */
    public synchronized void runNow() {
        if (shuttingDown) {
            return;
        }
        if (cycleRunning) {
            rerunRequested = true;
            return;
        }
        reschedule(Duration.ZERO);
    }

    /**
     * Ends the running cycle without a renewal attempt and reschedules the next one after the short recovery
     * delay. Keeps the retry backoff state, so a cycle skipped on a precondition outside the renewal itself
     * does not discard an earlier failure's schedule.
     */
    public synchronized void deferCycle() {
        reschedule(RECOVERY_DELAY);
        rescheduledDuringCycle = true;
    }

    private void runJob() {
        synchronized (this) {
            if (cycleRunning) {
                rerunRequested = true;
                return;
            }
            cycleRunning = true;
            rerunRequested = false;
            rescheduledDuringCycle = false;
        }
        try {
            acmeRenewalWorker.execute(this);
        } finally {
            endCycle();
        }
    }

    private synchronized void endCycle() {
        cycleRunning = false;
        if (rerunRequested) {
            rerunRequested = false;
            reschedule(Duration.ZERO);
        } else if (!rescheduledDuringCycle) {
            // deferCycle() already scheduled its own recovery delay; scheduling again here with
            // getNextDelay() (which no longer reflects that call's intent) would immediately cancel and replace
            // it with the normal, much longer renewal interval.
            reschedule(getNextDelay());
        }
    }

    private synchronized void cancelNext() {
        if (this.scheduledFuture != null) {
            this.scheduledFuture.cancel(false);
        }
    }

    private synchronized void reschedule(Duration delay) {
        if (shuttingDown) {
            return;
        }
        cancelNext();
        log.trace("Rescheduling job after {}", delay);
        this.scheduledFuture = taskScheduler.schedule(this::runJob, taskScheduler.getClock().instant().plus(delay));
    }
}
