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

package org.niis.xroad.ds.identityhub.claim;

import ee.ria.xroad.common.identifier.ClientId;

import org.eclipse.edc.identityhub.spi.authentication.ParticipantSecureTokenService;
import org.eclipse.edc.identityhub.spi.participantcontext.IdentityHubParticipantContextService;
import org.eclipse.edc.identityhub.spi.participantcontext.model.IdentityHubParticipantContext;
import org.eclipse.edc.spi.iam.TokenRepresentation;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.result.ServiceResult;
import org.niis.xroad.common.core.exception.XrdRuntimeException;
import org.niis.xroad.ds.identityhub.memberid.ParticipantMemberIdConfig;

import java.util.HashMap;
import java.util.Map;

/**
 * Decorator over the default {@link ParticipantSecureTokenService} that injects a signed
 * {@code xroadMemberClaim} JWS into the JWT claims of every token created through the
 * {@link ParticipantSecureTokenService} service, which in the IdentityHub are the tokens of
 * credential requests and of their status polls, both sent to the Issuer Service. The self-issued
 * tokens that the STS endpoint mints for DSP requests are built over the undecorated service instead
 * (see {@link XRoadClaimSignerExtension}), so they carry no claim.
 *
 * <p>The X-Road MemberId is read from {@link ParticipantMemberIdConfig} as a canonical
 * {@code INSTANCE/CLASS/CODE} string, parsed to a {@link ClientId}, and handed to the
 * {@link MemberClaimSigner} to produce a compact-serialised JWS. The JWS is then embedded under the {@value #CLAIM_KEY} claim of
 * the outer JWT.
 *
 * <p>If the member id is absent or malformed for a given participant context, the request
 * proceeds unchanged (the issuer-side attestation will then ERROR with {@code CLAIM_MISSING},
 * which surfaces the misconfiguration explicitly). If the participant context or the member id cannot be
 * read, or the claim cannot be signed, token creation fails instead, so a transient failure never yields a
 * token without the claim. A status poll of an open request then fails too, and is tried again at the next poll.
 */
public class XRoadClaimAwareSecureTokenService implements ParticipantSecureTokenService {

    /** JWT claim key the issuer-side attestation source reads. */
    public static final String CLAIM_KEY = "xroadMemberClaim";

    /** Standard JWT registered-claim name for the audience. */
    private static final String AUDIENCE_CLAIM = "aud";

    /** Number of segments in a canonical INSTANCE/CLASS/CODE member identifier. */
    private static final int MEMBER_ID_SEGMENT_COUNT = 3;

    private final ParticipantSecureTokenService delegate;
    private final IdentityHubParticipantContextService participantContextService;
    private final ParticipantMemberIdConfig memberIdConfig;
    private final MemberClaimSigner signer;
    private final Monitor monitor;

    public XRoadClaimAwareSecureTokenService(ParticipantSecureTokenService delegate,
                                             IdentityHubParticipantContextService participantContextService,
                                             ParticipantMemberIdConfig memberIdConfig,
                                             MemberClaimSigner signer,
                                             Monitor monitor) {
        this.delegate = delegate;
        this.participantContextService = participantContextService;
        this.memberIdConfig = memberIdConfig;
        this.signer = signer;
        this.monitor = monitor;
    }

    @Override
    public Result<TokenRepresentation> createToken(String participantContextId,
                                                   Map<String, String> claims,
                                                   String audience) {
        Result<Map<String, String>> enrichedClaims;
        try {
            enrichedClaims = withXRoadClaim(participantContextId, claims);
        } catch (XrdRuntimeException e) {
            return Result.failure("Failed to read the member id of participant context '"
                    + participantContextId + "': " + e.getMessage());
        }
        if (enrichedClaims.failed()) {
            return Result.failure(enrichedClaims.getFailureDetail());
        }
        return delegate.createToken(participantContextId, enrichedClaims.getContent(), audience);
    }

    private Result<Map<String, String>> withXRoadClaim(String participantContextId, Map<String, String> claims) {
        ServiceResult<IdentityHubParticipantContext> ctxResult =
                participantContextService.getParticipantContext(participantContextId);
        if (ctxResult.failed()) {
            String detail = "X-Road claim signer: failed to resolve participant context '"
                    + participantContextId + "': " + ctxResult.getFailureDetail();
            monitor.warning(detail);
            return Result.failure(detail);
        }
        IdentityHubParticipantContext ctx = ctxResult.getContent();
        String memberIdString = memberIdConfig.find(participantContextId).orElse(null);
        if (memberIdString == null || memberIdString.isBlank()) {
            monitor.debug("X-Road claim signer: participant context '"
                    + participantContextId + "' has no member id configured"
                    + " — passing through without xroadMemberClaim");
            return Result.success(claims);
        }
        ClientId memberClientId = parseMemberId(memberIdString);
        if (memberClientId == null) {
            monitor.warning("X-Road claim signer: participant context '" + participantContextId
                    + "' has malformed member id '" + memberIdString
                    + "' (expected INSTANCE/CLASS/CODE) — passing through without xroadMemberClaim");
            return Result.success(claims);
        }
        String audience = claims == null ? null : claims.get(AUDIENCE_CLAIM);
        Result<String> signed = signer.sign(memberClientId, ctx.getDid(), audience);
        if (signed.failed()) {
            String detail = "X-Road claim signer: signing failed for member '"
                    + memberIdString + "': " + signed.getFailureDetail();
            monitor.warning(detail);
            return Result.failure(detail);
        }
        Map<String, String> enriched = new HashMap<>(claims == null ? Map.of() : claims);
        enriched.put(CLAIM_KEY, signed.getContent());
        return Result.success(enriched);
    }

    /**
     * Parses a canonical {@code INSTANCE/CLASS/CODE} string into a member-level {@link ClientId}.
     * Returns {@code null} on any malformed input (wrong segment count, blank segment).
     */
    private static ClientId parseMemberId(String memberId) {
        String[] parts = memberId.split("/", -1);
        if (parts.length != MEMBER_ID_SEGMENT_COUNT) {
            return null;
        }
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                return null;
            }
        }
        return ClientId.Conf.create(parts[0], parts[1], parts[2]);
    }
}
