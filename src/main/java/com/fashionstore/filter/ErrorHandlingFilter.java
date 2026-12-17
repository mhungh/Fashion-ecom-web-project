package com.fashionstore.filter;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fashionstore.exception.BusinessException;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ErrorHandlingFilter implements Filter {
    private static final Logger LOG = Logger.getLogger(ErrorHandlingFilter.class.getName());
    private static final ObjectMapper JSON = new ObjectMapper();

    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response);
        } catch (BusinessException e) {
            write((HttpServletResponse) response, e.status(), e.getMessage());
        } catch (JacksonException | IllegalArgumentException e) {
            write((HttpServletResponse) response, 400, "Malformed request");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Application request failed", e);
            write((HttpServletResponse) response, 500, "Internal server error");
        }
    }
    private void write(HttpServletResponse response, int status, String message) throws IOException {
        if (response.isCommitted()) return;
        response.reset();
        response.setHeader("Cache-Control", "no-store");
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JSON.writeValue(response.getOutputStream(), Map.of("error", message));
    }
}
