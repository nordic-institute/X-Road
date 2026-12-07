/*
 * The MIT License
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 * <p>
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * <p>
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 * <p>
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.niis.xroad.confproxy.jpa.dao;

import jakarta.enterprise.context.ApplicationScoped;
import org.hibernate.Session;
import org.niis.xroad.common.jpa.dao.AbstractDAOImpl;
import org.niis.xroad.confproxy.jpa.entity.ApiKeyEntity;

import java.util.Optional;

@ApplicationScoped
public class ApiKeyDao extends AbstractDAOImpl<ApiKeyEntity> {

    public Optional<ApiKeyEntity> findByEncodedKey(Session session, String encodedKey) {
        var criteriaBuilder = session.getCriteriaBuilder();
        var query = criteriaBuilder.createQuery(ApiKeyEntity.class);
        var root = query.from(ApiKeyEntity.class);
        query.select(root).where(criteriaBuilder.equal(root.get("encodedKey"), encodedKey));

        return session.createQuery(query).setMaxResults(1).uniqueResultOptional();
    }

}
