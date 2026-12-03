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

package org.niis.xroad.cs.admin.core.service.managementrequest;

import jakarta.annotation.Nullable;
import lombok.experimental.UtilityClass;
import org.niis.xroad.cs.admin.api.domain.ManagementRequestView.MemberDidRegistrationDetailsEntry;
import org.niis.xroad.cs.admin.core.entity.converter.DidBatchJson;

import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * Builds the entries of the member DID registration details from the stored batch. A stored result carries no
 * member identifier, so the entry at a position takes the result at the same position.
 */
@UtilityClass
class MemberDidRegistrationDetailsAssembler {

    private static final DidBatchJson.Result NO_RESULT = new DidBatchJson.Result(null, null, null);

    /**
     * @param entries     the stored entries in request order
     * @param results     the stored results, one per entry in the order of the entries, may be {@code null} or short
     * @param memberNames resolves a member name from the entry's member identifier as stored, which may be a subsystem
     *                    identifier; returns {@code null} when there is no name
     * @return one view entry per stored entry; an entry without a result at its position has no status and no reason
     */
    static List<MemberDidRegistrationDetailsEntry> assemble(List<DidBatchJson.Entry> entries,
                                                            @Nullable List<DidBatchJson.Result> results,
                                                            UnaryOperator<String> memberNames) {
        var storedResults = Objects.requireNonNullElse(results, List.<DidBatchJson.Result>of());
        return IntStream.range(0, entries.size())
                .mapToObj(i -> {
                    var entry = entries.get(i);
                    var result = Objects.requireNonNullElse(i < storedResults.size() ? storedResults.get(i) : null, NO_RESULT);
                    return new MemberDidRegistrationDetailsEntry(entry.memberId(), memberNames.apply(entry.memberId()),
                            entry.did(), result.status(), result.reason());
                })
                .toList();
    }
}
