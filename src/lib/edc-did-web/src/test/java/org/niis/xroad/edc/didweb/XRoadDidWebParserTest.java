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
package org.niis.xroad.edc.didweb;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class XRoadDidWebParserTest {

    private static final String AUTHORITY = "ss0.example.org:7183";
    private static final String HOST_DID = "did:web:ss0.example.org%3A7183";
    private static final String MEMBER_PATH = "/v1/DEV/COM/222";
    private static final String MEMBER_DID = HOST_DID + ":v1:DEV:COM:222";

    private final XRoadDidWebParser parser = new XRoadDidWebParser();

    @ParameterizedTest
    @ValueSource(strings = {"%27", "%28", "%29", "%2B", "%2C", "%3D", "%3F"})
    void shouldMapTheRawPathOfEveryAllowedSpecialCharacterToTheEscapedDid(String escape) {
        var segment = "22" + escape + "2";
        var did = HOST_DID + ":v1:DEV:COM:" + segment;

        assertThat(parse(AUTHORITY, "/v1/DEV/COM/" + segment + "/did.json")).isEqualTo(did);
        assertThat(parse(AUTHORITY, "/v1/DEV/COM/" + segment)).isEqualTo(did);
        assertThat(parse(AUTHORITY, "/v1/DEV/COM/" + segment + "/.well-known/did.json")).isEqualTo(did);
    }

    @ParameterizedTest
    @ValueSource(strings = {MEMBER_PATH, MEMBER_PATH + "/did.json", MEMBER_PATH + "/.well-known/did.json"})
    void shouldMapEveryPathFormOfAMemberDid(String path) {
        assertThat(parse(AUTHORITY, path)).isEqualTo(MEMBER_DID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/v1/system", "/v1/system/did.json", "/v1/system/.well-known/did.json"})
    void shouldMapEveryPathFormOfASystemDid(String path) {
        assertThat(parse(AUTHORITY, path)).isEqualTo(HOST_DID + ":v1:system");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/did.json", "/.well-known/did.json"})
    void shouldMapTheHostOnlyUrlFormsToTheHostDid(String path) {
        assertThat(parse(AUTHORITY, path)).isEqualTo(HOST_DID);
    }

    @Test
    void shouldMapAnAuthorityWithoutPort() {
        assertThat(parse("ss0.example.org", "/.well-known/did.json")).isEqualTo("did:web:ss0.example.org");
    }

    @Test
    void shouldEscapeAnIpv6AuthorityInTheDid() {
        assertThat(parse("[2001:db8::8]:7183", MEMBER_PATH + "/did.json"))
                .isEqualTo("did:web:%5B2001%3Adb8%3A%3A8%5D%3A7183:v1:DEV:COM:222");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/v1/DEV/COM/22%2b2/did.json",
            "/v1/DEV/COM/%41/did.json",
            "/v1/DEV/COM/22%2D2/did.json",
            "/v1/DEV/COM/22(2)/did.json",
            "/v1/DEV/COM/22+2/did.json",
            "/v1/DEV/COM/22%25282/did.json",
            "/v1/DEV/COM/%C3/did.json",
            "/v1/DEV/COM/22%2F2/did.json",
            "/v1/DEV/COM/22%402/did.json",
            "/v1/DEV/COM/22%232/did.json",
            "/v1/DEV/./222/did.json",
            "/v1/DEV/../222/did.json",
            "/v1/DEV/%2E%2E/222/did.json",
            "/v1//COM/222/did.json",
            "/v1/DEV/COM/222/",
            "/v1/DEV/COM/222/did.json/",
            "/v1/DEV/COM/222/did.json/did.json",
            "/v1/DEV/COM/did.json/222",
            "/v1/DEV/.well-known/COM/222/did.json",
            "/.well-known",
            "/"})
    void shouldGiveNoDidForAPathThatIsNotTheCanonicalAddress(String path) {
        assertThat(parser.parse(URI.create("https://" + AUTHORITY + path), StandardCharsets.UTF_8)).isNull();
    }

    @Test
    void shouldGiveNoDidForABadEscape() {
        var url = mock(URI.class);
        when(url.getRawAuthority()).thenReturn(AUTHORITY);
        when(url.getRawPath()).thenReturn("/v1/DEV/COM/22%G12/did.json");

        assertThat(parser.parse(url, StandardCharsets.UTF_8)).isNull();
    }

    @Test
    void shouldKeepTheEscapedQuestionMarkOfAMemberCodeInTheDid() {
        assertThat(parse(AUTHORITY, "/v1/DEV/COM/222%3FB/did.json")).isNotEqualTo(MEMBER_DID)
                .isEqualTo(MEMBER_DID + "%3FB");
    }

    @Test
    void shouldMapAnotherHostToAnotherDid() {
        assertThat(parse("evil.example.org:7183", MEMBER_PATH + "/did.json"))
                .isEqualTo("did:web:evil.example.org%3A7183:v1:DEV:COM:222")
                .isNotEqualTo(MEMBER_DID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ss0.example.org:7183:1", "ss0.example.org%3A7183", "ss0.example.org@evil.example.org",
            "ss0 example.org"})
    void shouldGiveNoDidForAnAuthorityThatIsNotAHost(String authority) {
        var url = mock(URI.class);
        when(url.getRawAuthority()).thenReturn(authority);
        when(url.getRawPath()).thenReturn(MEMBER_PATH + "/did.json");

        assertThat(parser.parse(url, StandardCharsets.UTF_8)).isNull();
    }

    @Test
    void shouldGiveNoDidForAUrlWithoutAuthority() {
        assertThat(parser.parse(URI.create("/v1/DEV/COM/222/did.json"), StandardCharsets.UTF_8)).isNull();
    }

    private String parse(String authority, String rawPath) {
        return parser.parse(URI.create("https://" + authority + rawPath), StandardCharsets.UTF_8);
    }
}
