// Gói dao truy cập dữ liệu qua JDBC.
package com.fashionstore.dao;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL, kiểu thời gian có độ lệch múi giờ.
import com.fashionstore.model.Inventory;
import java.sql.*;
import java.time.OffsetDateTime;

// Đọc thông tin kho trung tâm, khác với DAO xử lý tồn từng SKU.
public final class InventoryDAO {
    // Truy vấn kho và danh sách mặt hàng bằng kết nối của bên gọi.
    public Inventory getCentral(Connection connection) throws SQLException {
        String sql = "SELECT id, name, created_at FROM inventories WHERE id = 1";
        Inventory inventory;
        // DAO chỉ đóng ResultSet và PreparedStatement, kết nối vẫn thuộc bên gọi.
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) return null;
            inventory = new Inventory(rs.getLong("id"), rs.getString("name"),
                    rs.getObject("created_at", OffsetDateTime.class));
        }
        // Truy vấn tiếp trên cùng kết nối sau khi đã đóng kết quả đầu tiên.
        inventory.setItems(new InventoryItemDAO().findAll(connection));
        return inventory;
    }
}
