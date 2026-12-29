// Gói dao truy cập dữ liệu qua JDBC.
package com.fashionstore.dao;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL, kiểu thời gian có độ lệch múi giờ.
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.OrderStatusHistory;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

// Chỉ thêm mốc mới và đọc lại lịch sử chuyển trạng thái đơn.
public final class OrderStatusHistoryDAO {
    // Ghi trạng thái trước và sau cùng người thao tác, lý do.
    public void append(Connection c, long orderId, OrderStatus from, OrderStatus to,
                       // Nhận người thực hiện và lý do để sau này giải thích được lần đổi trạng thái.
                       Long actorId, String reason) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Mỗi lần chuyển trạng thái tạo một bản ghi riêng.
                "INSERT INTO order_status_history(order_id,from_status,to_status,changed_by_staff_id,reason) " +
                        // Năm tham số theo thứ tự các cột trên.
                        "VALUES(?,?,?,?,?)")) {
            // Liên kết lịch sử với đơn hàng.
            ps.setLong(1, orderId);
            // Khi tạo đơn chưa có trạng thái nguồn nên lưu NULL.
            if (from == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, from.name());
            // Trạng thái đích luôn có giá trị.
            ps.setString(3, to.name());
            // Checkout tự tạo đơn thì chưa có nhân viên, còn thao tác staff ghi ID thật.
            if (actorId == null) ps.setNull(4, Types.BIGINT); else ps.setLong(4, actorId);
            // Lưu lời giải thích cho thay đổi.
            ps.setString(5, reason);
            // Báo lỗi để rollback nếu không ghi đúng một mốc lịch sử.
            if (ps.executeUpdate() != 1) throw new SQLException("History insert affected unexpected rows");
        }
    }

    // Dựng lại diễn biến của một đơn theo thời gian.
    public List<OrderStatusHistory> findByOrder(Connection c, long orderId) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Chọn đủ trạng thái, người thực hiện, lý do và thời điểm.
                "SELECT id,order_id,from_status,to_status,changed_by_staff_id,reason,changed_at " +
                        // Khi hai mốc trùng thời gian thì dùng ID để xác định thứ tự.
                        "FROM order_status_history WHERE order_id=? ORDER BY changed_at,id")) {
            // Chỉ lấy lịch sử của đơn được yêu cầu.
            ps.setLong(1, orderId);
            // Chạy truy vấn và tự đóng tập kết quả sau khi đọc.
            try (ResultSet rs = ps.executeQuery()) {
                // Tạo danh sách rỗng để gom kết quả theo thứ tự SQL.
                List<OrderStatusHistory> result = new ArrayList<>();
                // Tiến con trỏ qua từng lần thay đổi.
                while (rs.next()) {
                    // Trạng thái đầu tiên có thể không có giá trị trước đó.
                    String from = rs.getString("from_status");
                    // Đọc ID nhân viên dưới dạng số nguyên dài.
                    long actor = rs.getLong("changed_by_staff_id");
                    // Phải kiểm tra NULL trước khi đọc cột tiếp theo.
                    boolean actorNull = rs.wasNull();
                    // Khởi tạo bản ghi lịch sử bằng ID và ID đơn.
                    result.add(new OrderStatusHistory(rs.getLong("id"), rs.getLong("order_id"),
                            // Chỉ đổi sang enum khi có trạng thái nguồn.
                            from == null ? null : OrderStatus.valueOf(from),
                            // Đổi trạng thái đích từ chuỗi thành enum Java.
                            OrderStatus.valueOf(rs.getString("to_status")),
                            // Phục hồi người thực hiện có thể null và lý do.
                            actorNull ? null : actor, rs.getString("reason"),
                            // Nạp thời gian phát sinh kèm độ lệch múi giờ.
                            rs.getObject("changed_at", OffsetDateTime.class)));
                }
                // Trả danh sách, có thể rỗng nếu truy vấn không tìm thấy dòng nào.
                return result;
            }
        }
    }
}
