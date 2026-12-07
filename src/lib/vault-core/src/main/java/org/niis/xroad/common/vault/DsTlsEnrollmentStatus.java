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
package org.niis.xroad.common.vault;

import java.time.Instant;

/**
 * The DS TLS certificate's enrollment bookkeeping: how the currently stored credential was obtained, when it is
 * next due for renewal, and its last enrollment/renewal error. Stored at a path sibling to the credential material
 * itself ({@link VaultClient#DS_HTTPS_ENROLLMENT_STATUS_PATH}), so that recording a failed attempt can never
 * corrupt the certificate currently being served.
 *
 * @param method                 how the currently stored credential was obtained, or {@code null} when no
 *                               credential has ever been successfully stored
 * @param nextRenewalTime        when the credential is next due for ACME renewal, or {@code null} when not applicable
 * @param lastError              the last enrollment/renewal error, or {@code null} when the last attempt succeeded
 * @param certificateFingerprint the SHA-256 fingerprint (hex) of the certificate a manual record belongs to, or
 *                               {@code null} for a record that is not bound to one
 * @param manualNotice           the notice text already sent for a manually uploaded certificate that misses
 *                               required host names, or {@code null} when none is outstanding
 */
public record DsTlsEnrollmentStatus(DsTlsEnrollmentMethod method, Instant nextRenewalTime, String lastError,
                                    String certificateFingerprint, String manualNotice) {

    public DsTlsEnrollmentStatus(DsTlsEnrollmentMethod method, Instant nextRenewalTime, String lastError) {
        this(method, nextRenewalTime, lastError, null, null);
    }

    public boolean configured() {
        return method != null;
    }
}
