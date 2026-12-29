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
        // Kho trung tâm có ID cố định bằng 1; chỉ lấy khóa, tên và ngày tạo.
        String sql = "SELECT id, name, created_at FROM inventories WHERE id = 1";
        // Giữ đối tượng kho để gắn tồn sau khi đóng tập kết quả đầu tiên.
        Inventory inventory;
        // DAO chỉ đóng ResultSet và PreparedStatement, kết nối vẫn thuộc bên gọi.
        try (PreparedStatement ps = connection.prepareStatement(sql);
             // Thực thi truy vấn và đặt tập kết quả trong khối tự đóng.
             ResultSet rs = ps.executeQuery()) {
            // Không có dòng đầu tiên nghĩa là chưa tìm thấy kho trung tâm.
            if (!rs.next()) return null;
            // Dùng khóa và tên của dòng vừa đọc để dựng đối tượng kho.
            inventory = new Inventory(rs.getLong("id"), rs.getString("name"),
                    // Đọc ngày tạo kèm độ lệch múi giờ để giữ đúng thời điểm.
                    rs.getObject("created_at", OffsetDateTime.class));
        }
        // Truy vấn tiếp trên cùng kết nối sau khi đã đóng kết quả đầu tiên.
        inventory.setItems(new InventoryItemDAO().findAll(connection));
        // Trả kho đã có thông tin chung và danh sách tồn.
        return inventory;
    }
}
