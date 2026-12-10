package com.fashionstore.filter;

import com.fashionstore.dto.SessionUser;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

public final class AuthenticationFilter implements Filter {
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        Object principal = http.getSession(false) == null ? null
                : http.getSession(false).getAttribute(SessionUser.SESSION_KEY);
        if (!(principal instanceof SessionUser)) {
            HttpServletResponse out = (HttpServletResponse) response;
            out.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.setContentType("application/json");
            out.getWriter().write("{\"error\":\"Authentication required\"}");
            return;
        }
        request.setAttribute(SessionUser.SESSION_KEY, principal);
        chain.doFilter(request, response);
    }
}
