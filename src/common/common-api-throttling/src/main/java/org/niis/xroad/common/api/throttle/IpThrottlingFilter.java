/*
 *  The MIT License
 *  Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 *  Copyright (c) 2018 Estonian Information System Authority (RIA),
 *  Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 *  Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in
 *  all copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 *  THE SOFTWARE.
 */
package org.niis.xroad.common.api.throttle;

import com.google.common.util.concurrent.UncheckedExecutionException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import static org.niis.xroad.common.api.throttle.IpRateLimiter.HTTP_STATUS_TOO_MANY_REQUESTS;
import static org.niis.xroad.common.api.throttle.IpRateLimiter.TOO_MANY_REQUESTS_BODY;
import static org.niis.xroad.common.api.throttle.IpRateLimiter.TOO_MANY_REQUESTS_CONTENT_TYPE;

/**
 * Servlet adapter that rate-limits requests with an {@link IpRateLimiter}.
 */
public class IpThrottlingFilter implements Filter {
    public static final String[] ADMIN_UI_PATTERNS = {"/login", "/logout", "/api/*"};

    private final IpThrottlingFilterConfig ipThrottlingFilterConfig;
    private final IpRateLimiter rateLimiter;

    public IpThrottlingFilter(IpThrottlingFilterConfig properties) {
        this.ipThrottlingFilterConfig = properties;
        this.rateLimiter = new IpRateLimiter(properties);
    }

    @Override
    public void doFilter(ServletRequest servletRequest,
                         ServletResponse servletResponse,
                         FilterChain filterChain) throws IOException, ServletException {

        if (!ipThrottlingFilterConfig.isRateLimitEnabled()) {
            filterChain.doFilter(servletRequest, servletResponse);
            return;
        }

        final boolean allowed;
        try {
            allowed = rateLimiter.tryAcquire(servletRequest.getRemoteAddr());
        } catch (UncheckedExecutionException e) {
            throw new ServletException("Rate limit failure", e);
        }

        if (allowed) {
            filterChain.doFilter(servletRequest, servletResponse);
        } else if (servletResponse instanceof HttpServletResponse httpResponse) {
            httpResponse.setContentType(TOO_MANY_REQUESTS_CONTENT_TYPE);
            httpResponse.setCharacterEncoding("UTF-8");
            httpResponse.addHeader("Connection", "close");
            httpResponse.setStatus(HTTP_STATUS_TOO_MANY_REQUESTS);
            httpResponse.getWriter().append(TOO_MANY_REQUESTS_BODY);
        }
    }
}
