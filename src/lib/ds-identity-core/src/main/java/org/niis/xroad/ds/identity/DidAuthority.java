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
package org.niis.xroad.ds.identity;

import jakarta.annotation.Nullable;
import lombok.experimental.UtilityClass;
import org.niis.xroad.common.core.exception.XrdRuntimeException;

import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Pattern;

import static org.niis.xroad.common.core.exception.ErrorCode.VALIDATION_ERROR;

/**
 * The canonical form of a DID host and port, the only implementation of the host rules: lowercase
 * host, an international host in its ASCII form, and no explicit port when it is the HTTPS default. A
 * host is a DNS name or an IPv4 literal.
 */
@UtilityClass
public class DidAuthority {

    /** The port a {@code did:web} authority omits. */
    public static final int DEFAULT_HTTPS_PORT = 443;

    private static final String HTTPS_SCHEME_PREFIX = "https://";
    private static final Pattern URL_AUTHORITY_END = Pattern.compile("[/?#]");
    private static final int NON_ASCII_START = 0x80;
    private static final int MIN_PORT = 1;
    private static final int MAX_PORT = 65535;
    private static final int MAX_PORT_DIGITS = 5;

    /**
     * @param text the text to check
     * @return whether the text contains only ASCII characters
     */
    public static boolean isAscii(String text) {
        return text.chars().allMatch(c -> c < NON_ASCII_START);
    }

    /**
     * Checks that a registered address, as stored and before any conversion, contains only ASCII characters.
     *
     * @param address the registered address, without a port
     * @throws XrdRuntimeException if the address contains a non-ASCII character
     */
    public static void requireAscii(String address) {
        if (!isAscii(address)) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR,
                    "address '%s' must contain only ASCII characters", address);
        }
    }

    /**
     * Canonical form of a host: lowercase, an international name converted to its ASCII ({@code xn--})
     * form.
     *
     * @param host a hostname or an IPv4 literal; never {@code host:port}
     * @return the canonical host
     * @throws XrdRuntimeException if the host is blank, contains a colon, is a name that cannot be converted
     *         to ASCII, has a character other than a letter, digit, {@code -} or {@code .} after conversion,
     *         or is not a host that {@link URI#getHost()} reads from an HTTPS URL
     */
    public static String canonicalHost(String host) {
        if (host == null || host.isBlank()) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR, "host must not be blank");
        }
        var lowerCase = host.toLowerCase(Locale.ROOT);
        if (lowerCase.indexOf(':') >= 0) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR,
                    "host '%s' is not a valid name: IPv6 literals are not supported, and a host has no port", host);
        }
        String ascii;
        try {
            ascii = IDN.toASCII(lowerCase);
        } catch (IllegalArgumentException e) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR, "host '%s' is not a valid name: %s",
                    host, e.getMessage());
        }
        if (!ascii.chars().allMatch(DidAuthority::isHostChar)) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR,
                    "host '%s' is not a valid name: it has a character that a host name cannot contain", host);
        }
        if (!isUriHost(ascii)) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR,
                    "host '%s' is not a valid name: it is not a host that an HTTPS URL can carry", host);
        }
        return ascii;
    }

    /**
     * Canonical form of a host and port: {@link #canonicalHost(String)}, followed by {@code :port}
     * unless the port is {@value #DEFAULT_HTTPS_PORT}.
     *
     * @param host a hostname or an IPv4 literal
     * @param port the port
     * @return the canonical authority, e.g. {@code ss0.example.org:7183}
     * @throws XrdRuntimeException as {@link #canonicalHost(String)}
     */
    public static String canonical(String host, int port) {
        var canonicalHost = canonicalHost(host);
        return port == DEFAULT_HTTPS_PORT ? canonicalHost : canonicalHost + ":" + port;
    }

    /**
     * An authority split into its host and optional port.
     *
     * @param host the host as written, case kept
     * @param port the explicit port, empty when the authority has none
     */
    public record Parsed(String host, OptionalInt port) {
    }

    /**
     * Splits an authority, as the DID decoder returns it, into a host and an optional port. The forms are
     * {@code host} and {@code host:port}. The host keeps its case and is not converted.
     *
     * @param authority the authority to split
     * @return the host and the explicit port, if any
     * @throws XrdRuntimeException if the host is empty, not ASCII or not valid as in
     *         {@link #canonicalHost(String)}, or the port is not a number from
     *         {@value #MIN_PORT} to {@value #MAX_PORT}
     */
    public static Parsed parse(String authority) {
        return parseCanonical(authority).parsed();
    }

    private record ParsedCanonical(Parsed parsed, String canonicalHost) {
    }

    private static ParsedCanonical parseCanonical(String authority) {
        if (authority == null || authority.isEmpty()) {
            throw emptyHost(authority);
        }
        var parts = splitAuthority(authority);
        var host = parts.host();
        var portText = parts.portText();
        if (host.isEmpty()) {
            throw emptyHost(authority);
        }
        requireAscii(host);
        var canonicalHost = canonicalHost(host);
        var port = portText == null ? OptionalInt.empty() : OptionalInt.of(parsePort(authority, portText));
        return new ParsedCanonical(new Parsed(host, port), canonicalHost);
    }

    /**
     * Whether an authority is already in canonical form: it equals {@link #canonical(String, int)} of its own
     * parsed host and port, with a missing port read as {@value #DEFAULT_HTTPS_PORT}. An authority that cannot
     * be parsed is not canonical.
     *
     * @param authority the authority to check, e.g. as decoded from a DID
     * @return {@code true} if the authority needs no conversion
     */
    public static boolean isCanonical(String authority) {
        try {
            var parsed = parse(authority);
            return authority.equals(canonical(parsed.host(), parsed.port().orElse(DEFAULT_HTTPS_PORT)));
        } catch (XrdRuntimeException _) {
            return false;
        }
    }

    /**
     * The authority of an {@code https} URL: the text after the scheme up to the first {@code /}, {@code ?} or
     * {@code #}. The scheme is matched in any case; nothing else is checked.
     *
     * @param url a URL
     * @return the authority, or empty when the URL is {@code null} or does not start with {@code https://}
     */
    public static Optional<String> httpsAuthority(@Nullable String url) {
        if (url == null || !url.regionMatches(true, 0, HTTPS_SCHEME_PREFIX, 0, HTTPS_SCHEME_PREFIX.length())) {
            return Optional.empty();
        }
        return Optional.of(URL_AUTHORITY_END.split(url.substring(HTTPS_SCHEME_PREFIX.length()), 2)[0]);
    }

    /**
     * Unlike {@link #canonicalHost(String)}, which takes a bare host, this takes a host with an optional port and
     * drops the port.
     *
     * @param authority an authority as {@link #parse(String)} reads it, or {@code null}
     * @return its canonical host without the port, or empty when the authority is {@code null} or {@link #parse(String)} rejects it
     */
    public static Optional<String> canonicalHostOf(@Nullable String authority) {
        try {
            return Optional.of(parseCanonical(authority).canonicalHost());
        } catch (XrdRuntimeException _) {
            return Optional.empty();
        }
    }

    /**
     * Whether {@link URI#getHost()} reads a host from an HTTPS URL that carries the given ASCII text as its
     * authority. This is the single rule for what an HTTPS URL can carry as a host.
     *
     * @param authority an ASCII host, or host and port
     * @return {@code true} if the authority has a server-based host
     */
    public static boolean isUriHost(String authority) {
        try {
            return new URI(HTTPS_SCHEME_PREFIX + authority).getHost() != null;
        } catch (URISyntaxException _) {
            return false;
        }
    }

    private record HostAndPortText(String host, String portText) {
    }

    private static HostAndPortText splitAuthority(String authority) {
        int colon = authority.indexOf(':');
        if (colon != authority.lastIndexOf(':')) {
            return new HostAndPortText(authority, null);
        }
        return colon < 0
                ? new HostAndPortText(authority, null)
                : new HostAndPortText(authority.substring(0, colon), authority.substring(colon + 1));
    }

    private static boolean isHostChar(int c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '.';
    }

    private static int parsePort(String authority, String portText) {
        boolean digits = !portText.isEmpty() && portText.length() <= MAX_PORT_DIGITS
                && portText.chars().allMatch(c -> c >= '0' && c <= '9');
        int port = digits ? Integer.parseInt(portText) : -1;
        if (port < MIN_PORT || port > MAX_PORT) {
            throw XrdRuntimeException.systemException(VALIDATION_ERROR,
                    "authority '%s' has port '%s' outside %d to %d", authority, portText, MIN_PORT, MAX_PORT);
        }
        return port;
    }

    private static XrdRuntimeException emptyHost(String authority) {
        return XrdRuntimeException.systemException(VALIDATION_ERROR, "authority '%s' has an empty host", authority);
    }
}
