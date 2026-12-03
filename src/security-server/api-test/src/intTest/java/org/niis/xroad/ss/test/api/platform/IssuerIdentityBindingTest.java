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
package org.niis.xroad.ss.test.api.platform;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.niis.xroad.ss.test.api.SsApiTest;
import org.niis.xroad.ss.test.api.SsApiTestContainerSetup;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.niis.xroad.ss.test.api.platform.IssuerBindingSupport.bindIssuer;
import static org.niis.xroad.ss.test.api.platform.IssuerBindingSupport.getStatusList;
import static org.niis.xroad.ss.test.api.platform.IssuerBindingSupport.unbindIssuer;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Traces the Issuer Service from an unbound start to a bound identity against the api-test stack's centerui
 * stub database (only {@code issuer_dids}, {@code system_parameters} and {@code configuration_properties},
 * seeded unbound): the statuslist endpoint refuses while unbound, and starts answering "no list yet" once a
 * binding row exists and the identity holder has refreshed. This test issues no credential.
 */
@DisplayName("Issuer Service binding: unbound start serves no statuslist, bound serves no list yet")
@ResourceLock(IssuerBindingSupport.RESOURCE_LOCK)
@SuppressWarnings("checkstyle:magicnumber")
class IssuerIdentityBindingTest extends SsApiTest {

    private static final Duration POLL_INTERVAL = Duration.ofSeconds(2);
    private static final Duration IDENTITY_REFRESH_TIMEOUT = Duration.ofSeconds(90);

    @Test
    @DisplayName("statuslist GET is 503 while unbound and becomes 404 once the issuer_dids row is bound")
    void statusListGoesFrom503To404OnceBound(SsApiTestContainerSetup stack) {
        given("the Issuer Service is unbound, once its identity holder has dropped any binding a previous test removed", () ->
                await()
                        .pollDelay(Duration.ZERO)
                        .pollInterval(POLL_INTERVAL)
                        .atMost(IDENTITY_REFRESH_TIMEOUT)
                        .ignoreExceptions()
                        .untilAsserted(() ->
                                assertThat(getStatusList(stack).statusCode()).isEqualTo(503)));

        try {
            when("the issuer_dids row is inserted into the centerui stub database", () ->
                    bindIssuer(stack));

            then("the statuslist GET becomes 404 once the identity holder has refreshed", () ->
                    await()
                            .pollDelay(Duration.ZERO)
                            .pollInterval(POLL_INTERVAL)
                            .atMost(IDENTITY_REFRESH_TIMEOUT)
                            .ignoreExceptions()
                            .untilAsserted(() ->
                                    assertThat(getStatusList(stack).statusCode()).isEqualTo(404)));
        } finally {
            and("the issuer_dids row is removed again", () ->
                    unbindIssuer(stack));
        }
    }
}
