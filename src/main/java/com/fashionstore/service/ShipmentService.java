// Gói service xử lý quy tắc nghiệp vụ.
package com.fashionstore.service;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL.
import com.fashionstore.dao.*;
import com.fashionstore.enums.*;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// Điều phối vận đơn và đồng bộ đơn hàng, tồn kho, lịch sử khi xuất hoặc giao.
public final class ShipmentService {
    // Truy vấn và chuyển trạng thái vận đơn.
    private final ShipmentDAO shipments;
    // Khóa và cập nhật đơn cha.
    private final OrderDAO orders;
    // Đọc số lượng cần xuất của từng biến thể.
    private final OrderItemDAO items;
    // Ghi mốc thay đổi trạng thái đơn.
    private final OrderStatusHistoryDAO history;
    // Trừ kho khi xuất lần đầu.
    private final InventoryService inventory;
    // Bao các bước liên quan trong một giao dịch.
    private final TransactionManager transactions;
    // Xếp thư 'đã gửi hàng' vào email_outbox.
    private final EmailOutboxDAO emails = new EmailOutboxDAO();

    // Nhận các thành phần làm việc với cùng cơ sở dữ liệu.
    public ShipmentService(ShipmentDAO shipments, OrderDAO orders, OrderItemDAO items,
                           OrderStatusHistoryDAO history, InventoryService inventory,
                           TransactionManager transactions) {
        // Lưu các DAO để truy cập bốn bảng liên quan.
        this.shipments = shipments; this.orders = orders; this.items = items; this.history = history;
        // Lưu dịch vụ kho và bộ quản lý giao dịch.
        this.inventory = inventory; this.transactions = transactions;
    }

    // Liệt kê vận đơn theo thời điểm cập nhật gần nhất.
    public List<Shipment> list(int limit) {
        // Giới hạn từ 1 đến 100 dòng và thực hiện truy vấn trên kết nối c.
        return transactions.inTransaction(c -> shipments.findRecent(c, Math.max(1, Math.min(limit, 100))));
    }

    // Tạo vận đơn từ mã đơn hàng, nhà vận chuyển và mã theo dõi.
    public Shipment create(long orderId, String carrier, String tracking) {
        // Bắt buộc tên đơn vị vận chuyển, tối đa 100 ký tự sau khi cắt khoảng trắng.
        String cleanCarrier = CommonValidation.required(carrier, "Đơn vị vận chuyển", 100);
        // Kiểm tra mã theo dõi tương tự với giới hạn 150.
        String cleanTracking = CommonValidation.required(tracking, "Mã vận đơn", 150);
        // Kiểm tra và tạo vận đơn trong một giao dịch.
        return transactions.inTransaction(c -> {
            // Khóa đơn cha trước khi xét điều kiện để tránh tạo hoặc hủy đồng thời.
            Order order = requireOrder(c, orderId);
            // Chỉ chấp nhận đơn ở bước đang xử lý.
            if (order.status() != OrderStatus.PROCESSING)
                // Báo xung đột khi tạo vận đơn quá sớm hoặc quá muộn.
                throw new ConflictException("Chỉ tạo vận đơn khi đơn đang chuẩn bị");
            // Tìm theo order_id để kiểm tra quy tắc mỗi đơn có tối đa một vận đơn.
            if (shipments.findByOrder(c, orderId) != null)
                // Không thay thế vận đơn đã tồn tại.
                throw new ConflictException("Đơn đã có vận đơn");
            try {
                // Ghi vận đơn PENDING và lấy khóa chính do PostgreSQL cấp.
                long id = shipments.insert(c, orderId, cleanCarrier, cleanTracking);
                // Đọc lại bản ghi mới để trả đủ trạng thái và mốc thời gian.
                return shipments.findById(c, id);
            // Phân biệt lỗi trùng khóa với các lỗi SQL khác.
            } catch (SQLException e) {
                // PostgreSQL dùng 23505 cho vi phạm ràng buộc duy nhất.
                if ("23505".equals(e.getSQLState())) throw new ConflictException("Đơn đã có vận đơn");
                // Chuyển các lỗi còn lại lên tầng quản lý giao dịch.
                throw e;
            }
        });
    }

    // Nhân viên gửi ID vận đơn và trạng thái muốn chuyển tới.
    public Shipment transition(long shipmentId, ShipmentStatus target, long actor, String reason) {
        // Phải có trạng thái đích để so sánh với trạng thái hiện tại.
        if (target == null) throw new ValidationException("Thiếu trạng thái cần chuyển tới");
        // Mọi thay đổi về đơn và kho đi chung giao dịch với vận đơn.
        return transactions.inTransaction(c -> {
            // Tìm vận đơn để xác định đơn hàng liên quan.
            Shipment current = shipments.findById(c, shipmentId);
            // Không tìm thấy thì trả lỗi 404.
            if (current == null) throw new NotFoundException("Không tìm thấy vận đơn");
            // Khóa đơn trước mọi thao tác ghi để tránh xung đột với hủy đơn.
            Order order = requireOrder(c, current.orderId()); // khóa đơn trước khi ghi
            // Không cho hủy riêng vận đơn, vì đơn và phần hàng đang giữ sẽ bị treo.
            if (target == ShipmentStatus.CANCELLED)
                throw new ConflictException("Muốn hủy vận đơn chờ thì hủy đơn hàng");
            // Nhớ trạng thái cũ để quyết định nhánh xử lý.
            ShipmentStatus from = current.status();
            // Model vận đơn kiểm tra bước chuyển, ví dụ không nhảy từ PENDING thẳng sang DELIVERED.
            try {
                current.changeStatus(target);
            } catch (IllegalStateException e) {
                throw new ConflictException("Vận đơn không chuyển được sang trạng thái này");
            }
            // Chỉ lần xuất đầu tiên đi từ PENDING sang SHIPPED.
            if (from == ShipmentStatus.PENDING && target == ShipmentStatus.SHIPPED) {
                // Đồng bộ cả đơn, kho và lịch sử khi xuất.
                dispatch(c, current, order, from, actor, reason);
            // Tách nhánh giao thành công vì cần cập nhật cả đơn.
            } else if (target == ShipmentStatus.DELIVERED) {
                // Ghi nhận giao xong, việc xác nhận thu COD diễn ra riêng.
                deliver(c, current, order, from, actor, reason);
            // Những lần đang giao, thất bại hay giao lại chỉ tác động đến vận đơn.
            } else {
                // Giao thất bại thì đơn vẫn SHIPPED. FAILED sang IN_TRANSIT là giao lại, không trừ kho lần nữa.
                // Đổi trạng thái có điều kiện mà không gọi deduct thêm lần nữa.
                changeShipment(c, current.id(), from, target);
            }
            // Trả về vận đơn mới nhất sau xử lý.
            return shipments.findById(c, shipmentId);
        });
    }

    // Xuất kho cho toàn bộ đơn. Lỗi ở một dòng sẽ hoàn tác các dòng đã xử lý.
    private void dispatch(Connection c, Shipment shipment, Order order, ShipmentStatus shipmentFrom,
                          long actor, String reason) throws SQLException {
        // Đổi trạng thái trước, trừ kho sau. Một SKU lỗi thì hoàn tác toàn bộ.
        // Đánh dấu vận đơn đã xuất khi trạng thái cũ vẫn là PENDING.
        changeShipment(c, shipment.id(), shipmentFrom, ShipmentStatus.SHIPPED);
        // Đồng thời chuyển đơn từ PROCESSING sang SHIPPED.
        try {
            // Model đơn chỉ cho sang SHIPPED khi đang PROCESSING.
            order.markShipped();
        } catch (IllegalStateException e) {
            throw new ConflictException("Chỉ xuất kho khi đơn đang chuẩn bị");
        }
        // Ghi xuống database với điều kiện trạng thái cũ để chống hai người cùng sửa.
        if (!orders.transition(c, order.id(), OrderStatus.PROCESSING, OrderStatus.SHIPPED))
            // Nếu không cập nhật được đúng một đơn, hủy cả giao dịch.
            throw new ConflictException("Đơn vừa được người khác cập nhật, hãy tải lại");
        // Nạp tất cả biến thể và số lượng của đơn.
        for (OrderItem item : items.findByOrder(c, order.id()).stream()
                // Cùng thứ tự khóa SKU rồi ID như khi giữ hàng hoặc nhả hàng.
                .sorted(OrderItem.STOCK_LOCK_ORDER).toList()) {
            // Ví dụ xuất 2 áo từ tồn 5, giữ 2 thì còn tồn 3, giữ 0.
            inventory.deduct(c, item.variantId(), item.quantity());
        }
        // Lưu mốc xuất hàng cùng nhân viên và lý do.
        history.append(c, order.id(), OrderStatus.PROCESSING, OrderStatus.SHIPPED, actor, CommonValidation.reason(reason, "Cập nhật vận đơn"));
        // Thư nằm cùng giao dịch: xuất kho bị hoàn tác thì thư cũng không tồn tại.
        emails.enqueue(c, order.id(), OrderStatus.SHIPPED);
    }

    // Xác nhận người mua đã nhận hàng.
    private void deliver(Connection c, Shipment shipment, Order order, ShipmentStatus shipmentFrom,
                         long actor, String reason) throws SQLException {
        // Chỉ xác nhận giao khi hàng đã xuất kho (SHIPPED) hoặc đang đi đường (IN_TRANSIT).
        if (shipmentFrom != ShipmentStatus.SHIPPED && shipmentFrom != ShipmentStatus.IN_TRANSIT)
            throw new ConflictException("Chỉ xác nhận giao khi vận đơn đã xuất kho");
        // Đổi vận đơn sang DELIVERED và để DAO ghi giờ giao.
        changeShipment(c, shipment.id(), shipmentFrom, ShipmentStatus.DELIVERED);
        try {
            // Model đơn chỉ cho sang DELIVERED khi đang SHIPPED.
            order.markDelivered();
        } catch (IllegalStateException e) {
            throw new ConflictException("Chỉ xác nhận giao khi đơn đã gửi hàng");
        }
        // Chỉ đổi đơn nếu trong database vẫn là SHIPPED.
        if (!orders.transition(c, order.id(), OrderStatus.SHIPPED, OrderStatus.DELIVERED))
            // Nếu không cập nhật được đúng một đơn, hủy cả giao dịch.
            throw new ConflictException("Đơn vừa được người khác cập nhật, hãy tải lại");
        // Lưu lịch sử giao hàng. Tiền COD vẫn cần được nhân viên đối soát.
        history.append(c, order.id(), OrderStatus.SHIPPED, OrderStatus.DELIVERED, actor, CommonValidation.reason(reason, "Cập nhật vận đơn"));
        // Cố ý không đụng tới trạng thái thanh toán trong luồng vận chuyển.
    }

    // Tìm và khóa đơn liên quan tới vận đơn.
    private Order requireOrder(Connection c, long id) throws SQLException {
        // SELECT FOR UPDATE giữ khóa đến khi commit hoặc rollback.
        Order order = orders.findByIdForUpdate(c, id);
        // Báo không tìm thấy nếu thiếu đơn cha.
        if (order == null) throw new NotFoundException("Không tìm thấy đơn hàng");
        // Trả đối tượng đã đọc trong giao dịch hiện tại.
        return order;
    }
    // Dùng trạng thái cũ làm điều kiện ghi để phát hiện dữ liệu đã đổi.
    private void changeShipment(Connection c, long id, ShipmentStatus from, ShipmentStatus to) throws SQLException {
        // DAO trả false nếu không còn bản ghi khớp với ID và trạng thái cũ.
        if (!shipments.transition(c, id, from, to))
            // Dừng thao tác thay vì ghi đè kết quả của yêu cầu khác.
            throw new ConflictException("Vận đơn vừa được người khác cập nhật, hãy tải lại");
    }

    // Vận đơn cùng danh sách hàng cần đóng gói. Không kèm giá và thông tin khách.
    public ShipmentDetail get(long id) {
        // Đọc vận đơn và các dòng hàng trong cùng một giao dịch.
        return transactions.inTransaction(c -> {
            Shipment shipment = shipments.findById(c, id);
            if (shipment == null) throw new NotFoundException("Không tìm thấy vận đơn");
            // Trả kèm danh sách hàng để nhân viên kho biết phải đóng gói gì.
            return new ShipmentDetail(shipment, items.findByOrder(c, shipment.orderId()));
        });
    }
    // record gói vận đơn và hàng. Hai getter bên dưới để JSP đọc bằng EL.
    public record ShipmentDetail(Shipment shipment, List<OrderItem> items) {
        public Shipment getShipment() { return shipment; }
        public List<OrderItem> getItems() { return items; }
    }

    // Một trang vận đơn cho màn hình quản trị.
    public com.fashionstore.dto.PageResult<Shipment> search(ShipmentStatus status, String keyword, int page, int size) {
        // Kiểm tra số trang và độ dài từ khóa trước khi truy vấn.
        CatalogValidation.offset(page, size);
        CatalogValidation.optional(keyword, 100, "Từ khóa");
        // Lọc theo trạng thái và từ khóa, database phân trang.
        return transactions.inTransaction(c -> shipments.search(c, status, keyword, page, size));
    }
}
