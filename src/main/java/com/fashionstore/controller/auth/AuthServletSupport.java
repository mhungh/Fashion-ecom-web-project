
package com.fashionstore.controller.auth;

import com.fashionstore.dto.CustomerSession;
import com.fashionstore.dto.SessionUser;
import com.fashionstore.model.*;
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

    public static CustomerSession customer(HttpServletRequest request) {
        HttpSession session=request.getSession(false);
        if(session==null||session.getAttribute(SessionUser.SESSION_KEY)!=null)return null;
        return session.getAttribute(CustomerSession.SESSION_KEY) instanceof CustomerSession c?c:null;
    }

    public static SessionUser staff(HttpServletRequest request) {
        HttpSession session=request.getSession(false);
        if(session==null||session.getAttribute(CustomerSession.SESSION_KEY)!=null)return null;
        return session.getAttribute(SessionUser.SESSION_KEY) instanceof SessionUser s?s:null;
    }

    public static long getUserId(HttpServletRequest request) {
        CustomerSession c=customer(request);
        SessionUser s=staff(request);
        return c!=null?c.customerId():s!=null?s.userId():0;
    }

    public static long getCustomerId(HttpServletRequest request) {
        CustomerSession c=customer(request);
        return c==null?0:c.customerId();
    }

    public static void establishSession(HttpServletRequest request,User user) {
        if(!(user instanceof Customer)&&!(user instanceof Staff))throw new IllegalArgumentException("Invalid user type");
        HttpSession old=request.getSession(false);
        if(old!=null)old.invalidate();
        HttpSession session=request.getSession(true);
        session.setMaxInactiveInterval(30*60);
        session.setAttribute(SessionUser.CSRF_KEY,createCsrfToken());
        if(user instanceof Customer c){
            session.setAttribute(CustomerSession.SESSION_KEY,new CustomerSession(c.getId(),c.getEmail(),c.getFullName(),c.getAuthVersion()));
        }else if(user instanceof Staff s){
            session.setAttribute(SessionUser.SESSION_KEY,new SessionUser(s.getId(),s.getId(),s.getRole(),s.getAuthVersion()));
        }
    }

    /** Navigation hints only; protected paths still validate DB session/role. */
    public static void navigation(HttpServletRequest request) {
        request.setAttribute("isCustomer",customer(request)!=null);
        SessionUser staff=staff(request);
        request.setAttribute("isStaff",staff!=null);
        // Menu quản trị dựa vào vai trò để chỉ hiện mục được phép mở.
        if(staff!=null)request.setAttribute("staffRole",staff.role());
    }

    public static boolean htmlForm(HttpServletRequest request){return "1".equals(request.getParameter("view"));}
    public static boolean textMode(HttpServletRequest request){return "text".equals(request.getParameter("format"));}
    public static boolean tokenMode(HttpServletRequest request){return "token".equals(request.getParameter("format"));}
}
