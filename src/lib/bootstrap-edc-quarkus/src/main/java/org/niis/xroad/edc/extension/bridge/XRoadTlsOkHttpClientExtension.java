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
package org.niis.xroad.edc.extension.bridge;

import okhttp3.Dispatcher;
import okhttp3.OkHttpClient;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.spi.EdcException;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.niis.xroad.common.properties.config.ConfigKey;
import org.niis.xroad.common.properties.config.keys.DspConfigKeys;
import org.niis.xroad.edc.reload.PeriodicMaterialReloader;
import org.niis.xroad.edc.trust.ConnectorTlsCaTrustManagerLoader;
import org.niis.xroad.edc.trust.DelegatingTrustManager;
import org.niis.xroad.edc.trust.RejectAllTrustManager;
import org.niis.xroad.globalconf.GlobalConfProvider;
import org.niis.xroad.globalconf.model.GlobalConfInitException;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509ExtendedTrustManager;

import java.security.GeneralSecurityException;
import java.time.Duration;

/**
 * Replaces the default EDC {@link OkHttpClient} with one whose outbound TLS trust is entirely X-Road's own:
 * exactly the certificate authorities globalconf's {@code approvedConnectorTlsCA} list designates, fail-closed. This is
 * the one place in the X-Road EDC distribution that builds the singleton OkHttp client every DataSpace outbound
 * connection — DID resolution, STS/OAuth2, DSP dispatch, credential and status-list fetches — shares, so it
 * is also the only place trust needs replacing. The JVM default trust store is never merged in, and the member
 * {@code approvedCA} list is never consulted.
 *
 * <p>It is also the only place that sets the client's request limits and timeouts. They come from the
 * {@code xroad.dsp.outbound-http.*} keys of {@link DspConfigKeys}: the {@link Dispatcher}'s {@code maxRequests}
 * and {@code maxRequestsPerHost}, and the connect and read timeouts. Each value is applied as configured; a
 * value below 1 is replaced by that key's default.
 *
 * <p>The {@code @Inject OkHttpClient} field makes EDC's dependency resolver run this extension after every other
 * extension that provides an {@code OkHttpClient}, so that this client is the last one registered.
 */
@Extension(XRoadTlsOkHttpClientExtension.NAME)
public class XRoadTlsOkHttpClientExtension implements ServiceExtension {

    static final String NAME = "X-Road TLS OkHttpClient";

    private static final String TRUST_MATERIAL_NAME = "ds-tls-ca-trust";

    /** Mirrors {@code xroad.edc.web.https.keystore.reload-interval-seconds} (XRoadJettyExtension) in naming. */
    private static final String RELOAD_INTERVAL_SETTING = "xroad.edc.web.https.trust.reload-interval-seconds";
    private static final long DEFAULT_RELOAD_INTERVAL_SECONDS = 60;
    private static final int RELOAD_MAX_ATTEMPTS_PER_CYCLE = 3;
    private static final Duration RELOAD_RETRY_DELAY = Duration.ofSeconds(2);

    @Inject
    @SuppressWarnings("unused")
    private OkHttpClient edcClient;

    private final Duration pendingPollInterval;

    private PeriodicMaterialReloader<?> reloader;

    public XRoadTlsOkHttpClientExtension() {
        this(PeriodicMaterialReloader.DEFAULT_PENDING_INTERVAL);
    }

    XRoadTlsOkHttpClientExtension(Duration pendingPollInterval) {
        this.pendingPollInterval = pendingPollInterval;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Provider
    public OkHttpClient okHttpClient(ServiceExtensionContext context) {
        var monitor = context.getMonitor();
        var globalConfProvider = context.getService(GlobalConfProvider.class);
        var loader = new ConnectorTlsCaTrustManagerLoader(globalConfProvider);
        var initial = loadInitial(loader, monitor);

        var listTrustManager = new DelegatingTrustManager(
                initial.loaded() != null ? initial.loaded().material() : RejectAllTrustManager.INSTANCE);

        var reloadInterval = Duration.ofSeconds(context.getSetting(RELOAD_INTERVAL_SETTING, DEFAULT_RELOAD_INTERVAL_SECONDS));
        reloader = initial.loaded() != null
                ? PeriodicMaterialReloader.schedule(TRUST_MATERIAL_NAME, initial.loaded(), reloadInterval,
                        RELOAD_MAX_ATTEMPTS_PER_CYCLE, RELOAD_RETRY_DELAY, loader::load, listTrustManager::setDelegate, monitor)
                : PeriodicMaterialReloader.scheduleUntilFirstLoad(TRUST_MATERIAL_NAME, pendingPollInterval, reloadInterval,
                        RELOAD_MAX_ATTEMPTS_PER_CYCLE, RELOAD_RETRY_DELAY, loader::load, listTrustManager::setDelegate, monitor,
                        initial.failure());

        return buildClient(listTrustManager,
                resolveTimeout(context, monitor, DspConfigKeys.OUTBOUND_HTTP_CONNECT_TIMEOUT_MS),
                resolveTimeout(context, monitor, DspConfigKeys.OUTBOUND_HTTP_READ_TIMEOUT_MS),
                resolveLimit(context, monitor, DspConfigKeys.OUTBOUND_HTTP_MAX_REQUESTS),
                resolveLimit(context, monitor, DspConfigKeys.OUTBOUND_HTTP_MAX_REQUESTS_PER_HOST));
    }

    @Override
    public void shutdown() {
        if (reloader != null) {
            reloader.close();
        }
    }

    /**
     * Globalconf answering successfully with an empty list and globalconf being unreadable are deliberately
     * different outcomes everywhere else in this class's collaborators — but at boot, before any reload cycle
     * has had a chance to run, both must leave the DataSpace TLS surface in the same safe place: rejecting every
     * connection rather than aborting startup (unlike the serving keystore, an empty or unreachable trust list is
     * a valid running state). When the boot load fails, the reloader polls at the pending interval until the
     * first load succeeds and then continues at the normal interval. Globalconf that has not been initialized yet
     * is an expected state on a fresh Security Server, so it is logged as a warning without a stack trace.
     */
    private static InitialLoad loadInitial(ConnectorTlsCaTrustManagerLoader loader, Monitor monitor) {
        try {
            return new InitialLoad(loader.load(), null);
        } catch (GlobalConfInitException e) {
            monitor.warning("Globalconf is not initialized yet; rejecting all DataSpace TLS connections until the "
                    + "DataSpace TLS CA list can be loaded: " + e.getMessage());
            return new InitialLoad(null, String.valueOf(e.getMessage()));
        } catch (RuntimeException e) {
            monitor.severe("Failed to load the DataSpace TLS CA list from globalconf at startup; rejecting all "
                    + "DataSpace TLS connections until a poll succeeds", e);
            return new InitialLoad(null, String.valueOf(e.getMessage()));
        }
    }

    private static OkHttpClient buildClient(X509ExtendedTrustManager trustManager, Duration connectTimeout, Duration readTimeout,
                                            int maxRequests, int maxRequestsPerHost) {
        try {
            var sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[] {trustManager}, null);
            var dispatcher = new Dispatcher();
            dispatcher.setMaxRequests(maxRequests);
            dispatcher.setMaxRequestsPerHost(maxRequestsPerHost);
            return new OkHttpClient.Builder()
                    .sslSocketFactory(sslContext.getSocketFactory(), trustManager)
                    .connectTimeout(connectTimeout)
                    .readTimeout(readTimeout)
                    .dispatcher(dispatcher)
                    .build();
        } catch (GeneralSecurityException e) {
            throw new EdcException("Failed to initialize the DataSpace outbound TLS trust context", e);
        }
    }

    private static int resolveLimit(ServiceExtensionContext context, Monitor monitor, ConfigKey<Integer> key) {
        int defaultValue = key.convertedDefaultValue();
        int configuredValue = context.getSetting(key.key(), defaultValue);
        if (configuredValue < 1) {
            monitor.warning("%s: %s must be at least 1, got %d; using %d"
                    .formatted(NAME, key.key(), configuredValue, defaultValue));
            return defaultValue;
        }
        return configuredValue;
    }

    private static Duration resolveTimeout(ServiceExtensionContext context, Monitor monitor, ConfigKey<Long> key) {
        long defaultMillis = key.convertedDefaultValue();
        long configuredMillis = context.getSetting(key.key(), defaultMillis);
        if (configuredMillis < 1) {
            monitor.warning("%s: %s must be at least 1, got %d; using %d"
                    .formatted(NAME, key.key(), configuredMillis, defaultMillis));
            return Duration.ofMillis(defaultMillis);
        }
        return Duration.ofMillis(configuredMillis);
    }

    private record InitialLoad(PeriodicMaterialReloader.Loaded<X509ExtendedTrustManager> loaded, String failure) {
    }
}
