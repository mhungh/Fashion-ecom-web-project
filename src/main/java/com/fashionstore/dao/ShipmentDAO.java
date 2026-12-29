// Gói dao truy cập dữ liệu qua JDBC.
package com.fashionstore.dao;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL, kiểu thời gian có độ lệch múi giờ.
import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.model.Shipment;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

// Đọc và ghi vận đơn; Shipment kiểm tra chuyển trạng thái, service điều phối tác động liên bảng.
public final class ShipmentDAO {
    // Danh sách cột dùng chung khi đọc theo ID, theo đơn hoặc lấy danh sách.
    private static final String COLUMNS =
            // Lấy các trường của vận đơn; tiền tố s phân biệt với cột cùng tên của đơn.
            "s.id,s.order_id,s.carrier,s.tracking_number,s.status,s.shipped_at,s.delivered_at,s.updated_at,"
            // Bổ sung mã đơn và tên người nhận để nhân viên nhận diện đúng kiện hàng.
            + "o.order_number,o.recipient_name";
    // Nối mỗi vận đơn với đơn hàng của nó qua khóa ngoại order_id.
    private static final String TABLES = "shipments s JOIN orders o ON o.id=s.order_id";
    // Dùng chung phần SELECT và JOIN để mọi phép đọc trả đủ cột cho hàm map.
    private static final String SELECT = "SELECT " + COLUMNS + " FROM " + TABLES;

    // Trả ID của vận đơn vừa tạo cho dịch vụ.
    public long insert(Connection c, long orderId, String carrier, String tracking) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Vận đơn mới luôn bắt đầu ở PENDING, chưa xuất hàng.
                "INSERT INTO shipments(order_id,carrier,tracking_number,status) VALUES(?,?,?,'PENDING') RETURNING id")) {
            // Liên kết đơn cha với hãng vận chuyển và mã theo dõi.
            ps.setLong(1, orderId); ps.setString(2, carrier); ps.setString(3, tracking);
            // Đọc cột đầu tiên của dòng RETURNING để lấy ID mới.
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }

    // Tìm theo khóa chính của vận đơn.
    public Shipment findById(Connection c, long id) throws SQLException {
        // Dùng tham số thay cho ghép ID vào chuỗi SQL.
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE s.id=?")) {
            // Gắn mã vận đơn nội bộ.
            ps.setLong(1, id);
            // Nếu có dòng đầu tiên thì đổi thành đối tượng Java, nếu không thì trả null.
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    // Tìm vận đơn tương ứng khi biết mã đơn hàng.
    public Shipment findByOrder(Connection c, long orderId) throws SQLException {
        // Lọc theo order_id vì hai loại ID có thể khác nhau.
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE s.order_id=?")) {
            // Gắn ID đơn cha.
            ps.setLong(1, orderId);
            // Nếu có dòng đầu tiên thì đổi thành đối tượng Java, nếu không thì trả null.
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    // Lấy các vận đơn mới cập nhật để nhân viên theo dõi.
    public List<Shipment> findRecent(Connection c, int limit) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Sắp xếp mới trước, dùng ID khi trùng thời gian.
                SELECT + " ORDER BY s.updated_at DESC,s.id DESC LIMIT ?")) {
            // Giới hạn số dòng trả về.
            ps.setInt(1, limit);
            // Chạy truy vấn và tự đóng tập kết quả sau khi đọc.
            try (ResultSet rs = ps.executeQuery()) {
                // Tạo danh sách rỗng để gom kết quả theo thứ tự SQL.
                List<Shipment> result = new ArrayList<>();
                // Duyệt từng dòng và chuyển thành đối tượng bằng hàm map.
                while (rs.next()) result.add(map(rs));
                // Trả danh sách, có thể rỗng nếu truy vấn không tìm thấy dòng nào.
                return result;
            }
        }
    }

    // Ghi trạng thái mới nếu trạng thái hiện tại vẫn khớp.
    public boolean transition(Connection c, long id, ShipmentStatus from, ShipmentStatus to) throws SQLException {
        // Khi xuất, COALESCE giữ giờ xuất cũ nếu đã có, nếu chưa thì lấy giờ hiện tại.
        String times = to == ShipmentStatus.SHIPPED ? ", shipped_at=COALESCE(shipped_at,now())"
                // Chỉ ghi giờ giao khi DELIVERED. Các bước khác để nguyên hai mốc.
                : to == ShipmentStatus.DELIVERED ? ", delivered_at=now()" : "";
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Nối đoạn SQL cố định đã chọn ở trên rồi kiểm tra ID và trạng thái cũ.
                "UPDATE shipments SET status=?,updated_at=now()" + times + " WHERE id=? AND status=?")) {
            // Gắn trạng thái đích, ID vận đơn và trạng thái nguồn.
            ps.setString(1, to.name()); ps.setLong(2, id); ps.setString(3, from.name());
            // Trả false nếu bản ghi đã đổi trong lúc xử lý.
            return ps.executeUpdate() == 1;
        }
    }

    // Chuyển một bản ghi thành đối tượng Shipment.
    private Shipment map(ResultSet rs) throws SQLException {
        // Lấy khóa vận đơn, đơn cha và hãng vận chuyển.
        return new Shipment(rs.getLong("id"), rs.getLong("order_id"), rs.getString("carrier"),
                // Nạp mã theo dõi và chuyển chuỗi sang enum.
                rs.getString("tracking_number"), ShipmentStatus.valueOf(rs.getString("status")),
                // Thời điểm xuất có thể null nếu còn chờ.
                rs.getObject("shipped_at", OffsetDateTime.class),
                // Thời điểm giao chỉ có sau khi giao thành công.
                rs.getObject("delivered_at", OffsetDateTime.class),
                // Thời điểm sửa gần nhất dùng cho sắp xếp danh sách.
                rs.getObject("updated_at", OffsetDateTime.class), rs.getString("order_number"), rs.getString("recipient_name"));
    }

    // Tìm vận đơn theo trạng thái và từ khóa, trả một trang kèm tổng số.
    public com.fashionstore.dto.PageResult<Shipment> search(Connection c, ShipmentStatus status, String keyword,
                                                            // Nhận số trang và số vận đơn tối đa trên mỗi trang.
                                                            int page, int size) throws SQLException {
        // Gom điều kiện và tham số để truy vấn đếm và đọc dùng cùng bộ lọc.
        SearchSql sql = new SearchSql();
        // Nếu chọn trạng thái thì lọc trên bảng vận đơn, tránh nhầm trạng thái đơn hàng.
        if (status != null) sql.and("s.status=?", status.name());
        // Bỏ khoảng trắng ở hai đầu; coi từ khóa thiếu là chuỗi rỗng.
        String word = keyword == null ? "" : keyword.strip();
        // Thử nhận dạng ID trước khi chọn các cột cần tìm.
        Long id = SearchSql.asId(word);
        // Với từ khóa dạng số, tìm theo ID vận đơn, ID đơn hoặc một phần mã theo dõi.
        if (id != null) sql.and("s.id=? OR s.order_id=? OR strpos(tracking_number,?)>0", id, id, word);
        // Với từ khóa khác, tìm chuỗi con trong mã theo dõi, hãng, mã đơn và tên người nhận.
        else if (!word.isEmpty()) sql.and("strpos(lower(concat_ws(' ',tracking_number,carrier,o.order_number,o.recipient_name)),lower(?))>0", word);
        // Đếm số vận đơn khớp trên cùng phép nối với bảng đơn hàng.
        long total = sql.count(c, TABLES);
        // Giới hạn số trang theo tổng kết quả thực tế.
        int current = com.fashionstore.dto.PageResult.clamp(page, total, size);
        // Ghép phần truy vấn chung với các điều kiện tìm kiếm đã chọn.
        try (PreparedStatement ps = c.prepareStatement(SELECT + sql.where()
                // Ưu tiên vận đơn mới cập nhật, dùng ID để ổn định thứ tự rồi cắt trang.
                + " ORDER BY s.updated_at DESC, s.id DESC LIMIT ? OFFSET ?")) {
            // Gắn giá trị lọc, số dòng cần lấy và số dòng phải bỏ qua.
            sql.bind(ps, size, (long) (current - 1) * size);
            // Đọc trang kết quả trong khối tự đóng tài nguyên JDBC.
            try (ResultSet rs = ps.executeQuery()) {
                // Tạo danh sách vận đơn của trang này.
                List<Shipment> result = new ArrayList<>();
                // Chuyển từng dòng đã nối với đơn hàng sang đối tượng Shipment.
                while (rs.next()) result.add(map(rs));
                // Trả kết quả cùng tổng số và thông tin trang để JSP dựng danh sách.
                return new com.fashionstore.dto.PageResult<>(result, total, current, size);
            }
        }
    }
}
