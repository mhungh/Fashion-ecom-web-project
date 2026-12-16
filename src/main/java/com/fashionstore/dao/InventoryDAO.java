package com.fashionstore.dao;

import com.fashionstore.model.Inventory;
import java.sql.*;
import java.time.OffsetDateTime;

public final class InventoryDAO {
    public Inventory getCentral(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, name, created_at FROM inventories WHERE id = 1");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) return null;
            Inventory inventory = new Inventory(rs.getLong("id"), rs.getString("name"),
                    rs.getObject("created_at", OffsetDateTime.class));
            inventory.setItems(new InventoryItemDAO().findAll(connection));
            return inventory;
        }
    }
}
