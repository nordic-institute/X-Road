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
package org.niis.xroad.cs.admin.jpa.repository;

import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.XRoadObjectType;

import org.niis.xroad.common.identifiers.jpa.entity.MemberIdEntity;
import org.niis.xroad.cs.admin.core.entity.MemberClassEntity;
import org.niis.xroad.cs.admin.core.entity.XRoadMemberEntity;
import org.niis.xroad.cs.admin.core.repository.XRoadMemberRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public interface JpaXRoadMemberRepository extends JpaSecurityServerClientRepository<XRoadMemberEntity>, XRoadMemberRepository {

    boolean existsByMemberClass(MemberClassEntity memberClass);

    /**
     * Finds a (owner) member corresponding to the client id
     *
     * @param clientId member or subsystem ID
     * @return XRoadMember or Optional.empty() if none exists
     */
    default Optional<XRoadMemberEntity> findMember(ClientId clientId) {
        ClientId memberId = clientId.getObjectType().equals(XRoadObjectType.MEMBER) ? clientId
                : MemberIdEntity.create(clientId);
        return findOneBy(memberId);
    }

    @Override
    default Map<ClientId, String> findMemberNames(Collection<ClientId> memberIds) {
        if (memberIds.isEmpty()) {
            return Map.of();
        }
        var idByEncodedId = memberIds.stream()
                .collect(Collectors.toMap(ClientId::asEncodedId, Function.identity(), (first, second) -> first));
        return findNamesByEncodedIds(List.copyOf(idByEncodedId.keySet())).stream()
                .filter(row -> row.getName() != null)
                .collect(Collectors.toMap(row -> idByEncodedId.get(row.getMemberId()), MemberName::getName,
                        (first, second) -> first));
    }

    @Query("select concat(mi.xRoadInstance, ':', mi.memberClass, ':', mi.memberCode) as memberId, m.name as name "
            + "from XRoadMemberEntity m join m.identifier mi "
            + "where concat(mi.xRoadInstance, ':', mi.memberClass, ':', mi.memberCode) in :encodedIds")
    List<MemberName> findNamesByEncodedIds(Collection<String> encodedIds);

    interface MemberName {
        String getMemberId();

        String getName();
    }

}
