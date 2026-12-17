
package com.fashionstore.controller.auth;

import com.fashionstore.dto.CustomerSession;
import com.fashionstore.dto.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class AuthServletSupport {

    private static final SecureRandom RANDOM = new SecureRandom();

    private AuthServletSupport() {
    }

    public static String createCsrfToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public static String getCsrfToken(HttpServletRequest request) {
        HttpSession session = request.getSession();

        synchronized (session) {
            String token = (String) session.getAttribute(SessionUser.CSRF_KEY);

            if (token == null) {
                token = createCsrfToken();
                session.setAttribute(SessionUser.CSRF_KEY, token);
            }

            return token;
        }
    }

    public static boolean validCsrf(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return false;
        }

        String expected = (String) session.getAttribute(SessionUser.CSRF_KEY);
        String actual = request.getHeader("X-CSRF-Token");

        if (actual == null) {
            actual = request.getParameter("csrfToken");
        }

        return expected != null && actual != null && sameOriginIfPresent(request)
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    /** Only trust the scheme/host/port configured by the Servlet container. */
    public static boolean sameOriginIfPresent(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin == null) return true; // token validation remains mandatory
        String host = request.getServerName();
        if (host.contains(":") && !host.startsWith("[")) host = "[" + host + "]";
        String scheme = request.getScheme();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
        String expected = scheme + "://" + host + (defaultPort ? "" : ":" + port);
        return expected.equals(origin);
    }

    public static long getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return 0;
        }

        Object customer = session.getAttribute(CustomerSession.SESSION_KEY);

        if (customer instanceof CustomerSession principal) {
            return principal.customerId();
        }

        Object staff = session.getAttribute(SessionUser.SESSION_KEY);

        if (staff instanceof SessionUser principal) {
            return principal.userId();
        }

        return 0;
    }

    public static long getCustomerId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session != null && session.getAttribute(CustomerSession.SESSION_KEY)
                instanceof CustomerSession customer) {
            return customer.customerId();
        }

        return 0;
    }
}
