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

import org.junit.jupiter.api.Test;
import org.niis.xroad.cs.admin.api.domain.ManagementRequestView.MemberDidRegistrationDetailsEntry;
import org.niis.xroad.cs.admin.api.domain.MemberDidRegistrationRequest.Status;
import org.niis.xroad.cs.admin.core.entity.converter.DidBatchJson;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class MemberDidRegistrationDetailsAssemblerTest {

    private static final String MEMBER_ONE = "DEV:COM:222";
    private static final String MEMBER_TWO = "DEV:COM:333";
    private static final String MEMBER_THREE = "DEV:COM:444";
    private static final String DID_ONE = "did:web:ss.example.org:participant:one";
    private static final String SHARED_DID = "did:web:ss.example.org:participant:shared";
    private static final String DID_TWO = "did:web:ss.example.org:participant:two";
    private static final String DID_THREE = "did:web:ss.example.org:participant:three";

    @Test
    void joinsEachEntryWithTheResultAtItsPositionEvenWhenTheDidIsTheSame() {
        var entries = List.of(
                new DidBatchJson.Entry(MEMBER_ONE, SHARED_DID),
                new DidBatchJson.Entry(MEMBER_TWO, SHARED_DID));
        var results = List.of(
                new DidBatchJson.Result(SHARED_DID, Status.FINAL_CONFLICT, "CONFLICTING_DUPLICATE"),
                new DidBatchJson.Result(SHARED_DID, Status.STORED, null));

        var assembled = MemberDidRegistrationDetailsAssembler.assemble(entries, results, entryId -> null);

        assertThat(assembled).containsExactly(
                new MemberDidRegistrationDetailsEntry(MEMBER_ONE, null, SHARED_DID, Status.FINAL_CONFLICT, "CONFLICTING_DUPLICATE"),
                new MemberDidRegistrationDetailsEntry(MEMBER_TWO, null, SHARED_DID, Status.STORED, null));
    }

    @Test
    void leavesStatusAndReasonEmptyForEntriesPastTheEndOfTheResults() {
        var entries = List.of(
                new DidBatchJson.Entry(MEMBER_ONE, DID_ONE),
                new DidBatchJson.Entry(MEMBER_TWO, DID_TWO),
                new DidBatchJson.Entry(MEMBER_THREE, DID_THREE));
        var results = List.of(
                new DidBatchJson.Result(DID_ONE, Status.FIXABLE_CONFLICT, "SYSTEM_VALUES_NOT_STORED"));

        var assembled = MemberDidRegistrationDetailsAssembler.assemble(entries, results, entryId -> null);

        assertThat(assembled).hasSize(3);
        assertThat(assembled.getFirst().status()).isEqualTo(Status.FIXABLE_CONFLICT);
        assertThat(assembled.getFirst().reason()).isEqualTo("SYSTEM_VALUES_NOT_STORED");
        assertThat(assembled.subList(1, 3)).allSatisfy(entry -> {
            assertThat(entry.status()).isNull();
            assertThat(entry.reason()).isNull();
        });
        assertThat(assembled).extracting(MemberDidRegistrationDetailsEntry::did)
                .containsExactly(DID_ONE, DID_TWO, DID_THREE);
    }

    @Test
    void putsTheMemberNameOnTheMatchingEntryAndLeavesOtherEntriesWithoutOne() {
        var entries = List.of(
                new DidBatchJson.Entry(MEMBER_ONE, DID_ONE),
                new DidBatchJson.Entry(MEMBER_TWO, DID_TWO));

        var assembled = MemberDidRegistrationDetailsAssembler.assemble(entries, null, Map.of(MEMBER_TWO, "Member two")::get);

        assertThat(assembled).extracting(MemberDidRegistrationDetailsEntry::memberId, MemberDidRegistrationDetailsEntry::memberName)
                .containsExactly(tuple(MEMBER_ONE, null), tuple(MEMBER_TWO, "Member two"));
    }
}
