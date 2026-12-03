/*
 * The MIT License
 *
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
package org.niis.xroad.securityserver.restapi.service;

import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.SecurityServerId;

import org.junit.jupiter.api.Test;
import org.niis.xroad.common.core.exception.XrdRuntimeException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DiagnosticRestRequestEncoderTest {

    private static final String SPECIAL = "a/b?c#d%e f";
    private static final String SPECIAL_ENCODED = "a%2Fb%3Fc%23d%25e%20f";

    @Test
    void listMethodsPathKeepsEachPartInItsOwnSegment() {
        var target = ClientId.Conf.create("I" + SPECIAL, "C" + SPECIAL, "M" + SPECIAL, "S" + SPECIAL);

        var path = DiagnosticRestRequestEncoder.listMethodsPath(target);

        assertThat(path).isEqualTo("/r1/I" + SPECIAL_ENCODED + "/C" + SPECIAL_ENCODED + "/M" + SPECIAL_ENCODED
                + "/S" + SPECIAL_ENCODED + "/listMethods");
        assertThat(path).doesNotContain("?", "#");
    }

    @Test
    void clientHeaderValueEncodesEachPartOfSubsystemForm() {
        var client = ClientId.Conf.create("I" + SPECIAL, "C" + SPECIAL, "M" + SPECIAL, "S" + SPECIAL);

        assertThat(DiagnosticRestRequestEncoder.clientHeaderValue(client))
                .isEqualTo("I" + SPECIAL_ENCODED + "/C" + SPECIAL_ENCODED + "/M" + SPECIAL_ENCODED
                        + "/S" + SPECIAL_ENCODED);
    }

    @Test
    void clientHeaderValueEncodesEachPartOfMemberForm() {
        var client = ClientId.Conf.create("I" + SPECIAL, "C" + SPECIAL, "M" + SPECIAL);

        assertThat(DiagnosticRestRequestEncoder.clientHeaderValue(client))
                .isEqualTo("I" + SPECIAL_ENCODED + "/C" + SPECIAL_ENCODED + "/M" + SPECIAL_ENCODED);
    }

    @Test
    void securityServerHeaderValueEncodesEachPart() {
        var securityServer = SecurityServerId.Conf.create("I" + SPECIAL, "C" + SPECIAL, "M" + SPECIAL, "S" + SPECIAL);

        assertThat(DiagnosticRestRequestEncoder.securityServerHeaderValue(securityServer))
                .isEqualTo("I" + SPECIAL_ENCODED + "/C" + SPECIAL_ENCODED + "/M" + SPECIAL_ENCODED
                        + "/S" + SPECIAL_ENCODED);
    }

    @Test
    void listMethodsPathEncodesPartsThatAreOnlyDots() {
        var target = ClientId.Conf.create("..", "..", "..", "..");

        assertThat(DiagnosticRestRequestEncoder.listMethodsPath(target))
                .isEqualTo("/r1/%2E%2E/%2E%2E/%2E%2E/%2E%2E/listMethods");
    }

    @Test
    void clientHeaderValueEncodesPartsThatAreOnlyDots() {
        var subsystemForm = ClientId.Conf.create(".", "..", ".", "..");
        var memberForm = ClientId.Conf.create("..", ".", "..");

        assertThat(DiagnosticRestRequestEncoder.clientHeaderValue(subsystemForm))
                .isEqualTo("%2E/%2E%2E/%2E/%2E%2E");
        assertThat(DiagnosticRestRequestEncoder.clientHeaderValue(memberForm))
                .isEqualTo("%2E%2E/%2E/%2E%2E");
    }

    @Test
    void securityServerHeaderValueEncodesPartsThatAreOnlyDots() {
        var securityServer = SecurityServerId.Conf.create("..", ".", "..", ".");

        assertThat(DiagnosticRestRequestEncoder.securityServerHeaderValue(securityServer))
                .isEqualTo("%2E%2E/%2E/%2E%2E/%2E");
    }

    @Test
    void partsThatContainDotsAmongOtherCharactersAreUnchanged() {
        var target = ClientId.Conf.create("a..b", ".a", "b.", "a.b");

        assertThat(DiagnosticRestRequestEncoder.listMethodsPath(target))
                .isEqualTo("/r1/a..b/.a/b./a.b/listMethods");
    }

    @Test
    void listMethodsPathWithoutSubsystemGivesCleanError() {
        var target = ClientId.Conf.create("DEV", "COM", "1234");

        assertThatThrownBy(() -> DiagnosticRestRequestEncoder.listMethodsPath(target))
                .isInstanceOfSatisfying(XrdRuntimeException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo("invalid_request");
                    assertThat(e.getDetails()).doesNotContainIgnoringCase("null");
                });
    }
}
