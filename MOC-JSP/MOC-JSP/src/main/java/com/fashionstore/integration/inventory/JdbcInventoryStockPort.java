package com.fashionstore.integration.inventory;

import com.fashionstore.dao.InventoryItemDAO;
import java.sql.*;

public class JdbcInventoryStockPort implements InventoryStockPort {
    private final InventoryItemDAO items = new InventoryItemDAO();

    @Override
    public void create(Connection c, long variantId, String sku) throws SQLException {
        items.createEmpty(c, variantId, sku);
    }

    public void rename(Connection c, long variantId, String sku) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE inventory_items SET sku = ?, updated_at = now() WHERE inventory_id = 1 AND variant_id = ?")) {
            ps.setString(1, sku);
            ps.setLong(2, variantId);
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Inventory item missing");
        }
    }

    public void removeEmpty(Connection c, long variantId) throws SQLException {
        String sql = "DELETE FROM inventory_items WHERE inventory_id = 1 AND variant_id = ? AND on_hand = 0 AND reserved = 0";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, variantId);
            if (ps.executeUpdate() != 1) throw new IllegalStateException("Inventory is missing or still contains stock");
        }
    }
}
