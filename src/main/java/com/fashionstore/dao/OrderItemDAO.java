// Gói dao truy cập dữ liệu qua JDBC.
package com.fashionstore.dao;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL.
import com.fashionstore.model.OrderItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Lưu bản sao chi tiết từng biến thể tại thời điểm đặt hàng.
public final class OrderItemDAO {
    // Dùng kết nối của thao tác tạo đơn để tránh ghi dòng hàng rời rạc.
    public void insert(Connection c, OrderItem item) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Liệt kê khóa liên kết, mô tả và giá trị từng dòng.
                "INSERT INTO order_items(order_id,variant_id,sku,product_name,color,size,unit_price,quantity,line_total) " +
                        // Chín dấu ? tương ứng chín giá trị bên dưới.
                        "VALUES(?,?,?,?,?,?,?,?,?)")) {
            // Gắn đơn cha, biến thể và mã SKU.
            ps.setLong(1, item.orderId()); ps.setLong(2, item.variantId()); ps.setString(3, item.sku());
            // Giữ tên, màu và cỡ tại thời điểm khách mua.
            ps.setString(4, item.productName()); ps.setString(5, item.color()); ps.setString(6, item.size());
            // Ghi đơn giá và số lượng đã kiểm tra.
            ps.setBigDecimal(7, item.unitPrice()); ps.setInt(8, item.quantity());
            // Ghi thành tiền được tính từ đơn giá và số lượng đã chốt.
            // Thành tiền được lưu cùng đơn giá và số lượng để đối chiếu dữ liệu lúc mua.
            ps.setBigDecimal(9, item.lineTotal());
            // Nếu không ghi đúng một dòng thì ném lỗi để hoàn tác đơn.
            if (ps.executeUpdate() != 1) throw new SQLException("Order item insert affected unexpected rows");
        }
    }

    // Tải danh sách phục vụ xem đơn, hủy hoặc xuất hàng.
    public List<OrderItem> findByOrder(Connection c, long orderId) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Đọc dữ liệu đã lưu thay vì tra lại giá hiện tại trong catalog.
                "SELECT id,order_id,variant_id,sku,product_name,color,size,unit_price,quantity " +
                        // Lọc đúng đơn và sắp theo thứ tự ID.
                        "FROM order_items WHERE order_id=? ORDER BY id")) {
            // Gắn khóa đơn cha.
            ps.setLong(1, orderId);
            // Chạy truy vấn và tự đóng tập kết quả sau khi đọc.
            try (ResultSet rs = ps.executeQuery()) {
                // Tạo danh sách rỗng để gom kết quả theo thứ tự SQL.
                List<OrderItem> result = new ArrayList<>();
                // Mỗi dòng kết quả tạo một OrderItem gắn với đơn.
                while (rs.next()) result.add(new OrderItem(rs.getLong("id"), rs.getLong("order_id"),
                        // Nạp ID biến thể, SKU và tên lúc mua.
                        rs.getLong("variant_id"), rs.getString("sku"), rs.getString("product_name"),
                        // Nạp đặc điểm biến thể cùng đơn giá đã chốt.
                        rs.getString("color"), rs.getString("size"), rs.getBigDecimal("unit_price"),
                        // Thành tiền luôn được tính từ giá và số lượng đã chốt.
                        rs.getInt("quantity")));
                // Trả danh sách, có thể rỗng nếu truy vấn không tìm thấy dòng nào.
                return result;
            }
        }
    }
}
