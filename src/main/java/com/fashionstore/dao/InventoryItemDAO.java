// Gói dao truy cập dữ liệu qua JDBC.
package com.fashionstore.dao;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL, kiểu thời gian có độ lệch múi giờ.
import com.fashionstore.model.InventoryItem;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

// Thao tác trực tiếp với inventory_items. Mỗi biến thể có một dòng tồn.
public final class InventoryItemDAO {
    // Tái sử dụng cùng danh sách cột cho các truy vấn đọc.
    private static final String COLUMNS =
            // Lấy đủ khóa, mã SKU, hai số lượng và mốc cập nhật để dựng dòng tồn.
            "id, inventory_id, variant_id, sku, on_hand, reserved, updated_at";

    // Đọc mọi SKU để lập bảng tồn kho cho nhân viên.
    public List<InventoryItem> findAll(Connection connection) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = connection.prepareStatement(
                // Sắp theo mã SKU để dễ đối chiếu các biến thể.
                "SELECT " + COLUMNS + " FROM inventory_items ORDER BY sku");
             // Chạy truy vấn và tự đóng tập kết quả sau khi đọc.
             ResultSet rs = ps.executeQuery()) {
            // Tạo danh sách rỗng để gom kết quả theo thứ tự SQL.
            List<InventoryItem> result = new ArrayList<>();
            // Duyệt từng dòng và chuyển thành đối tượng bằng hàm map.
            while (rs.next()) result.add(map(rs));
            // Trả danh sách, có thể rỗng nếu truy vấn không tìm thấy dòng nào.
            return result;
        }
    }

    // Tìm dòng tồn theo ID biến thể, vì mỗi cỡ và màu có tồn riêng.
    public InventoryItem findByVariant(Connection connection, long variantId) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = connection.prepareStatement(
                // Dấu ? nhận giá trị qua setLong ở dưới.
                "SELECT " + COLUMNS + " FROM inventory_items WHERE variant_id = ?")) {
            // Gắn ID vào tham số đầu tiên. JDBC đánh số từ 1.
            ps.setLong(1, variantId);
            // Nếu có dòng đầu tiên thì đổi thành đối tượng Java, nếu không thì trả null.
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    // ProductService gọi ngay sau khi tạo biến thể, dùng chung giao dịch.
    public void create(Connection c, long variantId, String sku) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement s = c.prepareStatement(
                // Kho mặc định là 1, số thực có và đang giữ đều khởi tạo bằng 0.
                "INSERT INTO inventory_items(inventory_id,variant_id,sku,on_hand,reserved) VALUES (1,?,?,0,0)")) {
            // Điền ID, SKU rồi chạy INSERT.
            s.setLong(1, variantId); s.setString(2, sku); s.executeUpdate();
        }
    }

    // Khóa theo cùng thứ tự với phần quản trị sản phẩm: sản phẩm cha trước, biến thể sau.
    // Biến thể đã tắt thì không được giữ hàng mới.
    // Kiểm tra sản phẩm và biến thể còn bán ngay trước khi giữ hàng.
    private boolean lockSellable(Connection c,long variantId) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement s=c.prepareStatement(
                // JOIN tìm sản phẩm cha. FOR SHARE giữ khóa đọc trên sản phẩm đang bật.
                "SELECT p.id FROM products p JOIN product_variants v ON v.product_id=p.id WHERE v.id=? AND p.active FOR SHARE OF p")) {
            // Lọc theo đúng ID biến thể đang đặt.
            s.setLong(1,variantId);
            // Không có sản phẩm cha đang bán thì không cho giữ hàng.
            try(ResultSet r=s.executeQuery()){if(!r.next())return false;}
        }
        // Tiếp tục khóa dòng biến thể đang bật sau khi đã khóa sản phẩm.
        try (PreparedStatement s=c.prepareStatement("SELECT id FROM product_variants WHERE id=? AND active FOR SHARE")) {
            // Lọc theo đúng ID biến thể đang đặt.
            s.setLong(1,variantId);
            // Có dòng trả về nghĩa là biến thể hợp lệ để giữ hàng.
            try(ResultSet r=s.executeQuery()){return r.next();}
        }
    }

    // Đặt trước số lượng trong kho khi tạo đơn.
    public boolean reserve(Connection c, long variantId, int quantity) throws SQLException {
        // Loại số lượng không dương hoặc SKU ngừng bán.
        if (quantity <= 0 || !lockSellable(c,variantId)) return false;
        // Tăng reserved và cập nhật thời điểm sửa, giữ nguyên on_hand.
        return update(c, "UPDATE inventory_items SET reserved=reserved+?, updated_at=now() " +
                // Kiểm tra số có thể bán ngay trong UPDATE để hai khách không cùng lấy phần tồn cuối.
                "WHERE variant_id=? AND on_hand-reserved>=?", quantity, variantId, quantity);
    }

    // Nhả phần đã giữ khi hủy đơn trước lúc xuất.
    public boolean release(Connection c, long variantId, int quantity) throws SQLException {
        // Chặn số âm làm đảo ngược phép trừ.
        if (quantity <= 0) return false;
        // Chỉ giảm reserved vì hàng vẫn nằm trong kho.
        return update(c, "UPDATE inventory_items SET reserved=reserved-?, updated_at=now() " +
                // Chỉ trừ nếu lượng đang giữ đủ, kể cả khi SKU đã ngừng bán.
                "WHERE variant_id=? AND reserved>=?", quantity, variantId, quantity);
    }

    // Xuất hàng vật lý, đồng thời kết thúc việc giữ chỗ.
    public boolean deduct(Connection c, long variantId, int quantity) throws SQLException {
        // Chặn số âm làm đảo ngược phép trừ.
        if (quantity <= 0) return false;
        // Trừ cùng một lượng ở cả hai cột trong một lệnh.
        return update(c, "UPDATE inventory_items SET on_hand=on_hand-?, reserved=reserved-?, updated_at=now() " +
                // Hai điều kiện bảo đảm cả hai cột không bị âm.
                "WHERE variant_id=? AND on_hand>=? AND reserved>=?", ps -> {
            // Tham số 1 và 2 là lượng trừ, tham số 3 chọn biến thể.
            ps.setInt(1, quantity); ps.setInt(2, quantity); ps.setLong(3, variantId);
            // Tham số 4 và 5 là mức tối thiểu của hai cột trước khi trừ.
            ps.setInt(4, quantity); ps.setInt(5, quantity);
        });
    }

    // Nhân viên điều chỉnh tồn thực tế bằng chênh lệch có dấu.
    public boolean adjustOnHand(Connection c, long variantId, int delta) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(
                // Cộng delta vào tồn hiện tại ngay tại DB.
                "UPDATE inventory_items SET on_hand=on_hand+?, updated_at=now() " +
                        // Ép bigint khi kiểm tra để tránh tràn số. Tồn mới phải đủ cho đơn đã giữ và vừa kiểu int.
                        "WHERE variant_id=? AND on_hand::bigint+? BETWEEN reserved AND 2147483647")) {
            // Dùng cùng delta cho phép cộng và cho điều kiện kiểm tra.
            ps.setInt(1, delta); ps.setLong(2, variantId); ps.setInt(3, delta);
            // Thành công khi đúng một dòng thỏa điều kiện và được cập nhật.
            return ps.executeUpdate() == 1;
        }
    }

    // Phiên bản rút gọn cho câu UPDATE có ba tham số.
    private boolean update(Connection c, String sql, int quantity, long variantId, int condition)
            // Chuyển lỗi JDBC cho bên gọi đang quản lý giao dịch.
            throws SQLException {
        // Truyền cách điền tham số qua lambda cho hàm chung bên dưới.
        return update(c, sql, ps -> {
            // Thứ tự gắn là lượng thay đổi, mã biến thể, ngưỡng kiểm tra.
            ps.setInt(1, quantity); ps.setLong(2, variantId); ps.setInt(3, condition);
        });
    }

    // Dùng chung cách thực thi cho các câu UPDATE có số dấu ? khác nhau.
    private boolean update(Connection c, String sql, Binder binder) throws SQLException {
        // Chuẩn bị câu SQL. Khi ra khỏi khối, Java tự đóng PreparedStatement.
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            // Gọi hàm điền tham số do thao tác cụ thể cung cấp.
            binder.bind(ps);
            // Thành công khi đúng một dòng thỏa điều kiện và được cập nhật.
            return ps.executeUpdate() == 1;
        }
    }

    // Đổi dòng hiện tại của ResultSet thành đối tượng Java.
    private InventoryItem map(ResultSet rs) throws SQLException {
        // Đọc khóa của dòng tồn và khóa kho cha.
        return new InventoryItem(rs.getLong("id"), rs.getLong("inventory_id"),
                // Đọc biến thể, SKU và số lượng thực có.
                rs.getLong("variant_id"), rs.getString("sku"), rs.getInt("on_hand"),
                // Đọc số đang giữ và thời điểm cập nhật kèm độ lệch múi giờ.
                rs.getInt("reserved"), rs.getObject("updated_at", OffsetDateTime.class));
    }

    // Binder có đúng một phương thức nên có thể truyền bằng lambda.
    @FunctionalInterface private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    // Mô tả ngắn của từng biến thể, ví dụ "Sơ mi cổ trụ · Be · L".
    public java.util.Map<Long, String> labels(Connection c) throws SQLException {
        // Chuẩn bị truy vấn nhãn hiển thị của các biến thể.
        try (PreparedStatement ps = c.prepareStatement(
                // Nối biến thể với sản phẩm để ghép tên, màu và cỡ thành nhãn dễ đọc.
                "SELECT v.id, concat_ws(' · ', p.name, v.color, v.size) FROM product_variants v JOIN products p ON p.id=v.product_id");
             // Chạy truy vấn và tự đóng kết quả sau khi tạo bảng tra.
             ResultSet rs = ps.executeQuery()) {
            // Tạo bảng tra nhãn bằng ID biến thể để JSP lấy đúng tên.
            java.util.Map<Long, String> result = new java.util.HashMap<>();
            // Dùng cột đầu làm khóa và cột thứ hai làm nhãn cho từng biến thể.
            while (rs.next()) result.put(rs.getLong(1), rs.getString(2));
            // Trả bảng tra đã nạp, có thể rỗng nếu chưa có biến thể.
            return result;
        }
    }
}
