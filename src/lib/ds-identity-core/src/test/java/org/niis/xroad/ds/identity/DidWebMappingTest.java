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
package org.niis.xroad.ds.identity;

import ee.ria.xroad.common.identifier.ClientId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DidWebMappingTest {

    private static final String SS_DID = "did:web:ss0.example.org%3A7183";
    private static final String MEMBER_DID = SS_DID + ":v1:DEV:COM:222";
    private static final String AUTHORITY = "ss0.example.org:7183";
    private static final String MEMBER_PATH = "/v1/DEV/COM/222";

    @Test
    void shouldMapHostOnlyDidToWellKnownLocation() {
        assertThat(DidWebMapping.documentUrl("did:web:ss0.example.org", true))
                .isEqualTo("https://ss0.example.org/.well-known/did.json");
    }

    @Test
    void shouldUnescapeOnlyThePortSeparator() {
        assertThat(DidWebMapping.documentUrl(MEMBER_DID, true))
                .isEqualTo("https://ss0.example.org:7183/v1/DEV/COM/222/did.json");
    }

    @Test
    void shouldUnescapeIpv6HostBracketsAndColons() {
        assertThat(DidWebMapping.documentUrl("did:web:%5B2001%3Adb8%3A%3A8%5D%3A7183:v1:DEV:COM:222", true))
                .isEqualTo("https://[2001:db8::8]:7183/v1/DEV/COM/222/did.json");
    }

    @Test
    void shouldUsePlainHttpWhenHttpsIsOff() {
        assertThat(DidWebMapping.documentUrl(SS_DID, false))
                .isEqualTo("http://ss0.example.org:7183/.well-known/did.json");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"',
            value = {"' | %27", "( | %28", ") | %29", "+ | %2B", ", | %2C", "= | %3D", "? | %3F"})
    void shouldKeepTheEscapeOfEveryAllowedSpecialCharacterInTheUrl(String character, String escape) {
        var did = ParticipantIdentifierScheme.memberDid(ClientId.Conf.create("DEV", "COM", "22" + character + "2"),
                AUTHORITY).toString();

        assertThat(did).endsWith(":22" + escape + "2");
        assertThat(DidWebMapping.documentUrl(did, true))
                .isEqualTo("https://ss0.example.org:7183/v1/DEV/COM/22" + escape + "2/did.json");
    }

    @Test
    void shouldKeepEscapedNonAsciiBytes() {
        assertThat(DidWebMapping.documentUrl(SS_DID + ":v1:DEV:COM:%C3%A4", true))
                .endsWith("/v1/DEV/COM/%C3%A4/did.json");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "did:key:z6MkhaXgBZDvotDkL5257faiztiGiC2QtKLGpbnnEGta2doK",
            "urn:web:ss0.example.org",
            "did:web:ss0.example.org:",
            "did:web:ss0 example.org",
            "did:web:",
            "did:web:ss0.example.org:v1::222",
            "did:web:ss0.example.org%3FX",
            "did:web:ss0.example.org%40evil.example",
            "did:web:ss0.example.org%23x",
            "did:web:ss0.example.org%2F..",
            "did:web:ss0.example.org%3a7183",
            "did:web:ss0.example.org%3A7183%3A1",
            "did:web:ss0.example.org%3Ax",
            "did:web:ss0.example.org:v1:DEV:COM:22%2F2",
            "did:web:ss0.example.org:v1:DEV:COM:22%402",
            "did:web:ss0.example.org:v1:DEV:COM:22%232",
            "did:web:ss0.example.org:v1:DEV:COM:22%252",
            "did:web:ss0.example.org:v1:DEV:COM:22%G12",
            "did:web:ss0.example.org:v1:DEV:COM:22%2",
            "did:web:ss0.example.org:v1:DEV:COM:22(2)",
            "did:web:ss0.example.org:v1:DEV:COM:.",
            "did:web:ss0.example.org:v1:DEV:COM:..",
            "did:web:ss0.example.org:v1:DEV:COM:%2E%2E",
            "did:web:ss0.example.org:v1:DEV:COM:%2e"})
    void shouldRejectDidThatDoesNotMapToOneDocumentUrl(String did) {
        assertThatThrownBy(() -> DidWebMapping.documentUrl(did, true)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"',
            value = {"' | %27", "( | %28", ") | %29", "+ | %2B", ", | %2C", "= | %3D", "? | %3F"})
    void shouldMapTheUrlPathOfEveryAllowedSpecialCharacterBackToTheDid(String character, String escape) {
        var did = ParticipantIdentifierScheme.memberDid(ClientId.Conf.create("DEV", "COM", "22" + character + "2"),
                AUTHORITY).toString();

        assertThat(DidWebMapping.didOfDocumentPath(AUTHORITY, "/v1/DEV/COM/22" + escape + "2/did.json"))
                .contains(did);
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMBER_PATH, MEMBER_PATH + "/did.json", MEMBER_PATH + "/.well-known/did.json"})
    void shouldAcceptEveryPathFormOfAMemberDid(String path) {
        assertThat(DidWebMapping.didOfDocumentPath(AUTHORITY, path)).contains(MEMBER_DID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/did.json", "/.well-known/did.json"})
    void shouldMapRootPathToHostOnlyDid(String path) {
        assertThat(DidWebMapping.didOfDocumentPath(AUTHORITY, path)).contains(SS_DID);
    }

    @Test
    void shouldEscapeIpv6AuthorityInTheDid() {
        assertThat(DidWebMapping.didOfDocumentPath("[2001:db8::8]:7183", MEMBER_PATH + "/did.json"))
                .contains("did:web:%5B2001%3Adb8%3A%3A8%5D%3A7183:v1:DEV:COM:222");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/v1/DEV/COM/22%3f2/did.json",
            "/v1/DEV/COM/%41/did.json",
            "/v1/DEV/COM/22(2)/did.json",
            "/v1/DEV/COM/22%25282/did.json",
            "/v1/DEV/COM/22%G12/did.json",
            "/v1/DEV/COM/%C3/did.json",
            "/v1/DEV/COM/22%2F2/did.json",
            "/v1/DEV/COM/22%402/did.json",
            "/v1/DEV/COM/22%232/did.json",
            "/v1/DEV/./222/did.json",
            "/v1/DEV/../222/did.json",
            "/v1//COM/222/did.json",
            "/v1/DEV/COM/222/did.json/",
            "/v1/DEV/COM/did.json/222",
            "/v1/DEV/.well-known/COM",
            "/.well-known",
            "/",
            "",
            "v1/DEV/COM/222"})
    void shouldMapNoDidForAPathThatIsNotTheCanonicalForm(String path) {
        assertThat(DidWebMapping.didOfDocumentPath(AUTHORITY, path)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ss0.example.org?x", "ss0.example.org@evil.example", "ss0.example.org#x",
            "ss0.example.org:7183:1", "ss0.example.org/x", "ss0 example.org", ""})
    void shouldMapNoDidForAnAuthorityThatIsNotAHost(String authority) {
        assertThat(DidWebMapping.didOfDocumentPath(authority, MEMBER_PATH + "/did.json")).isEmpty();
    }

    @Test
    void shouldMapNoDidForMissingInput() {
        assertThat(DidWebMapping.didOfDocumentPath(null, MEMBER_PATH)).isEmpty();
        assertThat(DidWebMapping.didOfDocumentPath(AUTHORITY, null)).isEmpty();
    }
}
