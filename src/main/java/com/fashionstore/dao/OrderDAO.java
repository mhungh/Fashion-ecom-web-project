// Gói dao truy cập dữ liệu qua JDBC.
package com.fashionstore.dao;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL, kiểu thời gian có độ lệch múi giờ.
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.Order;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

// Đọc và ghi bảng orders. Chi tiết từng SKU do OrderItemDAO quản lý.
public final class OrderDAO {
    // Chọn các cột định danh, liên kết thanh toán và trạng thái.
    private static final String COLUMNS = "id, order_number, customer_id, payment_id, status, " +
            // Đọc các khoản tiền cùng thông tin liên hệ người nhận.
            "subtotal, discount, shipping_fee, total, recipient_name, recipient_phone, " +
            // Kèm địa chỉ lúc mua và hai mốc thời gian.
            "shipping_address, created_at, updated_at";

    // Tạo đơn rồi trả khóa để ghi các dòng hàng.
    public long insert(Connection c, Order order) throws SQLException {
        // Liệt kê cột đích theo đúng thứ tự gắn tham số bên dưới.
        String sql = "INSERT INTO orders(order_number,customer_id,payment_id,status,subtotal,discount," +
                // Bổ sung phí giao, tổng tiền và thông tin nhận hàng vào danh sách cột ghi.
                "shipping_fee,total,recipient_name,recipient_phone,shipping_address) " +
                // PostgreSQL trả lại ID mới ngay trong câu lệnh có 11 tham số.
                "VALUES(?,?,?,?,?,?,?,?,?,?,?) RETURNING id";
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            // Gắn mã đơn hiển thị và ID khách sở hữu đơn.
            ps.setString(1, order.orderNumber()); ps.setLong(2, order.customerId());
            // Chưa tạo khoản thu thì ghi SQL NULL kiểu BIGINT, tránh nhầm với ID 0.
            if (order.paymentId() == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, order.paymentId());
            // Lưu tên hằng enum và tổng tiền hàng trước giảm.
            ps.setString(4, order.status().name()); ps.setBigDecimal(5, order.subtotal());
            // Lưu tiền giảm và phí vận chuyển bằng BigDecimal.
            ps.setBigDecimal(6, order.discount()); ps.setBigDecimal(7, order.shippingFee());
            // Ghi số phải trả và tên người nhận lúc đặt.
            ps.setBigDecimal(8, order.total()); ps.setString(9, order.recipientName());
            // Giữ bản sao điện thoại và địa chỉ dù khách thay đổi hồ sơ sau này.
            ps.setString(10, order.recipientPhone()); ps.setString(11, order.shippingAddress());
            // Đọc cột đầu tiên của dòng RETURNING để lấy ID mới.
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }

    // Đọc đơn để hiển thị chi tiết.
    public Order findById(Connection c, long id) throws SQLException {
        // false bỏ qua khóa ghi.
        return find(c, id, false);
    }

    // Dùng khi sắp hủy, đổi trạng thái hoặc tạo vận đơn.
    public Order findByIdForUpdate(Connection c, long id) throws SQLException {
        // true kích hoạt khóa dòng đơn.
        return find(c, id, true);
    }

    // Hai hàm trên chia sẻ cùng một cách đọc và ánh xạ.
    private Order find(Connection c, long id, boolean lock) throws SQLException {
        // FOR UPDATE khiến giao dịch khác muốn sửa cùng dòng phải đợi.
        String sql = "SELECT " + COLUMNS + " FROM orders WHERE id=?" + (lock ? " FOR UPDATE" : "");
        // Khóa dòng của PostgreSQL bắt việc hủy đơn, tạo vận đơn và xuất hàng chạy lần lượt.
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            // Gắn ID đơn vào điều kiện WHERE.
            ps.setLong(1, id);
            // Nếu có dòng đầu tiên thì đổi thành đối tượng Java, nếu không thì trả null.
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    // Lấy danh sách đơn gần nhất theo giới hạn đã kiểm tra.
    public List<Order> findRecent(Connection c, int limit) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Đơn mới nhất ở đầu. Nếu cùng thời điểm thì ưu tiên ID lớn hơn.
                "SELECT " + COLUMNS + " FROM orders ORDER BY created_at DESC, id DESC LIMIT ?")) {
            // Gắn số bản ghi tối đa vào LIMIT.
            ps.setInt(1, limit);
            // Chạy truy vấn và tự đóng tập kết quả sau khi đọc.
            try (ResultSet rs = ps.executeQuery()) {
                // Tạo danh sách rỗng để gom kết quả theo thứ tự SQL.
                List<Order> result = new ArrayList<>();
                // Duyệt từng dòng và chuyển thành đối tượng bằng hàm map.
                while (rs.next()) result.add(map(rs));
                // Trả danh sách, có thể rỗng nếu truy vấn không tìm thấy dòng nào.
                return result;
            }
        }
    }

    // Đổi trạng thái khi bản ghi còn đúng trạng thái nguồn.
    public boolean transition(Connection c, long id, OrderStatus from, OrderStatus to) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Cập nhật trạng thái và giờ sửa trong một câu SQL có điều kiện.
                "UPDATE orders SET status=?, updated_at=now() WHERE id=? AND status=?")) {
            // Gắn trạng thái mới, ID đơn và trạng thái cũ theo thứ tự dấu ?.
            ps.setString(1, to.name()); ps.setLong(2, id); ps.setString(3, from.name());
            // Nếu có yêu cầu khác đã đổi trạng thái thì không có dòng khớp.
            return ps.executeUpdate() == 1;
        }
    }

    // Chuyển kết quả SQL thành đối tượng Order.
    private Order map(ResultSet rs) throws SQLException {
        // getLong trả 0 cả khi cột là SQL NULL.
        long payment = rs.getLong("payment_id");
        // Kiểm tra wasNull ngay sau getLong để phân biệt chưa gắn thanh toán.
        Long paymentId = rs.wasNull() ? null : payment;
        // Đọc ID, mã hiển thị và khách sở hữu.
        return new Order(rs.getLong("id"), rs.getString("order_number"), rs.getLong("customer_id"),
                // Đổi chuỗi trạng thái thành enum và đọc tiền hàng.
                paymentId, OrderStatus.valueOf(rs.getString("status")), rs.getBigDecimal("subtotal"),
                // Dùng BigDecimal để giữ chính xác các khoản tiền.
                rs.getBigDecimal("discount"), rs.getBigDecimal("shipping_fee"), rs.getBigDecimal("total"),
                // Khôi phục tên và số điện thoại lúc mua.
                rs.getString("recipient_name"), rs.getString("recipient_phone"),
                // Nạp địa chỉ và thời điểm tạo.
                rs.getString("shipping_address"), rs.getObject("created_at", OffsetDateTime.class),
                // Kết thúc bằng thời điểm sửa gần nhất.
                rs.getObject("updated_at", OffsetDateTime.class));
    }

    // Tìm đơn cho trang quản trị, trả một trang kèm tổng số đơn khớp.
    public com.fashionstore.dto.PageResult<Order> search(Connection c, com.fashionstore.dto.OrderFilter filter,
                                                         // Nhận trang yêu cầu và số đơn tối đa trên mỗi trang.
                                                         int page, int size) throws SQLException {
        // Gom điều kiện lọc và giá trị tham số cho cả truy vấn đếm và truy vấn đọc.
        SearchSql sql = new SearchSql();
        // Khi chọn trạng thái, chỉ giữ các đơn có cùng mã trạng thái.
        if (filter.status() != null) sql.and("status=?", filter.status().name());
        // Bỏ khoảng trắng ở hai đầu; thiếu từ khóa thì dùng chuỗi rỗng.
        String word = filter.keyword() == null ? "" : filter.keyword().strip();
        // Thử đọc từ khóa như một ID để chọn cách tìm phù hợp.
        Long id = SearchSql.asId(word);
        // Với từ khóa dạng ID, tìm đúng khóa đơn hoặc chuỗi có trong số điện thoại.
        if (id != null) sql.and("id=? OR strpos(recipient_phone,?)>0", id, word);
        // Chỉ tìm theo chữ khi còn từ khóa sau bước chuẩn hóa.
        else if (!word.isEmpty())
            // Tìm chuỗi con trong mã đơn, tên hoặc điện thoại, bỏ qua hoa thường.
            sql.and("strpos(lower(concat_ws(' ',order_number,recipient_name,recipient_phone)),lower(?))>0", word);
        // Áp dụng thêm điều kiện nghiệp vụ khi nhân viên chọn việc đang chờ.
        if (filter.todo() != null) switch (filter.todo()) {
            // Lọc đơn đang chuẩn bị mà chưa có bất kỳ vận đơn nào.
            case NO_SHIPMENT -> sql.and("status='PROCESSING' AND NOT EXISTS (SELECT 1 FROM shipments s WHERE s.order_id=orders.id)");
            // Lọc đơn đã giao và yêu cầu có khoản thanh toán chính phù hợp.
            case COD_UNPAID -> sql.and("status='DELIVERED' AND EXISTS (SELECT 1 FROM payments p "
                    // Khoản chính phải là COD còn chờ thu mới xuất hiện trong danh sách này.
                    + "WHERE p.id=orders.payment_id AND p.method='COD' AND p.status='PENDING')");
        }
        // Đếm tất cả đơn khớp bộ lọc trước khi cắt trang.
        long total = sql.count(c, "orders");
        // Đưa số trang yêu cầu về phạm vi còn dữ liệu.
        int current = com.fashionstore.dto.PageResult.clamp(page, total, size);
        // Dùng lại cùng điều kiện lọc để số dòng khớp với kết quả đếm.
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM orders" + sql.where()
                // Lấy đơn mới trước, dùng ID để ổn định thứ tự rồi cắt trang.
                + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?")) {
            // Gắn tham số lọc, kích thước trang và số dòng cần bỏ qua.
            sql.bind(ps, size, (long) (current - 1) * size);
            // Thực thi truy vấn phân trang và tự đóng tập kết quả.
            try (ResultSet rs = ps.executeQuery()) {
                // Tạo danh sách chứa các đơn của riêng trang hiện tại.
                List<Order> result = new ArrayList<>();
                // Chuyển từng dòng sang Order theo đúng thứ tự truy vấn.
                while (rs.next()) result.add(map(rs));
                // Trả cả dữ liệu và tổng số để giao diện dựng điều hướng trang.
                return new com.fashionstore.dto.PageResult<>(result, total, current, size);
            }
        }
    }

    // Đơn của một khách, mới nhất trước.
    public List<Order> findByCustomer(Connection c, long customerId, int limit) throws SQLException {
        // Lọc theo customer_id nên khách không thấy đơn của người khác.
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUMNS + " FROM orders WHERE customer_id=? ORDER BY created_at DESC, id DESC LIMIT ?")) {
            // Gắn mã khách và số đơn tối đa.
            ps.setLong(1, customerId); ps.setInt(2, limit);
            // Đổi từng dòng thành đối tượng Order.
            try (ResultSet rs = ps.executeQuery()) {
                List<Order> result = new ArrayList<>();
                while (rs.next()) result.add(map(rs));
                return result;
            }
        }
    }

    // Đơn VNPay còn chờ trả tiền mà đã tạo trước mốc cutoff.
    public List<Long> findUnpaidVnPay(Connection c, OffsetDateTime cutoff, int limit) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT o.id FROM orders o JOIN payments p ON p.id=o.payment_id "
                + "WHERE o.status='PENDING' AND p.method='VNPAY' AND p.status='PENDING' AND o.created_at < ? "
                + "ORDER BY o.id LIMIT ?")) {
            ps.setObject(1, cutoff); ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> ids = new ArrayList<>();
                while (rs.next()) ids.add(rs.getLong(1));
                return ids;
            }
        }
    }
}
