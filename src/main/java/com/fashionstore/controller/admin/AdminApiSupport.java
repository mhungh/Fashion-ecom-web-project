package com.fashionstore.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fashionstore.config.AppContextListener;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.exception.ForbiddenException;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.*;
import java.io.IOException;
import javax.sql.DataSource;

final class AdminApiSupport {
    static final ObjectMapper JSON = new ObjectMapper().registerModule(new JavaTimeModule());
    private AdminApiSupport() {}
    static DataSource dataSource(ServletContext context) {
        Object value = context.getAttribute(AppContextListener.DATA_SOURCE_KEY);
        if (!(value instanceof DataSource ds)) throw new IllegalStateException("DataSource unavailable");
        return ds;
    }
    static SessionUser actor(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object value = session == null ? null : session.getAttribute(SessionUser.SESSION_KEY);
        if (!(value instanceof SessionUser user)) throw new ForbiddenException("Trusted staff session required");
        return user;
    }
    static void json(HttpServletResponse response, Object value) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JSON.writeValue(response.getOutputStream(), value);
    }
}
