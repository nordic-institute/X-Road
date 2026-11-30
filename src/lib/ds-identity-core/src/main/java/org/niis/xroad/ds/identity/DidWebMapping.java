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

import lombok.experimental.UtilityClass;
import org.niis.xroad.common.core.exception.XrdRuntimeException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Maps a participant {@code did:web} DID to the URL of its DID document, and the authority and path of a request
 * for a DID document back to the DID.
 *
 * <p>The URL keeps every percent-escape of a path segment. Only the escapes that did:web defines for the authority
 * (the port separator and the IPv6 literal brackets) are unescaped. A member code such as {@code 222?B} has the
 * segment {@code 222%3FB}, and that is the text of the URL path, never a query.
 *
 * <p>Mapping a request back to a DID accepts only the canonical escaped form that
 * {@link ParticipantIdentifierScheme} produces, so one DID document has one address.
 */
@UtilityClass
public class DidWebMapping {

    private static final String INVALID_SEGMENT = "Invalid DID segment: ";
    private static final String DID_PREFIX = "did:web:";
    private static final String DID_DOCUMENT = "did.json";
    private static final String WELL_KNOWN = ".well-known";
    private static final String PATH_SEPARATOR = "/";
    private static final String DID_SEPARATOR = ":";
    private static final String DOT = ".";
    private static final String DOUBLE_DOT = "..";
    private static final String DELIMITERS = "/@#%";

    private static final char PLACEHOLDER = '_';
    private static final int ESCAPE_LENGTH = 3;
    private static final int HEX_RADIX = 16;

    private static final Pattern SEGMENT = Pattern.compile("(?:[A-Za-z0-9._-]|%[0-9A-Fa-f]{2})+");
    private static final Pattern AUTHORITY = Pattern.compile(
            "(?:[A-Za-z0-9._-]+|\\[[0-9A-Fa-f:.]+])(?::[0-9]{1,5})?");

    /**
     * Maps a DID to the URL of its DID document: {@code did:web:ss0.example.org%3A7183:v1:DEV:COM:222%3FB} gives
     * {@code https://ss0.example.org:7183/v1/DEV/COM/222%3FB/did.json}. A DID that has only a host gives
     * {@code https://ss0.example.org/.well-known/did.json}.
     *
     * @param did      the DID in wire form
     * @param useHttps {@code true} for {@code https}, {@code false} for plain {@code http}
     * @return the URL of the DID document
     * @throws IllegalArgumentException if the string is not a {@code did:web} DID that maps to one URL
     */
    public static String documentUrl(String did, boolean useHttps) {
        Objects.requireNonNull(did, "did");
        if (!did.startsWith(DID_PREFIX)) {
            throw new IllegalArgumentException("Invalid DID, it must start with '" + DID_PREFIX + "': " + did);
        }
        var segments = did.substring(DID_PREFIX.length()).split(DID_SEPARATOR, -1);
        if (Arrays.asList(segments).contains("")) {
            throw new IllegalArgumentException("Invalid DID, it must not have an empty segment: " + did);
        }

        var url = new StringBuilder(useHttps ? "https://" : "http://").append(authority(segments[0]));
        if (segments.length == 1) {
            url.append(PATH_SEPARATOR).append(WELL_KNOWN);
        }
        for (int i = 1; i < segments.length; i++) {
            requireSafeSegment(segments[i]);
            url.append(PATH_SEPARATOR).append(segments[i]);
        }
        return url.append(PATH_SEPARATOR).append(DID_DOCUMENT).toString();
    }

    /**
     * Maps the authority and raw path of a request for a DID document to the DID it asks for. The path forms are
     * {@code /{segments}}, {@code /{segments}/did.json}, {@code /{segments}/.well-known/did.json}, and the root forms
     * {@code /did.json} and {@code /.well-known/did.json}.
     *
     * <p>The result is empty unless the request uses the canonical form of the DID: uppercase hex digits, escapes
     * only for characters that need them, no escaped path delimiter, no dot segment, and a host that is a plain
     * host name or IP literal with an optional port.
     *
     * @param authority the {@code host} or {@code host:port} the request was sent to
     * @param rawPath   the request path as received, with its percent-escapes
     * @return the DID, or empty when the request is not in the canonical form of any DID
     */
    public static Optional<String> didOfDocumentPath(String authority, String rawPath) {
        if (authority == null || rawPath == null || !rawPath.startsWith(PATH_SEPARATOR)) {
            return Optional.empty();
        }
        try {
            var host = ParticipantIdentifierScheme.didWebHost(authority);
            authority(host);
            var segments = pathSegments(rawPath.substring(PATH_SEPARATOR.length()));
            segments.forEach(DidWebMapping::requireCanonicalSegment);
            var did = new StringBuilder(DID_PREFIX).append(host);
            segments.forEach(segment -> did.append(DID_SEPARATOR).append(segment));
            return Optional.of(did.toString());
        } catch (IllegalArgumentException | XrdRuntimeException _) {
            return Optional.empty();
        }
    }

    private static List<String> pathSegments(String path) {
        var segments = new ArrayList<>(Arrays.asList(path.split(PATH_SEPARATOR, -1)));
        if (segments.getLast().equals(DID_DOCUMENT)) {
            segments.removeLast();
            if (!segments.isEmpty() && segments.getLast().equals(WELL_KNOWN)) {
                segments.removeLast();
            }
        }
        return segments;
    }

    private static String authority(String hostSegment) {
        var authority = new StringBuilder();
        int i = 0;
        while (i < hostSegment.length()) {
            char c = hostSegment.charAt(i);
            if (c == '%') {
                authority.append(escapedAuthorityChar(hostSegment, i));
                i += ESCAPE_LENGTH;
            } else {
                authority.append(c);
                i++;
            }
        }
        if (!AUTHORITY.matcher(authority).matches()) {
            throw new IllegalArgumentException("Invalid DID host: " + hostSegment);
        }
        return authority.toString();
    }

    private static char escapedAuthorityChar(String hostSegment, int percentIndex) {
        var escape = hostSegment.regionMatches(percentIndex, "%3A", 0, ESCAPE_LENGTH) ? ':'
                : hostSegment.regionMatches(percentIndex, "%5B", 0, ESCAPE_LENGTH) ? '['
                : hostSegment.regionMatches(percentIndex, "%5D", 0, ESCAPE_LENGTH) ? ']' : 0;
        if (escape == 0) {
            throw new IllegalArgumentException("Invalid DID host, unsupported escape at index " + percentIndex
                    + ": " + hostSegment);
        }
        return (char) escape;
    }

    private static void requireCanonicalSegment(String segment) {
        if (segment.equals(DID_DOCUMENT) || segment.equals(WELL_KNOWN)) {
            throw new IllegalArgumentException(INVALID_SEGMENT + segment);
        }
        var decoded = ParticipantIdentifierScheme.decodeSegment(segment);
        if (decoded.isEmpty() || decoded.equals(DOT) || decoded.equals(DOUBLE_DOT)
                || decoded.chars().anyMatch(c -> DELIMITERS.indexOf(c) >= 0)) {
            throw new IllegalArgumentException(INVALID_SEGMENT + segment);
        }
    }

    private static void requireSafeSegment(String segment) {
        if (!SEGMENT.matcher(segment).matches()) {
            throw new IllegalArgumentException(INVALID_SEGMENT + segment);
        }
        var unescaped = new StringBuilder();
        int i = 0;
        while (i < segment.length()) {
            char c = segment.charAt(i);
            if (c == '%') {
                unescaped.append(unescapedOrPlaceholder(segment, i));
                i += ESCAPE_LENGTH;
            } else {
                unescaped.append(c);
                i++;
            }
        }
        var text = unescaped.toString();
        if (text.equals(DOT) || text.equals(DOUBLE_DOT)) {
            throw new IllegalArgumentException(INVALID_SEGMENT + segment);
        }
    }

    private static char unescapedOrPlaceholder(String segment, int percentIndex) {
        int value = Integer.parseInt(segment.substring(percentIndex + 1, percentIndex + ESCAPE_LENGTH), HEX_RADIX);
        if (DELIMITERS.indexOf(value) >= 0) {
            throw new IllegalArgumentException("Invalid DID segment, escaped delimiter: " + segment);
        }
        return value == '.' ? '.' : PLACEHOLDER;
    }
}
