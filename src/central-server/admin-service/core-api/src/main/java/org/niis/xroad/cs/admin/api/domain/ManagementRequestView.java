/*
 * The MIT License
 * <p>
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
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
package org.niis.xroad.cs.admin.api.domain;

import ee.ria.xroad.common.identifier.ClientId;
import ee.ria.xroad.common.identifier.SecurityServerId;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.niis.xroad.common.managementrequest.model.ManagementRequestType;
import org.niis.xroad.cs.admin.api.dto.CertificateDetails;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode
public class ManagementRequestView {

    /**
     * @param systemDid  the SYSTEM DID registered by a SYSTEM DID registration request
     * @param dspBaseUrl the DSP base URL registered by the same request
     */
    public record SystemDidRegistrationValues(String systemDid, String dspBaseUrl) {
    }

    /**
     * @param entries the entries of a member DID registration request, in request order
     */
    public record MemberDidRegistrationValues(List<MemberDidRegistrationDetailsEntry> entries) {
    }

    /**
     * @param memberId   the encoded member identifier, such as {@code DEV:COM:222}
     * @param memberName the name of the registered member, {@code null} when the member is not registered
     * @param did        the DID as received
     * @param status     the stored result of the entry, {@code null} when no result is stored
     * @param reason     the cause within the result, {@code null} when the entry is stored or has no result
     */
    public record MemberDidRegistrationDetailsEntry(String memberId, String memberName, String did,
                                             MemberDidRegistrationRequest.Status status, String reason) {
    }

    private int id;
    private Origin origin;
    private String comments;
    private ManagementRequestType type;
    private Long securityServerIdentifierId;
    private Long requestProcessingId;
    private ManagementRequestStatus status;
    private String securityServerOwnerName;
    private SecurityServerId securityServerId;
    private String clientOwnerName;
    private String clientSubsystemName;
    private ClientId clientId;
    private byte[] authCert;
    private CertificateDetails certificateDetails;
    private String address;
    private Instant createdAt;
    private SystemDidRegistrationValues systemDidRegistration;
    private MemberDidRegistrationValues memberDidRegistration;
}
