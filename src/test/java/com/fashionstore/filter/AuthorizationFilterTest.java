package com.fashionstore.filter;

import com.fashionstore.enums.StaffRole;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class AuthorizationFilterTest {
    @Test void orderViewMatchesOrderApi() {
        assertEquals(Set.of(StaffRole.ADMIN, StaffRole.SALES_STAFF),
                AuthorizationFilter.rolesFor("/api/admin/orders/view"));
        assertTrue(AuthorizationFilter.rolesFor("/api/admin/orders/view/extra").isEmpty());
    }

    @Test void explicitEndpointsAndFailClosed() {
        assertEquals(Set.of(StaffRole.ADMIN, StaffRole.INVENTORY_STAFF),
                AuthorizationFilter.rolesFor("/api/admin/inventory/view"));
        assertEquals(Set.of(StaffRole.ADMIN, StaffRole.SALES_STAFF),
                AuthorizationFilter.rolesFor("/api/admin/orders"));
        assertEquals(Set.of(StaffRole.ADMIN, StaffRole.SALES_STAFF, StaffRole.INVENTORY_STAFF),
                AuthorizationFilter.rolesFor("/api/admin/shipments"));
        assertEquals(AuthorizationFilter.rolesFor("/api/admin/shipments"),
                AuthorizationFilter.rolesFor("/api/admin/shipments/view"));
        assertEquals(Set.of(StaffRole.ADMIN), AuthorizationFilter.rolesFor("/api/admin/staff"));
        assertEquals(Set.of(StaffRole.ADMIN), AuthorizationFilter.rolesFor("/api/admin/customers"));
        assertTrue(AuthorizationFilter.rolesFor("/api/admin/inventory-other").isEmpty());
        assertTrue(AuthorizationFilter.rolesFor("/api/admin/new-endpoint").isEmpty());
        assertEquals(Set.of(StaffRole.ADMIN),AuthorizationFilter.rolesFor("/api/admin/coupons"));
        assertEquals(Set.of(StaffRole.ADMIN,StaffRole.SALES_STAFF),AuthorizationFilter.rolesFor("/api/admin/payments"));
        for (String route : Set.of("/api/admin/categories","/api/admin/products","/api/admin/variants",
                "/api/admin/product-images","/api/admin/catalog/view")) {
            assertEquals(Set.of(StaffRole.ADMIN), AuthorizationFilter.rolesFor(route));
        }
        assertTrue(AuthorizationFilter.rolesFor("/api/admin/products-unknown").isEmpty());
        assertEquals(Set.of(StaffRole.ADMIN,StaffRole.SALES_STAFF,StaffRole.INVENTORY_STAFF),AuthorizationFilter.rolesFor("/api/admin/home"));
        assertEquals(Set.of(StaffRole.ADMIN),AuthorizationFilter.rolesFor("/api/admin/accounts/view"));
    }
}
