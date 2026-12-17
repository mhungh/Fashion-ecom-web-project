package com.fashionstore.controller.auth;

import com.fashionstore.dto.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import static org.junit.jupiter.api.Assertions.*;

class AuthServletSupportTest {
    @Test void csrfTokenAndOrigin() {
        String token = AuthServletSupport.createCsrfToken();
        assertEquals(64, token.length());
        assertNotEquals(token, AuthServletSupport.createCsrfToken());
        assertTrue(AuthServletSupport.validCsrf(request(token, token, "https://shop.example", true)));
        assertTrue(AuthServletSupport.validCsrf(request(token, token, null, true)));
        assertTrue(AuthServletSupport.validCsrf(request(token, token, "https://shop.example", false)));
        assertFalse(AuthServletSupport.validCsrf(request(token, "wrong", "https://shop.example", true)));
        assertFalse(AuthServletSupport.validCsrf(request(token, token, "https://evil.example", true)));
        assertFalse(AuthServletSupport.validCsrf(request(token, null, null, true)));
    }

    private static HttpServletRequest request(String expected, String supplied, String origin, boolean header) {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class}, (p, method, args) ->
                        method.getName().equals("getAttribute") && SessionUser.CSRF_KEY.equals(args[0]) ? expected : null);
        return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class}, (p, method, args) -> switch (method.getName()) {
                    case "getSession" -> session;
                    case "getHeader" -> "Origin".equals(args[0]) ? origin : header ? supplied : null;
                    case "getParameter" -> header ? null : supplied;
                    case "getServerName" -> "shop.example";
                    case "getScheme" -> "https";
                    case "getServerPort" -> 443;
                    default -> null;
                });
    }
}
