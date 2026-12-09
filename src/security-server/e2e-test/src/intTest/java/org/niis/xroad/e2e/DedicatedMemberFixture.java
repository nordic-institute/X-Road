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
package org.niis.xroad.e2e;

import ee.ria.xroad.common.identifier.ClientId;

import lombok.experimental.UtilityClass;
import org.niis.xroad.ds.identity.ParticipantIdentifierScheme;
import org.niis.xroad.e2e.AdminApi.AdminSession;

import static org.niis.xroad.e2e.AdminApi.addLocalClient;
import static org.niis.xroad.e2e.AdminApi.awaitClientRegistered;
import static org.niis.xroad.e2e.AdminApi.awaitMemberCredentialIssued;
import static org.niis.xroad.e2e.AdminApi.registerClient;
import static org.niis.xroad.e2e.SignCertificateOps.provisionSignCertificate;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * Registers a dedicated member — new to the run, a local client on ss0 carried through sign-certificate
 * provisioning, Central Server registration and membership-credential issuance — for scenarios that need a
 * member of their own rather than one an earlier class in the suite depends on.
 */
@UtilityClass
class DedicatedMemberFixture {

    /**
     * Adds {@code clientId} ({@code INSTANCE:CLASS:CODE:SUBSYSTEM}) as a local client on ss0, provisions a
     * CA-signed sign certificate for {@code memberId} ({@code INSTANCE:CLASS:CODE}), submits its registration
     * to the Central Server and waits until ss0 reports the client REGISTERED and the member's participant
     * context carries an ISSUED membership credential. Returns {@code clientId}.
     */
    static String registerDedicatedMember(E2eEnvironment env, String ss0BaseUrl, AdminSession ss0Session,
                                          String csBaseUrl, AdminSession csSession, String clientId, String memberId) {
        var registeredClientId = when("a dedicated member's only client is added to ss0 as a local client", () ->
                addLocalClient(ss0BaseUrl, ss0Session, clientId));

        and("a CA-signed sign certificate for the member is provisioned on ss0's token", () ->
                provisionSignCertificate(env, ss0Session, memberId));

        and("its registration is submitted from ss0 to the Central Server", () ->
                registerClient(ss0BaseUrl, ss0Session, registeredClientId));

        then("the Central Server approves the pending request and ss0 reports the client as REGISTERED", () ->
                awaitClientRegistered(ss0BaseUrl, ss0Session, csBaseUrl, csSession, registeredClientId));

        then("the member's participant context and membership credential are provisioned", () ->
                awaitMemberCredentialIssued(ss0BaseUrl, ss0Session, memberCtxId(memberId)));

        return registeredClientId;
    }

    /**
     * Derives {@code memberId}'s ({@code INSTANCE:CLASS:CODE}) participant context id the way the
     * provisioning worker does, so a member code that needs percent-encoding still matches the
     * provisioning status entry instead of never being found.
     */
    private static String memberCtxId(String memberId) {
        var parts = memberId.split(":", -1);
        return ParticipantIdentifierScheme.memberCtxId(ClientId.Conf.create(parts[0], parts[1], parts[2]));
    }
}
