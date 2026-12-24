package com.fashionstore.service;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.dao.*;
import com.fashionstore.integration.inventory.JdbcInventoryStockPort;
import com.fashionstore.model.InventoryItem;
import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

class ProductServiceTest {
    @Test
    void roundsHalfUpAndChecksBounds() {
        assertEquals("1.01", ProductService.price("1.005").toPlainString());
        assertEquals("0.00", ProductService.price("0.004").toPlainString());
        assertThrows(IllegalArgumentException.class, () -> ProductService.price("-0.001"));
        assertThrows(IllegalArgumentException.class, () -> ProductService.price("9999999999.995"));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
    void inventoryFailureRollsBackTheVariantAndStock() throws SQLException {
        String sku = "CAT-TEST-" + UUID.randomUUID();
        JdbcInventoryStockPort failingStock = new JdbcInventoryStockPort() {
            @Override
            public void create(Connection c, long variantId, String value) throws SQLException {
                super.create(c, variantId, value);
                InventoryItem item = new InventoryItemDAO().findByVariant(c, variantId);
                assertNotNull(item);
                assertEquals(variantId, item.variantId());
                assertEquals(1L, item.inventoryId());
                assertEquals(sku, item.sku());
                assertEquals(0, item.onHand());
                assertEquals(0, item.reserved());
                throw new SQLException("simulated stock failure", "P0001");
            }
        };
        SQLException error = assertThrows(SQLException.class, () -> CatalogDatabase.transaction(
                openTestDatabase(), c -> {
                    long category = new CategoryDAO().create(c, sku);
                    long product = new ProductDAO().create(c, category, sku, "");
                    return new ProductService(failingStock).createVariant(c, product, sku, "M", "Blue", "1.50");
                }));
        assertEquals("P0001", error.getSQLState());
        String sql = "SELECT (SELECT count(*) FROM product_variants WHERE sku = ?)"
                + " + (SELECT count(*) FROM inventory_items WHERE sku = ?)";
        try (Connection c = openTestDatabase(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sku);
            ps.setString(2, sku);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(0, rs.getLong(1));
            }
        }
    }

    private Connection openTestDatabase() throws SQLException {
        return DriverManager.getConnection(System.getenv("TEST_DB_URL"),
                System.getenv("TEST_DB_USERNAME"), System.getenv("TEST_DB_PASSWORD"));
    }
}
