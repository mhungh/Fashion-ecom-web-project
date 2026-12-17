package com.fashionstore.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.exception.ForbiddenException;
import jakarta.servlet.http.*;
import java.io.IOException;

final class AdminApiSupport {
    static final ObjectMapper JSON = new ObjectMapper().registerModule(new JavaTimeModule());
    private AdminApiSupport() {}
    static SessionUser actor(HttpServletRequest request) {
        // The AuthenticationFilter is the single source of the verified staff principal.
        Object value = request.getAttribute(SessionUser.SESSION_KEY);
        if (!(value instanceof SessionUser user)) throw new ForbiddenException("Trusted staff session required");
        return user;
    }
    static void json(HttpServletResponse response, Object value) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JSON.writeValue(response.getOutputStream(), value);
    }
}
