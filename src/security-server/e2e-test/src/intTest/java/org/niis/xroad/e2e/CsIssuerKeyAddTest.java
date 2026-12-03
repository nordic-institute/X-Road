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

import com.nimbusds.jwt.SignedJWT;
import io.restassured.path.json.JsonPath;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.niis.xroad.e2e.AdminApi.AdminSession;
import org.niis.xroad.e2e.CentralServerApi.IssuerKey;
import org.niis.xroad.e2e.container.E2eEnvSetup;

import java.text.ParseException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.niis.xroad.e2e.AdminApi.addLocalClient;
import static org.niis.xroad.e2e.AdminApi.adminBaseUrl;
import static org.niis.xroad.e2e.AdminApi.awaitClientRegistered;
import static org.niis.xroad.e2e.AdminApi.awaitMemberContextAbsent;
import static org.niis.xroad.e2e.AdminApi.awaitMemberCredentialIssued;
import static org.niis.xroad.e2e.AdminApi.deleteClient;
import static org.niis.xroad.e2e.AdminApi.login;
import static org.niis.xroad.e2e.AdminApi.registerClient;
import static org.niis.xroad.e2e.AdminApi.unregisterClient;
import static org.niis.xroad.e2e.SignCertificateOps.provisionSignCertificate;
import static org.niis.xroad.e2e.container.E2eEnvSetup.composeStack;
import static org.niis.xroad.test.apitest.core.junit.Step.and;
import static org.niis.xroad.test.apitest.core.junit.Step.given;
import static org.niis.xroad.test.apitest.core.junit.Step.then;
import static org.niis.xroad.test.apitest.core.junit.Step.when;

/**
 * An issuer key added through the Central Server REST API is published in the issuer DID document and does not
 * sign: a credential issued afterwards still carries the id of the key that signed before.
 *
 * <p>The scenario reads the SIGNING key from the REST key list and the verification methods from the DID document,
 * adds a key, and expects the DID document to list the old and the new key as {@code JsonWebKey2020} with an EC
 * P-256 key. A new member is then registered on ss1, which gets a membership credential. The credential is read
 * from ss1's identity hub database, where the holder stores it as the issuer delivered it, and its JWT header
 * {@code kid} must be the SIGNING key's id. The key list must still show the old key as SIGNING and the new key as
 * PUBLISHED. The member is removed again afterwards, also when an assertion fails. Last, the Issuer Service is
 * stopped and started again, and the key list must show the same two keys and states, and the DID document the
 * same two keys; the Issuer Service is started again also when the stop fails.
 *
 * <p>The DID document is read inside {@code cs} with the advertised issuer host pinned to the loopback address; the
 * add returns only after the key is published. A key added without a usage sits in all three lists
 * {@code assertionMethod}, {@code authentication} and {@code capabilityInvocation}, so the scenario checks the new
 * key id in each of them, besides the {@code verificationMethod} entries.
 *
 * <p>The class runs once per stack. The added key stays, because the issuer has no way to remove it yet. The member
 * is registered on ss1 and removed again, but a member that is registered again on the same Security Server gets
 * its old credential request back: the request id is the same as the first time, the issuer answers with the
 * credential it already issued, and the Security Server keeps waiting for a new one. A second run on the same stack
 * would therefore stop at the credential. The class skips itself when the issuer already lists more than one key.
 * The added key does not sign, so the other scenarios are unaffected, and the class runs after
 * {@link AclParityTest} and before the classes of {@code @Order} 600.
 *
 * <p>Only the multi-container Compose environment can exec into {@code cs} and the identity hub database of ss1;
 * every other environment skips the class. A legacy ACL run never initializes the Issuer Service and skips it too.
 */
@DisplayName("CS issuer key add: the new key is published and does not sign")
@Order(590)
class CsIssuerKeyAddTest extends E2eTest {

    private static final String SS1_ENV = "ss1";
    private static final String ISSUER_PARTICIPANT_ID = "issuer";

    private static final String KEY_STATE_SIGNING = "SIGNING";
    private static final String KEY_STATE_PUBLISHED = "PUBLISHED";
    private static final String KEY_TYPE = "JsonWebKey2020";

    private static final String NEW_MEMBER_ID = "DEV:COM:2222";
    private static final String NEW_CLIENT_ID = NEW_MEMBER_ID + ":IssuerKeyAdd";
    private static final String HOLDER_CREDENTIALS_SQL = """
            SELECT id, raw_vc FROM ds_identity_hub.credential_resource
            WHERE participant_context_id = '%s' AND usage = 'Holder'""".formatted(NEW_MEMBER_ID);
    private static final List<String> VERIFICATION_RELATIONSHIPS =
            List.of("assertionMethod", "authentication", "capabilityInvocation");

    private static final Duration CREDENTIAL_ROW_TIMEOUT = Duration.ofMinutes(2);
    private static final Duration ISSUER_RESTART_TIMEOUT = Duration.ofMinutes(2);
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(2);
    private static final Duration MEMBER_REMOVAL_TIMEOUT = Duration.ofMinutes(3);

    @Test
    @DisplayName("After a key add the DID document lists both keys and a new credential keeps the signing key's id")
    void addedKeyIsPublishedAndDoesNotSign(E2eEnvironment env) {
        Assumptions.assumeFalse(AclParityProperties.isLegacyRun(), "a legacy run never initializes the Issuer Service");
        var stack = composeStack(env);
        given("the environment is initialized", () -> assertThat(env.isInitialized()).isTrue());

        var csBaseUrl = CentralServerApi.baseUrl(env);
        var ss1BaseUrl = adminBaseUrl(env, SS1_ENV);
        var csSession = given("an admin session is established on the Central Server", () -> login(csBaseUrl));
        var ss1Session = given("an admin session is established on ss1", () -> login(ss1BaseUrl));
        Assumptions.assumeTrue(CentralServerApi.listIssuerKeys(csBaseUrl, csSession, ISSUER_PARTICIPANT_ID).size() <= 1,
                "the issuer already lists more than one key: the class runs once per stack");

        var signingKeyId = given("the issuer has one SIGNING key, which the DID document publishes", () -> {
            var signingKeyIds = CentralServerApi.listIssuerKeys(csBaseUrl, csSession, ISSUER_PARTICIPANT_ID).stream()
                    .filter(key -> KEY_STATE_SIGNING.equals(key.state()))
                    .map(IssuerKey::keyId)
                    .toList();
            assertThat(signingKeyIds).as("SIGNING issuer keys").hasSize(1);
            assertThat(verificationMethods(didDocument(stack))).as("DID document keys before the add")
                    .extracting(method -> method.get("id"))
                    .containsExactly(signingKeyIds.getFirst());
            return signingKeyIds.getFirst();
        });
        var keyStoreId = and("the Central Server offers a key store", () -> {
            var keyStoreIds = CentralServerApi.listKeyStoreIds(csBaseUrl, csSession);
            assertThat(keyStoreIds).as("key stores").isNotEmpty();
            return keyStoreIds.getFirst();
        });

        var newKey = when("a Security Officer adds a key to the issuer", () ->
                CentralServerApi.addIssuerKey(csBaseUrl, csSession, ISSUER_PARTICIPANT_ID, keyStoreId));
        then("the new key is PUBLISHED and is not the signing key", () -> {
            assertThat(newKey.state()).as("state of the new key").isEqualTo(KEY_STATE_PUBLISHED);
            assertThat(newKey.keyId()).as("id of the new key").isNotEqualTo(signingKeyId).endsWith("#key-2");
        });
        then("the DID document lists both keys as JsonWebKey2020 with different EC P-256 keys and the new key in "
                + "every verification relationship", () -> assertDidDocumentKeys(stack, signingKeyId, newKey.keyId()));

        var credentialKeyId = when("a new member is registered on ss1 and its membership credential is issued", () ->
                issueMembershipCredential(stack, csBaseUrl, csSession, ss1BaseUrl, ss1Session));
        then("the new credential carries the id of the key that signed before the add", () ->
                assertThat(credentialKeyId).as("kid of the credential issued after the add").isEqualTo(signingKeyId));
        and("the key list shows the old key as SIGNING and the new key as PUBLISHED", () ->
                assertIssuerKeys(csBaseUrl, csSession, signingKeyId, newKey.keyId()));

        try {
            when("the Issuer Service is stopped", stack::stopIssuerService);
        } finally {
            when("the Issuer Service is started again", stack::startIssuerService);
        }
        then("the key list still shows the old key as SIGNING and the new key as PUBLISHED, and the DID document"
                + " still lists both keys", () ->
                awaitKeysAfterRestart(stack, csBaseUrl, csSession, signingKeyId, newKey.keyId()));
    }

    private static void assertIssuerKeys(String csBaseUrl, AdminSession cs, String signingKeyId, String newKeyId) {
        assertThat(CentralServerApi.listIssuerKeys(csBaseUrl, cs, ISSUER_PARTICIPANT_ID)).as("issuer keys")
                .containsExactlyInAnyOrder(new IssuerKey(signingKeyId, KEY_STATE_SIGNING),
                        new IssuerKey(newKeyId, KEY_STATE_PUBLISHED));
    }

    private static void awaitKeysAfterRestart(E2eEnvSetup stack, String csBaseUrl, AdminSession cs,
                                              String signingKeyId, String newKeyId) {
        Awaitility.await()
                .alias("the key list and the DID document answer with both keys after the Issuer Service restart")
                .atMost(ISSUER_RESTART_TIMEOUT)
                .pollInterval(POLL_INTERVAL)
                .ignoreExceptions()
                .untilAsserted(() -> {
                    assertIssuerKeys(csBaseUrl, cs, signingKeyId, newKeyId);
                    assertDidDocumentKeys(stack, signingKeyId, newKeyId);
                });
    }

    private static void assertDidDocumentKeys(E2eEnvSetup stack, String signingKeyId, String newKeyId) {
        var didDocument = didDocument(stack);
        var methods = verificationMethods(didDocument);
        assertThat(methods).as("verification methods").extracting(method -> method.get("id"))
                .containsExactlyInAnyOrder(signingKeyId, newKeyId);
        var signingCoordinates = ecP256Coordinates(methodWithId(methods, signingKeyId));
        var newCoordinates = ecP256Coordinates(methodWithId(methods, newKeyId));
        assertThat(newCoordinates).as("x and y of the new key differ from x and y of the signing key")
                .isNotEqualTo(signingCoordinates);
        VERIFICATION_RELATIONSHIPS.forEach(relationship ->
                assertThat(didDocument.getList(relationship, String.class)).as(relationship).contains(newKeyId));
    }

    private static Map<String, Object> methodWithId(List<Map<String, Object>> methods, String keyId) {
        return methods.stream().filter(method -> keyId.equals(method.get("id"))).findFirst().orElseThrow();
    }

    private static Map<String, Object> ecP256Coordinates(Map<String, Object> method) {
        var id = method.get("id");
        assertThat(method.get("type")).as("type of %s", id).isEqualTo(KEY_TYPE);
        if (!(method.get("publicKeyJwk") instanceof Map<?, ?> jwk)) {
            return fail("verification method %s has no public key JWK", id);
        }
        assertThat(jwk.get("kty")).as("kty of %s", id).isEqualTo("EC");
        assertThat(jwk.get("crv")).as("crv of %s", id).isEqualTo("P-256");
        assertThat(jwk.containsKey("d")).as("public key of %s holds a private part", id).isFalse();
        assertThat(jwk.get("x")).as("x of %s", id).isNotNull();
        assertThat(jwk.get("y")).as("y of %s", id).isNotNull();
        return Map.of("x", jwk.get("x"), "y", jwk.get("y"));
    }

    private static JsonPath didDocument(E2eEnvSetup stack) {
        var result = stack.fetchIssuerDidDocument();
        assertThat(result.getStdout()).as("DID document body, curl stderr: %s", result.getStderr()).isNotBlank();
        return JsonPath.from(result.getStdout());
    }

    private static List<Map<String, Object>> verificationMethods(JsonPath didDocument) {
        List<Map<String, Object>> methods = didDocument.getList("verificationMethod");
        assertThat(methods).as("verificationMethod entries of the DID document").isNotNull();
        return methods;
    }

    /**
     * Registers the member on ss1, waits for its membership credential, returns the {@code kid} of the credential
     * issued for it and removes the member again. The removal also runs when the registration or an assertion
     * fails; its own failure is then attached to the original one.
     */
    private static String issueMembershipCredential(E2eEnvSetup stack, String csBaseUrl, AdminSession cs,
                                                    String ss1BaseUrl, AdminSession ss1) {
        var knownCredentialIds = holderCredentials(stack).keySet();
        try (var _ = new RegisteredMember(ss1BaseUrl, ss1)) {
            addLocalClient(ss1BaseUrl, ss1, NEW_CLIENT_ID);
            provisionSignCertificate(stack, SS1_ENV, ss1, NEW_MEMBER_ID);
            registerClient(ss1BaseUrl, ss1, NEW_CLIENT_ID);
            awaitClientRegistered(ss1BaseUrl, ss1, csBaseUrl, cs, NEW_CLIENT_ID);
            awaitMemberCredentialIssued(ss1BaseUrl, ss1, NEW_MEMBER_ID);
            return jwtKeyId(awaitNewCredential(stack, knownCredentialIds));
        }
    }

    /** The new member on ss1; closing it removes the member again. */
    private record RegisteredMember(String ss1BaseUrl, AdminSession ss1) implements AutoCloseable {

        @Override
        public void close() {
            removeMember(ss1BaseUrl, ss1);
        }
    }

    private static void removeMember(String ss1BaseUrl, AdminSession ss1) {
        unregisterClient(ss1BaseUrl, ss1, NEW_CLIENT_ID);
        deleteClient(ss1BaseUrl, ss1, NEW_CLIENT_ID);
        awaitMemberContextAbsent(ss1BaseUrl, ss1, NEW_MEMBER_ID, MEMBER_REMOVAL_TIMEOUT);
    }

    private static String awaitNewCredential(E2eEnvSetup stack, Set<String> knownCredentialIds) {
        return Awaitility.await()
                .alias("a new holder credential of %s in the identity hub database of ss1".formatted(NEW_MEMBER_ID))
                .atMost(CREDENTIAL_ROW_TIMEOUT)
                .pollInterval(POLL_INTERVAL)
                .ignoreExceptions()
                .until(() -> holderCredentials(stack).entrySet().stream()
                                .filter(credential -> !knownCredentialIds.contains(credential.getKey()))
                                .map(Map.Entry::getValue)
                                .findFirst(),
                        credential -> credential.isPresent())
                .orElseThrow();
    }

    /** The holder credentials of the new member by credential id, with the credential as the issuer delivered it. */
    private static Map<String, String> holderCredentials(E2eEnvSetup stack) {
        return stack.execIdentityHubSql(SS1_ENV, HOLDER_CREDENTIALS_SQL).lines()
                .filter(line -> !line.isBlank())
                .map(line -> line.trim().split("\\|", 2))
                .collect(Collectors.toMap(columns -> columns[0], columns -> columns[1]));
    }

    private static String jwtKeyId(String jwt) {
        try {
            return SignedJWT.parse(jwt).getHeader().getKeyID();
        } catch (ParseException e) {
            return fail("the membership credential is not a JWT", e);
        }
    }
}
