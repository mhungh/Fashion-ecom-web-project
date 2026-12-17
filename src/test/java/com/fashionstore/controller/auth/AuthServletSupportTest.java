package com.fashionstore.controller.auth;

import com.fashionstore.dto.SessionUser;
import com.fashionstore.dto.CustomerSession;
import com.fashionstore.enums.StaffRole;
import java.util.HashMap;
import java.util.Map;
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

    @Test void mixedPrincipalsFailClosed() {
        Map<String,Object> attrs=new HashMap<>();
        HttpSession session=(HttpSession)Proxy.newProxyInstance(HttpSession.class.getClassLoader(),new Class<?>[]{HttpSession.class},
                (p,m,a)->m.getName().equals("getAttribute")?attrs.get(a[0]):null);
        HttpServletRequest r=(HttpServletRequest)Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),new Class<?>[]{HttpServletRequest.class},
                (p,m,a)->m.getName().equals("getSession")?session:null);
        attrs.put(CustomerSession.SESSION_KEY,new CustomerSession(1,"customer@example.invalid","Customer",1));
        assertEquals(1,AuthServletSupport.getCustomerId(r));
        attrs.put(SessionUser.SESSION_KEY,new SessionUser(2,2,StaffRole.ADMIN,1));
        assertEquals(0,AuthServletSupport.getUserId(r));
        assertNull(AuthServletSupport.staff(r));assertNull(AuthServletSupport.customer(r));
        attrs.remove(CustomerSession.SESSION_KEY);
        assertEquals(2,AuthServletSupport.getUserId(r));
        assertEquals(0,AuthServletSupport.getCustomerId(r));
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
