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
package org.niis.xroad.opmonitor.core;

import io.grpc.BindableService;
import io.quarkus.arc.All;
import io.quarkus.runtime.Startup;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.niis.xroad.common.properties.config.keys.CommonRpcConfigKeys;
import org.niis.xroad.common.properties.config.keys.OpMonitorConfigKeys;
import org.niis.xroad.common.rpc.RpcProperties;
import org.niis.xroad.common.rpc.credentials.RpcCredentialsConfigurer;
import org.niis.xroad.common.rpc.server.ManagedRpcServer;
import org.niis.xroad.opmonitor.core.config.OpMonitorServerProperties;

import java.io.IOException;
import java.util.List;

@Slf4j
@Startup
@Singleton
public class OpMonitorRpcServer extends ManagedRpcServer {

    public OpMonitorRpcServer(@All List<BindableService> services,
                              OpMonitorServerProperties rpcServerProperties,
                              RpcCredentialsConfigurer rpcCredentialsConfigurer,
                              RpcProperties rpcProperties) {
        super(services, rpcServerProperties, rpcCredentialsConfigurer, rpcServerProperties.allowedClientNames());
        if (!rpcProperties.useTls()) {
            warnTlsOff(rpcServerProperties.allowedClientNames().isEmpty());
        }
    }

    private static void warnTlsOff(boolean noAllowedClientNames) {
        if (noAllowedClientNames) {
            log.warn("{} is false: op-monitor RPC traffic is not encrypted", CommonRpcConfigKeys.USE_TLS.key());
        } else {
            log.warn("{} is false: op-monitor RPC traffic is not encrypted and the allowed client names set in {} are not enforced",
                    CommonRpcConfigKeys.USE_TLS.key(), OpMonitorConfigKeys.RPC_ALLOWED_CLIENT_NAMES.key());
        }
    }

    @Override
    @PostConstruct
    public void init() throws IOException {
        super.init();
    }

    @Override
    @PreDestroy
    public void destroy() throws InterruptedException {
        super.destroy();
    }
}
