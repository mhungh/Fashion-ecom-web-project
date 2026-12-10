package com.fashionstore.filter;

import com.fashionstore.dto.SessionUser;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class CsrfFilter implements Filter {
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        if (isSafe(http.getMethod())) { chain.doFilter(request, response); return; }
        HttpSession session = http.getSession(false);
        Object expected = session == null ? null : session.getAttribute(SessionUser.CSRF_KEY);
        String supplied = http.getHeader("X-CSRF-Token");
        if (!(expected instanceof String token) || supplied == null || !constantTime(token, supplied)
                || !sameOriginIfPresent(http)) {
            HttpServletResponse out = (HttpServletResponse) response;
            out.setStatus(HttpServletResponse.SC_FORBIDDEN);
            out.setContentType("application/json");
            out.getWriter().write("{\"error\":\"CSRF validation failed\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isSafe(String method) {
        return "GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method);
    }
    private boolean constantTime(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
    private boolean sameOriginIfPresent(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin == null) return true;
        StringBuilder expected = new StringBuilder(request.getScheme()).append("://").append(request.getServerName());
        int port = request.getServerPort();
        if (!(port == 80 && "http".equals(request.getScheme()))
                && !(port == 443 && "https".equals(request.getScheme()))) expected.append(':').append(port);
        return expected.toString().equals(origin);
    }
}
