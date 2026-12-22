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
package org.niis.xroad.signer.test;

import ee.ria.xroad.common.crypto.identifier.KeyAlgorithm;

import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.niis.xroad.common.properties.NodeProperties.NodeType;
import org.niis.xroad.signer.api.dto.CertificateInfo;
import org.niis.xroad.signer.api.dto.KeyInfo;
import org.niis.xroad.test.apitest.core.junit.Step;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static ee.ria.xroad.common.crypto.Digests.calculateDigest;
import static ee.ria.xroad.common.crypto.identifier.DigestAlgorithm.SHA256;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.niis.xroad.common.properties.NodeProperties.NodeType.PRIMARY;
import static org.niis.xroad.common.properties.NodeProperties.NodeType.SECONDARY;
import static org.niis.xroad.signer.test.container.SignerIntTestContainerSetup.SIGNER;

/**
 * 0400 - Signer: Secondary node tests. Verifies the secondary node's read-only access-control contract,
 * cross-node key propagation via {@code refreshModules}, and that a secondary node never changes the HSM
 * device: key deletion, key generation and deletion of a token-only certificate are refused with
 * {@code signer.access_denied} and leave the device objects untouched. One scenario inserts a key directly
 * on the HSM device (bypassing the signer's own generate-key RPC) to prove the module scanner still picks it
 * up and syncs it to the secondary node. While such a key has no database row, the secondary node skips
 * saving it: login to the token still succeeds, the known keys sign, and the key stays out of the secondary
 * node's key listing and of the database until the primary node saves it. The same holds for correcting a
 * key's label in the database: the secondary node skips it and still lists the key's token-only
 * certificate. The certificate refusal case first deletes all HSM keys.
 */
@Order(400)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SuppressWarnings("java:S1192")
class SignerSecondaryNodeIntTest extends AbstractSignerIntTest {

    private static final String TOKEN_SOFT_000 = "soft-token-000";
    private static final String TOKEN_HSM_0 = "xrd-softhsm-0";
    private static final String AUTOLOGIN_PIN = "4321";
    private static final String HSM_PIN = "1234";
    private static final String HSM_MODULE = "/usr/lib/softhsm/libsofthsm2.so";
    private static final String HSM_TOKEN_LABEL = "x-road-softhsm2";
    private static final String OUT_OF_BAND_KEY_ID = "2468";
    private static final String DRIFT_KEY_LABEL = "key-test-secondary-hsm-drift";
    private static final String DRIFTED_LABEL = "label-differing-from-device";
    private static final int OBJECTS_OF_GENERATED_KEY = 2;
    private static final int OBJECTS_OF_KEY_WITH_CERTIFICATE = 3;
    private static final Pattern HSM_OBJECT_HEADER = Pattern.compile("Object;");

    private String keyId;
    private String certId;
    private long objectsBefore;
    private Set<String> keysBefore;
    private String labelBefore;
    private String publicKeyBefore;

    @BeforeEach
    void backgroundSetup() {
        Step.given("tokens are listed", this::listTokens);
        Step.and("tokens are listed on secondary node", () -> client(SECONDARY).getTokens());
    }

    @Test
    @Order(1)
    @DisplayName("Write operations are not allowed on secondary node")
    void writeOperationsAreNotAllowedOnSecondaryNode() {
        Step.given("Init software token on secondary node not allowed",
                () -> assertAccessDenied(() -> client(SECONDARY).initSoftwareToken(HSM_PIN.toCharArray())));
        Step.and("Set token friendly name on secondary node not allowed",
                () -> assertAccessDenied(() -> client(SECONDARY).setTokenFriendlyName("0", "name")));
        Step.and("Delete token on secondary node not allowed",
                () -> assertAccessDenied(() -> client(SECONDARY).deleteToken("0")));
    }

    @Test
    @Order(2)
    @DisplayName("Activate token on secondary node")
    void activateTokenOnSecondaryNode() {
        Step.when("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_SOFT_000, AUTOLOGIN_PIN),
                () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_SOFT_000), AUTOLOGIN_PIN.toCharArray()));
        Step.then("token '%s' is active on secondary node".formatted(TOKEN_SOFT_000),
                () -> assertThat(tokenInfoByFriendlyName(TOKEN_SOFT_000, SECONDARY).isActive()).isTrue());
        Step.and("Update token pin on secondary node not allowed", () -> assertAccessDenied(
                () -> client(SECONDARY).updateTokenPin("0", AUTOLOGIN_PIN.toCharArray(), "pin".toCharArray())));
        Step.and("Generate new key on secondary node not allowed",
                () -> assertAccessDenied(() -> client(SECONDARY).generateKey("0", "key-label", KeyAlgorithm.RSA)));
    }

    @Test
    @Order(3)
    @DisplayName("Signing data on secondary node")
    void signingDataOnSecondaryNode() {
        Step.given("new RSA key 'key-test-secondary-1' generated for token '%s'".formatted(TOKEN_SOFT_000),
                () -> generateKey(TOKEN_SOFT_000, "key-test-secondary-1", KeyAlgorithm.RSA));
        Step.and("new EC key 'key-test-secondary-2' generated for token '%s'".formatted(TOKEN_SOFT_000),
                () -> generateKey(TOKEN_SOFT_000, "key-test-secondary-2", KeyAlgorithm.EC));
        Step.and("new RSA key 'key-test-secondary-3' generated for token '%s'".formatted(TOKEN_HSM_0),
                () -> generateKey(TOKEN_HSM_0, "key-test-secondary-3", KeyAlgorithm.RSA));
        Step.and("new EC key 'key-test-secondary-4' generated for token '%s'".formatted(TOKEN_HSM_0),
                () -> generateKey(TOKEN_HSM_0, "key-test-secondary-4", KeyAlgorithm.EC));
        Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
        Step.when("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_HSM_0, HSM_PIN),
                () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_HSM_0), HSM_PIN.toCharArray()));
        Step.and("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_SOFT_000, AUTOLOGIN_PIN),
                () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_SOFT_000), AUTOLOGIN_PIN.toCharArray()));
        Step.then("digest can be signed using key 'key-test-secondary-1' from token '%s' on secondary node".formatted(TOKEN_SOFT_000),
                () -> assertCanSignOnSecondary(TOKEN_SOFT_000, "key-test-secondary-1"));
        Step.and("digest can be signed using key 'key-test-secondary-2' from token '%s' on secondary node".formatted(TOKEN_SOFT_000),
                () -> assertCanSignOnSecondary(TOKEN_SOFT_000, "key-test-secondary-2"));
        Step.and("digest can be signed using key 'key-test-secondary-3' from token '%s' on secondary node".formatted(TOKEN_HSM_0),
                () -> assertCanSignOnSecondary(TOKEN_HSM_0, "key-test-secondary-3"));
        Step.and("digest can be signed using key 'key-test-secondary-4' from token '%s' on secondary node".formatted(TOKEN_HSM_0),
                () -> assertCanSignOnSecondary(TOKEN_HSM_0, "key-test-secondary-4"));
    }

    @Test
    @Order(4)
    @DisplayName("Deleting an HSM key from the device on secondary node is refused and the device is unchanged")
    void deleteHsmKeyOnSecondaryNodeIsRefused() {
        Step.given("primary node is refreshed", () -> client(PRIMARY).refreshModules());
        Step.and("keys known to primary node are recorded", () -> keysBefore = keyIds());
        try {
            Step.when("new RSA key 'key-test-secondary-hsm-delete' generated for token '%s' on primary node".formatted(TOKEN_HSM_0),
                    () -> keyId = generateKey(TOKEN_HSM_0, "key-test-secondary-hsm-delete", KeyAlgorithm.RSA));
            Step.and("primary node is refreshed", () -> client(PRIMARY).refreshModules());
            Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
            Step.and("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_HSM_0, HSM_PIN),
                    () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_HSM_0), HSM_PIN.toCharArray()));
            Step.and("objects of the key on the device are recorded", () -> {
                objectsBefore = countHsmObjectsWithId(keyId);
                assertThat(objectsBefore).isEqualTo(OBJECTS_OF_GENERATED_KEY);
            });
            Step.when("key is deleted from the device on secondary node",
                    () -> assertAccessDenied(() -> client(SECONDARY).deleteKey(keyId, true)));
            Step.then("objects of the key are still on the device",
                    () -> assertThat(countHsmObjectsWithId(keyId)).isEqualTo(objectsBefore));
            Step.and("primary node can still sign with the key",
                    () -> assertCanSign(PRIMARY, TOKEN_HSM_0, "key-test-secondary-hsm-delete"));
            Step.and("primary node deletes the key from the device", () -> client(PRIMARY).deleteKey(keyId, true));
            Step.and("objects of the key are gone from the device", () -> assertThat(countHsmObjectsWithId(keyId)).isZero());
        } finally {
            Step.and("keys added meanwhile are removed by primary node", () -> deleteKeysOtherThan(keysBefore));
        }
    }

    @Test
    @Order(5)
    @DisplayName("Generating an HSM key on secondary node is refused and the device is unchanged")
    void generateHsmKeyOnSecondaryNodeIsRefused() {
        Step.given("primary node is refreshed", () -> client(PRIMARY).refreshModules());
        Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
        Step.and("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_HSM_0, HSM_PIN),
                () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_HSM_0), HSM_PIN.toCharArray()));
        Step.and("keys known to primary node are recorded", () -> keysBefore = keyIds());
        Step.and("objects on the device are recorded", () -> {
            objectsBefore = countHsmObjects();
            assertThat(objectsBefore).isPositive();
        });
        try {
            Step.when("new RSA key is generated for token '%s' on secondary node".formatted(TOKEN_HSM_0),
                    () -> assertAccessDenied(() -> client(SECONDARY).generateKey(tokenIdByFriendlyName(TOKEN_HSM_0),
                            "key-test-secondary-hsm-generate", KeyAlgorithm.RSA)));
            Step.then("no object was added to the device", () -> assertThat(countHsmObjects()).isEqualTo(objectsBefore));
        } finally {
            Step.and("keys added to the device meanwhile are removed by primary node", () -> deleteKeysOtherThan(keysBefore));
        }
    }

    @Test
    @Order(6)
    @DisplayName("Loading token with transient certificate from HSM")
    void loadingTokenWithTransientCertificateFromHsm() {
        Step.given("all keys are deleted from token '%s'".formatted(TOKEN_HSM_0), this::deleteAllHsmKeys);
        Step.and("token '%s' has 0 key on primary node".formatted(TOKEN_HSM_0), () -> assertKeyCount(PRIMARY, 0));
        Step.and("primary node is refreshed", () -> client(PRIMARY).refreshModules());
        Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
        Step.when("new key with id '1357' and certificate magically appears on HSM", () -> newKeyAppearsOnHsm("1357"));
        Step.and("primary node is refreshed", () -> client(PRIMARY).refreshModules());
        Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
        Step.then("token '%s' has 1 key on secondary node".formatted(TOKEN_HSM_0), () -> assertKeyCount(SECONDARY, 1));
        Step.and("token '%s' token is not saved to configuration on primary node".formatted(TOKEN_HSM_0),
                () -> assertThat(tokenInfoByFriendlyName(TOKEN_HSM_0, PRIMARY).isSavedToConfiguration()).isFalse());
        Step.and("token '%s' token is not saved to configuration on secondary node".formatted(TOKEN_HSM_0),
                () -> assertThat(tokenInfoByFriendlyName(TOKEN_HSM_0, SECONDARY).isSavedToConfiguration()).isFalse());
    }

    @Test
    @Order(7)
    @DisplayName("Deleting a token-only HSM certificate on secondary node is refused and the device is unchanged")
    void deleteTokenOnlyHsmCertificateOnSecondaryNodeIsRefused() {
        Step.given("primary node is refreshed", () -> client(PRIMARY).refreshModules());
        Step.and("all keys are deleted from token '%s'".formatted(TOKEN_HSM_0), this::deleteAllHsmKeys);
        Step.and("new RSA key 'key-test-secondary-hsm-cert' generated for token '%s' on primary node".formatted(TOKEN_HSM_0),
                () -> keyId = generateKey(TOKEN_HSM_0, "key-test-secondary-hsm-cert", KeyAlgorithm.RSA));
        try {
            Step.and("primary node is refreshed", () -> client(PRIMARY).refreshModules());
            Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
            Step.and("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_HSM_0, HSM_PIN),
                    () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_HSM_0), HSM_PIN.toCharArray()));
            Step.when("certificate of the key magically appears on HSM", () -> certificateAppearsOnHsm(keyId));
            Step.and("primary node is refreshed", () -> client(PRIMARY).refreshModules());
            Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
            Step.then("certificate of the key is not saved to configuration on secondary node", () -> {
                var cert = firstCertificate("key-test-secondary-hsm-cert", SECONDARY);
                assertThat(cert.isSavedToConfiguration()).isFalse();
                certId = cert.getId();
            });
            Step.and("objects of the key on the device are recorded", () -> {
                objectsBefore = countHsmObjectsWithId(keyId);
                assertThat(objectsBefore).isEqualTo(OBJECTS_OF_KEY_WITH_CERTIFICATE);
            });
            Step.when("certificate is deleted on secondary node",
                    () -> assertAccessDenied(() -> client(SECONDARY).deleteCert(certId)));
            Step.then("certificate object is still on the device",
                    () -> assertThat(countHsmObjectsWithId(keyId)).isEqualTo(objectsBefore));
            Step.when("primary node deletes the certificate",
                    () -> client(PRIMARY).deleteCert(firstCertificate("key-test-secondary-hsm-cert", PRIMARY).getId()));
            Step.then("certificate object is gone from the device",
                    () -> assertThat(countHsmObjectsWithId(keyId)).isEqualTo(objectsBefore - 1));
            Step.and("primary node deletes the key from the device", () -> client(PRIMARY).deleteKey(keyId, true));
            Step.and("objects of the key are gone from the device", () -> assertThat(countHsmObjectsWithId(keyId)).isZero());
        } finally {
            Step.and("all keys are deleted from token '%s' by primary node".formatted(TOKEN_HSM_0), this::deleteAllHsmKeys);
        }
    }

    @Test
    @Order(8)
    @DisplayName("Secondary node skips saving an HSM key that has no database row")
    void secondaryNodeSkipsSavingHsmKeyWithoutDatabaseRow() {
        Step.given("new RSA key 'key-test-secondary-hsm-known' generated for token '%s' on primary node".formatted(TOKEN_HSM_0),
                () -> keyId = generateKey(TOKEN_HSM_0, "key-test-secondary-hsm-known", KeyAlgorithm.RSA));
        Step.and("primary node is refreshed", () -> client(PRIMARY).refreshModules());
        Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
        Step.when("new key with id '%s' and certificate magically appears on HSM".formatted(OUT_OF_BAND_KEY_ID),
                () -> newKeyAppearsOnHsm(OUT_OF_BAND_KEY_ID));
        Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
        Step.and("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_HSM_0, HSM_PIN),
                () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_HSM_0), HSM_PIN.toCharArray()));
        Step.then("digest can be signed using key 'key-test-secondary-hsm-known' from token '%s' on secondary node".formatted(TOKEN_HSM_0),
                () -> assertCanSignOnSecondary(TOKEN_HSM_0, "key-test-secondary-hsm-known"));
        Step.and("token '%s' has 1 key on secondary node".formatted(TOKEN_HSM_0), () -> assertKeyCount(SECONDARY, 1));
        Step.and("the key with id '%s' is not saved to the database".formatted(OUT_OF_BAND_KEY_ID),
                () -> assertThat(signerKeyRows(OUT_OF_BAND_KEY_ID)).isZero());
    }

    @Test
    @Order(9)
    @DisplayName("Secondary node lists the HSM key after the primary node has saved it")
    void secondaryNodeListsHsmKeyAfterPrimarySavedIt() {
        try {
            Step.given("primary node is refreshed", () -> client(PRIMARY).refreshModules());
            Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
            Step.then("token '%s' has 2 keys on secondary node".formatted(TOKEN_HSM_0), () -> assertKeyCount(SECONDARY, 2));
            Step.and("the key with id '%s' is saved to the database".formatted(OUT_OF_BAND_KEY_ID),
                    () -> assertThat(signerKeyRows(OUT_OF_BAND_KEY_ID)).isEqualTo(1));
        } finally {
            Step.and("all keys are removed by primary node", () -> deleteKeysOtherThan(Set.of()));
        }
    }

    @Test
    @Order(10)
    @DisplayName("Secondary node discovers a transient certificate of a key whose database label differs from the device")
    void secondaryNodeDiscoversCertificateOfKeyWithDriftedDatabaseLabel() {
        Step.given("new RSA key '%s' generated for token '%s' on primary node".formatted(DRIFT_KEY_LABEL, TOKEN_HSM_0),
                () -> keyId = generateKey(TOKEN_HSM_0, DRIFT_KEY_LABEL, KeyAlgorithm.RSA));
        Step.and("primary node is refreshed", () -> client(PRIMARY).refreshModules());
        Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
        Step.and("token '%s' is logged in with pin '%s' on secondary node".formatted(TOKEN_HSM_0, HSM_PIN),
                () -> client(SECONDARY).activateToken(tokenIdByFriendlyName(TOKEN_HSM_0), HSM_PIN.toCharArray()));
        Step.and("label and public key of the key in the database are recorded", () -> {
            labelBefore = signerKeyColumn("label", keyId);
            publicKeyBefore = signerKeyColumn("public_key", keyId);
        });
        try {
            Step.when("label of the key in the database differs from the device",
                    () -> updateSignerKey(keyId, DRIFTED_LABEL, publicKeyBefore));
            Step.and("secondary node sync is forced to load the changed database values", () -> client(SECONDARY).refreshModules());
            Step.and("secondary node lists the key with the changed label",
                    () -> assertThat(findKeyInToken(TOKEN_HSM_0, DRIFT_KEY_LABEL, SECONDARY).getLabel()).isEqualTo(DRIFTED_LABEL));
            Step.and("certificate of the key magically appears on HSM", () -> certificateAppearsOnHsm(keyId));
            Step.and("secondary node sync is forced", () -> client(SECONDARY).refreshModules());
            Step.then("certificate of the key is listed on secondary node and is not saved to configuration", () -> {
                var cert = firstCertificate(DRIFT_KEY_LABEL, SECONDARY);
                assertThat(cert.isSavedToConfiguration()).isFalse();
            });
        } finally {
            Step.and("label and public key of the key in the database are restored",
                    () -> updateSignerKey(keyId, labelBefore, publicKeyBefore));
            Step.and("all keys are deleted from token '%s' by primary node".formatted(TOKEN_HSM_0), this::deleteAllHsmKeys);
        }
    }

    private String signerKeyColumn(String column, String externalId) {
        return containerSetup.queryDatabase("SELECT %s FROM signer_keys WHERE external_id = '%s'".formatted(column, externalId));
    }

    private void updateSignerKey(String externalId, String label, String publicKey) {
        var result = containerSetup.queryDatabase(
                "UPDATE signer_keys SET label = NULLIF('%s', ''), public_key = NULLIF('%s', '') WHERE external_id = '%s'"
                        .formatted(label, publicKey, externalId));
        assertThat(result).isEqualTo("UPDATE 1");
    }

    private long signerKeyRows(String externalId) {
        return Long.parseLong(containerSetup.queryDatabase("SELECT count(*) FROM signer_keys WHERE external_id = '%s'"
                .formatted(externalId)));
    }

    private String generateKey(String tokenFriendlyName, String keyLabel, KeyAlgorithm algorithm) {
        var keyInfo = client().generateKey(tokenIdByFriendlyName(tokenFriendlyName), keyLabel, algorithm);
        client().setKeyFriendlyName(keyInfo.getId(), keyLabel);
        return keyInfo.getId();
    }

    private void assertCanSignOnSecondary(String tokenFriendlyName, String keyName) {
        assertCanSign(SECONDARY, tokenFriendlyName, keyName);
    }

    @SneakyThrows
    private void assertCanSign(NodeType nodeType, String tokenFriendlyName, String keyName) {
        var key = findKeyInToken(tokenFriendlyName, keyName, nodeType);
        var digest = "%s-%d".formatted(UUID.randomUUID(), System.currentTimeMillis());
        byte[] bytes = signClient(nodeType).sign(key.getId(), signAlgorithmFor(key),
                calculateDigest(SHA256, digest.getBytes(StandardCharsets.UTF_8)));
        assertThat(bytes).isNotEmpty();
    }

    private CertificateInfo firstCertificate(String keyName, NodeType nodeType) {
        var certs = findKeyInToken(TOKEN_HSM_0, keyName, nodeType).getCerts();
        assertThat(certs).as("certificates of key '%s' on %s node", keyName, nodeType).isNotEmpty();
        return certs.getFirst();
    }

    private String execInSigner(String... command) {
        var result = containerSetup.execInContainer(SIGNER, command);
        assertThat(result.getExitCode()).as("%s failed: %s", command[0], result.getStderr()).isZero();
        return result.getStdout();
    }

    private String listHsmObjects() {
        return execInSigner("pkcs11-tool", "--module", HSM_MODULE, "--token", HSM_TOKEN_LABEL, "--login", "--pin", HSM_PIN,
                "--list-objects");
    }

    private long countHsmObjects() {
        return HSM_OBJECT_HEADER.matcher(listHsmObjects()).results().count();
    }

    private long countHsmObjectsWithId(String hsmId) {
        var objectId = Pattern.compile("^\\s*ID:\\s+" + Pattern.quote(hsmId) + "\\s*$", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
        return objectId.matcher(listHsmObjects()).results().count();
    }

    private void deleteAllHsmKeys() {
        keyIds().forEach(id -> client(PRIMARY).deleteKey(id, true));
    }

    private Set<String> keyIds() {
        return tokenInfoByFriendlyName(TOKEN_HSM_0, PRIMARY).getKeyInfo().stream()
                .map(KeyInfo::getId)
                .collect(Collectors.toSet());
    }

    private void deleteKeysOtherThan(Set<String> keepKeyIds) {
        client(PRIMARY).refreshModules();
        keyIds().stream()
                .filter(id -> !keepKeyIds.contains(id))
                .forEach(id -> client(PRIMARY).deleteKey(id, countHsmObjectsWithId(id) > 0));
    }

    private void assertKeyCount(NodeType nodeType, int count) {
        var tokenInfo = client(nodeType).getTokens().stream()
                .filter(t -> TOKEN_HSM_0.equals(t.getFriendlyName()))
                .findFirst()
                .orElseGet(() -> fail("Token '%s' not found on %s node".formatted(TOKEN_HSM_0, nodeType)));
        assertThat(tokenInfo.getKeyInfo()).hasSize(count);
    }

    private void certificateAppearsOnHsm(String hsmId) {
        execInSigner("/add-cert-into-hsm.sh", hsmId);
    }

    private void newKeyAppearsOnHsm(String hsmId) {
        execInSigner("/add-key-into-hsm.sh", hsmId);
    }
}
