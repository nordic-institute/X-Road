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
package org.niis.xroad.cs.admin.jpa;

import ee.ria.xroad.common.identifier.ClientId;

import org.junit.jupiter.api.Test;
import org.niis.xroad.cs.admin.core.repository.XRoadMemberRepository;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.niis.xroad.cs.admin.jpa.CentralServerSeed.INSTANCE;
import static org.niis.xroad.cs.admin.jpa.CentralServerSeed.MEMBER_CLASS;

/**
 * The batch lookup of member names against Postgres.
 */
class MemberNamesPostgresTest extends AbstractCentralServerPostgresTest {

    private static final int MAX_BATCH_SIZE = 1000;

    @Autowired
    private XRoadMemberRepository members;

    @Test
    void returnsTheNameOfARegisteredMemberThatNoServerServes() {
        var unserved = seed.member();

        var names = members.findMemberNames(List.of(unserved.identifier()));

        assertThat(names).containsExactly(nameEntry(unserved));
    }

    @Test
    void returnsNothingForAnUnregisteredMember() {
        var registered = seed.member();
        seed.member();
        var unregistered = ClientId.Conf.create(INSTANCE, MEMBER_CLASS, "unregistered" + registered.id());

        var names = members.findMemberNames(List.of(registered.identifier(), unregistered));

        assertThat(names).containsExactly(nameEntry(registered));
    }

    @Test
    void leavesOutARegisteredMemberWithoutAName() {
        var named = seed.member();
        var unnamed = seed.memberWithoutName();

        var names = members.findMemberNames(List.of(named.identifier(), unnamed.identifier()));

        assertThat(names).containsExactly(nameEntry(named));
    }

    @Test
    void looksUpManyMembersInOneStatement() {
        var registered = new ArrayList<CentralServerSeed.ClientRef>();
        var ids = new ArrayList<ClientId>();
        for (int i = 0; i < MAX_BATCH_SIZE; i++) {
            var member = seed.member();
            registered.add(member);
            ids.add(member.identifier());
        }
        ids.add(ClientId.Conf.create(INSTANCE, MEMBER_CLASS, "unregistered" + registered.getFirst().id()));

        StatementRecorder.start();
        var names = members.findMemberNames(ids);
        var statements = StatementRecorder.stop();

        assertThat(statements).hasSize(1);
        assertThat(names).containsExactlyInAnyOrderEntriesOf(
                registered.stream().collect(Collectors.toMap(CentralServerSeed.ClientRef::identifier, seed::nameOf)));
    }

    private Map.Entry<ClientId, String> nameEntry(CentralServerSeed.ClientRef member) {
        return Map.entry(member.identifier(), seed.nameOf(member));
    }
}
