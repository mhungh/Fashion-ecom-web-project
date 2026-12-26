package com.fashionstore.filter;

import com.fashionstore.dto.SessionUser;
import com.fashionstore.enums.StaffRole;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Set;

public final class AuthorizationFilter implements Filter {
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        SessionUser user = (SessionUser) request.getAttribute(SessionUser.SESSION_KEY);
        Set<StaffRole> allowed = rolesFor(http.getServletPath());
        if (user == null || !allowed.contains(user.role())) {
            HttpServletResponse out = (HttpServletResponse) response;
            out.setStatus(HttpServletResponse.SC_FORBIDDEN);
            out.setContentType("application/json");
            out.getWriter().write("{\"error\":\"Insufficient staff permission\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    static Set<StaffRole> rolesFor(String path) {
        if (path.equals("/api/admin/home")) return Set.of(StaffRole.ADMIN,StaffRole.SALES_STAFF,StaffRole.INVENTORY_STAFF);
        if (path.equals("/api/admin/accounts/view")) return Set.of(StaffRole.ADMIN);
        if (path.equals("/api/admin/inventory") || path.equals("/api/admin/inventory/view"))
            return Set.of(StaffRole.ADMIN, StaffRole.INVENTORY_STAFF);
        if (path.equals("/api/admin/coupons")) return Set.of(StaffRole.ADMIN);
        if (path.equals("/api/admin/orders") || path.equals("/api/admin/orders/view") || path.equals("/api/admin/payments"))
            return Set.of(StaffRole.ADMIN, StaffRole.SALES_STAFF);
        if (path.equals("/api/admin/shipments"))
            return Set.of(StaffRole.ADMIN, StaffRole.SALES_STAFF, StaffRole.INVENTORY_STAFF);
        if (Set.of("/api/admin/categories", "/api/admin/products", "/api/admin/variants",
                "/api/admin/product-images", "/api/admin/catalog/view").contains(path))
            return Set.of(StaffRole.ADMIN);
        if (path.equals("/api/admin/customers") || path.equals("/api/admin/staff"))
            return Set.of(StaffRole.ADMIN);
        return Set.of(); // fail closed for any future admin endpoint accidentally covered by this filter
    }
}
