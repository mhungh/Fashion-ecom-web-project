// Đặt lớp truy cập nhật ký điều chỉnh tồn vào gói DAO.
package com.fashionstore.dao;

// Dùng JDBC để lưu nhật ký, UUID để nhận diện yêu cầu và kiểu thời gian để hiển thị lịch sử.
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Ghi nhớ các yêu cầu điều chỉnh tồn đã xử lý. */
public final class InventoryAdjustmentDAO {
    /** Trả false khi requestId đã tồn tại. Hai yêu cầu cùng mã gửi đồng thời sẽ chờ nhau tại khóa chính. */
    public boolean insert(Connection c, UUID requestId, long variantId, int delta, Long staffId, String reason) throws SQLException {
        // Chuẩn bị câu ghi bằng kết nối của giao dịch điều chỉnh kho.
        try (PreparedStatement ps = c.prepareStatement(
                // Ghi mã yêu cầu cùng biến thể, chênh lệch, người chỉnh và lý do.
                "INSERT INTO inventory_adjustment_requests(request_id,variant_id,delta,staff_id,reason) VALUES (?,?,?,?,?) " +
                        // Nếu mã đã tồn tại thì bỏ qua lần ghi lặp.
                        "ON CONFLICT (request_id) DO NOTHING")) {
            // Gắn mã yêu cầu, ID biến thể và chênh lệch theo đúng thứ tự dấu hỏi.
            ps.setObject(1, requestId); ps.setLong(2, variantId); ps.setInt(3, delta);
            // Gắn ID nhân viên kiểu BIGINT có thể rỗng và lý do điều chỉnh.
            ps.setObject(4, staffId, Types.BIGINT); ps.setString(5, reason);
            // Chỉ trả true khi lệnh thực sự thêm một bản ghi mới.
            return ps.executeUpdate() == 1;
        }
    }

    /** Kiểm tra lần gửi lại có đúng nội dung của lần đầu hay không. */
    public boolean matches(Connection c, UUID requestId, long variantId, int delta, Long staffId, String reason) throws SQLException {
        // Chuẩn bị phép đối chiếu yêu cầu gửi lại với dữ liệu đã ghi.
        try (PreparedStatement ps = c.prepareStatement(
                // So khớp mã yêu cầu, biến thể và chênh lệch trước.
                "SELECT 1 FROM inventory_adjustment_requests WHERE request_id=? AND variant_id=? AND delta=? " +
                        // So cả người chỉnh và lý do; hai giá trị NULL được tính là khớp nhau.
                        "AND staff_id IS NOT DISTINCT FROM ? AND reason IS NOT DISTINCT FROM ?")) {
            // Gắn mã yêu cầu, ID biến thể và chênh lệch theo đúng thứ tự dấu hỏi.
            ps.setObject(1, requestId); ps.setLong(2, variantId); ps.setInt(3, delta);
            // Gắn ID nhân viên kiểu BIGINT có thể rỗng và lý do điều chỉnh.
            ps.setObject(4, staffId, Types.BIGINT); ps.setString(5, reason);
            // Có dòng kết quả nghĩa là tất cả trường của hai lần gửi đều khớp.
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Một lần điều chỉnh đã ghi nhận. staff và reason là null với dữ liệu cũ trước V012. */
    public record Entry(OffsetDateTime createdAt, String sku, int delta, String staff, String reason) {
        // Dùng chung mẫu ngày/tháng/năm và giờ 24 giờ cho giao diện.
        private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                // Đổi sang giờ Việt Nam khi định dạng để các máy chủ hiển thị thống nhất.
                .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

        // Loại thuộc tính hiển thị này khỏi JSON; JSP vẫn đọc được getter.
        @JsonIgnore
        // Cung cấp chuỗi thời gian đã định dạng cho JSP.
        public String getCreatedAtDisplay() {
            // Nếu thiếu thời điểm thì hiển thị chuỗi rỗng, còn lại dùng định dạng đã khai báo.
            return createdAt == null ? "" : DISPLAY_TIME.format(createdAt);
        }

        // Các getter cung cấp SKU, chênh lệch, người chỉnh và lý do cho EL.
        public String getSku() { return sku; }
        // Các getter cho JSP đọc thuộc tính bằng EL; mã Java cũng có thể gọi trực tiếp.
        public int getDelta() { return delta; }
        public String getStaff() { return staff; }
        public String getReason() { return reason; }
    }

    /** Các lần điều chỉnh gần nhất, mới trước. */
    public List<Entry> recent(Connection c, int limit) throws SQLException {
        // Lấy thời điểm, SKU, chênh lệch, email và lý do từ nhật ký điều chỉnh.
        // Nối biến thể để biết SKU; nối trái với tài khoản để vẫn thấy dòng chưa có người chỉnh.
        // Xếp lần mới trước, dùng mã yêu cầu khi trùng giờ rồi giới hạn số dòng.
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT a.created_at, v.sku, a.delta, u.email, a.reason
                FROM inventory_adjustment_requests a
                JOIN product_variants v ON v.id=a.variant_id
                LEFT JOIN users u ON u.id=a.staff_id
                ORDER BY a.created_at DESC, a.request_id LIMIT ?
                """)) {
            // Gắn số lần điều chỉnh tối đa cần hiển thị.
            ps.setInt(1, limit);
            // Đọc các dòng lịch sử trong tập kết quả tự đóng.
            try (ResultSet rs = ps.executeQuery()) {
                // Chuẩn bị danh sách giữ nguyên thứ tự của truy vấn.
                List<Entry> result = new ArrayList<>();
                // Mỗi dòng tạo một mục lịch sử, bắt đầu với thời điểm và SKU.
                while (rs.next()) result.add(new Entry(rs.getObject(1, OffsetDateTime.class), rs.getString(2),
                        // Hoàn tất mục bằng chênh lệch, email người chỉnh và lý do.
                        rs.getInt(3), rs.getString(4), rs.getString(5)));
                // Trả danh sách để giao diện hiển thị lịch sử gần nhất.
                return result;
            }
        }
    }
}
