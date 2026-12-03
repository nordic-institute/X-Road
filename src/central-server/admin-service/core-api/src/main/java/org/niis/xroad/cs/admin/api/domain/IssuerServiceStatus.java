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
package org.niis.xroad.cs.admin.api.domain;

import jakarta.annotation.Nullable;

import java.util.Objects;

/**
 * The Issuer Service's status, derived on every read from where each fact really lives: nothing here is
 * stored. {@link #derive} is the pure mapping from the six source facts to these rows and the overall state;
 * callers gather the facts (database reads, the lease row, and a "can sign" probe to the local Issuer
 * Service) and hand them to it.
 *
 * @param host             the issuer host this status was derived from, or {@code null} when not set
 * @param hostSet          whether the issuer host is set
 * @param certificateReady whether the connector TLS certificate is present, unexpired and valid for the host
 * @param runInProgress    whether the lease is held; it serialises set-up and key operations, so a set-up run or a
 *                         key add holds it, and a key add with an unknown outcome keeps it until it expires
 * @param didToBind        the issuer DID that set-up would bind, built from the host and DID port, or
 *                          {@code null} when the host is not set
 * @param didBound         whether the issuer identity is already bound
 * @param boundDid         the issuer DID that is bound, or {@code null} until {@code didBound} is {@code true}
 * @param canSign          whether the asking node's Issuer Service can currently sign for the bound (or
 *                          to-be-bound) DID
 * @param canSignCause     why it cannot, or {@code null} when {@code canSign} is {@code true}
 * @param overall          the overall state derived from the rows above
 */
public record IssuerServiceStatus(
        @Nullable String host,
        boolean hostSet,
        boolean certificateReady,
        boolean runInProgress,
        String didToBind,
        boolean didBound,
        @Nullable String boundDid,
        boolean canSign,
        CanSignCause canSignCause,
        Overall overall) {

    /** The issuer's overall set-up and signing state, derived from {@link IssuerServiceStatus}'s rows. */
    public enum Overall {
        NOT_CONFIGURED,
        WAITING_FOR_CERTIFICATE,
        READY_TO_INITIALIZE,
        INITIALIZING,
        READY,
        FAILED,
        REMOVED
    }

    /**
     * Derives the status from its six source facts, plus the host those facts were read for. An absent
     * participant context counts as "no active key": once the issuer DID is bound, that is a real failure
     * (the key went missing); before binding, it simply does not yet affect the overall state, which is
     * governed by {@code runInProgress} and whether a DID is bound.
     *
     * @param host          the issuer host the other facts were read for, or {@code null} when not set;
     *                      {@code hostSet} follows from this
     * @param boundDid      the bound issuer DID, or {@code null} when none is bound yet
     * @param boundRemoved  whether the bound issuer has been removed; ignored when {@code boundDid} is
     *                      {@code null}
     * @param canSignResult the "can sign" probe result, or {@code null} when the probe was skipped (no issuer
     *                      host is set, so there is nothing to probe); {@code canSign} is then {@code false}
     *                      and {@code canSignCause} is {@code null}
     */
    public static IssuerServiceStatus derive(@Nullable String host, boolean certificateReady, boolean runInProgress,
            String didToBind, String boundDid, boolean boundRemoved, @Nullable CanSignResult canSignResult) {
        boolean hostSet = host != null;
        boolean didBound = boundDid != null;
        String expectedDid = didBound ? boundDid : didToBind;
        boolean probed = canSignResult != null;
        boolean matches = probed && canSignResult.outcome() == CanSignOutcome.CAN_SIGN
                && Objects.equals(canSignResult.did(), expectedDid);

        boolean canSign = matches;
        CanSignCause canSignCause = !probed || matches ? null
                : switch (canSignResult.outcome()) {
                    case CAN_SIGN -> CanSignCause.DID_MISMATCH;
                    case ABSENT -> CanSignCause.NO_ACTIVE_KEY;
                    case CANNOT_SIGN -> canSignResult.cause();
                };

        boolean absentOnProbe = probed && canSignResult.outcome() == CanSignOutcome.ABSENT;
        Overall overall = overall(didBound, boundRemoved, hostSet, certificateReady, runInProgress, probed, matches, absentOnProbe);

        return new IssuerServiceStatus(host, hostSet, certificateReady, runInProgress, didToBind, didBound, boundDid, canSign,
                canSignCause, overall);
    }

    private static Overall overall(boolean didBound, boolean boundRemoved, boolean hostSet, boolean certificateReady,
            boolean runInProgress, boolean probed, boolean matches, boolean absentOnProbe) {
        if (didBound && boundRemoved) {
            return Overall.REMOVED;
        } else if (didBound) {
            return matches ? Overall.READY : Overall.FAILED;
        } else if (!hostSet) {
            return Overall.NOT_CONFIGURED;
        } else if (!certificateReady) {
            return Overall.WAITING_FOR_CERTIFICATE;
        } else if (runInProgress) {
            return Overall.INITIALIZING;
        } else if (probed && (absentOnProbe || matches)) {
            return Overall.READY_TO_INITIALIZE;
        } else {
            return Overall.FAILED;
        }
    }
}
