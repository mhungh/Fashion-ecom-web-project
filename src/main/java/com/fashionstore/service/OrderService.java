// Gói service xử lý quy tắc nghiệp vụ.
package com.fashionstore.service;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL, BigDecimal để tính tiền.
import static com.fashionstore.service.CommonValidation.*;

import com.fashionstore.dao.*;
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

// Điều phối đơn hàng. Checkout tạo đơn, nhân viên chuẩn bị đơn, ShipmentService phụ trách xuất và giao.
public final class OrderService {
    // Đọc, khóa và cập nhật bản ghi chính của đơn.
    private final OrderDAO orders;
    // Lưu từng biến thể đã mua cùng số lượng và giá lúc đặt.
    private final OrderItemDAO items;
    // Ghi lại mỗi lần trạng thái đơn thay đổi.
    private final OrderStatusHistoryDAO history;
    // Kiểm tra và hủy vận đơn đang chờ nếu hủy cả đơn.
    private final ShipmentDAO shipments;
    // Giữ hàng khi tạo đơn và nhả hàng khi hủy.
    private final InventoryService inventory;
    // Cấp kết nối và quyết định commit hoặc rollback cho mỗi thao tác độc lập.
    private final TransactionManager transactions;
    // Xếp thư vào bảng email_outbox, gửi sau bằng luồng nền.
    private final EmailOutboxDAO emails = new EmailOutboxDAO();

    // Nhận các DAO và dịch vụ từ nơi khởi tạo để chúng có thể dùng chung giao dịch.
    public OrderService(OrderDAO orders, OrderItemDAO items, OrderStatusHistoryDAO history,
                        ShipmentDAO shipments, InventoryService inventory, TransactionManager transactions) {
        // Gán bốn DAO vào các trường của đối tượng hiện tại.
        this.orders = orders; this.items = items; this.history = history; this.shipments = shipments;
        // Lưu dịch vụ kho và bộ quản lý giao dịch.
        this.inventory = inventory; this.transactions = transactions;
    }

    // Lấy những đơn mới nhất cho danh sách của nhân viên.
    public List<Order> list(int limit) {
        // Giới hạn số dòng trong khoảng 1 đến 100 để tránh tải quá nhiều đơn.
        int bounded = Math.max(1, Math.min(limit, 100));
        // Chuyển giới hạn đã kiểm tra cho truy vấn sắp xếp theo thời gian tạo.
        return transactions.inTransaction(c -> orders.findRecent(c, bounded));
    }

    // Ghép thông tin đơn hàng từ nhiều bảng cho API chi tiết.
    public OrderDetail get(long id) {
        // Các truy vấn bên dưới dùng chung kết nối c.
        return transactions.inTransaction(c -> {
            // false chọn truy vấn đọc thông thường vì thao tác này không sửa đơn.
            Order order = requireOrder(c, id, false);
            // Nạp các dòng hàng theo khóa ngoại order_id.
            order.setItems(items.findByOrder(c, id));
            // Trả đơn, các dòng hàng và lịch sử theo thời gian.
            return new OrderDetail(order, order.getItems(), history.findByOrder(c, id),
                    // Đính kèm vận đơn và thanh toán nếu đã có. false nghĩa là không khóa thanh toán.
                    shipments.findByOrder(c, id), new PaymentDAO().findByOrder(c,id,false));
        });
    }

    // Nhân viên yêu cầu chuyển trạng thái. actorId đến từ phiên xác thực.
    public Order transition(long id, OrderStatus target, long actorId, String reason) {
        // Thiếu trạng thái đích thì từ chối trước khi mở giao dịch.
        if (target == null) throw new ValidationException("Thiếu trạng thái cần chuyển tới");
        // Các thay đổi trong khối này phải cùng thành công hoặc cùng hoàn tác.
        return transactions.inTransaction(c -> {
            // true yêu cầu khóa dòng đơn để xử lý lần lượt các yêu cầu đồng thời.
            Order current = requireOrder(c, id, true);
            // Đọc và khóa khoản thanh toán của đơn để biết có phải VNPay chưa trả tiền.
            var payment = new PaymentDAO().findByOrder(c,id,true);
            // Đơn VNPay chưa PAID thì chỉ cho hủy, không cho xác nhận hay chuẩn bị (tránh giao hàng khi chưa có tiền).
            if (payment != null && payment.method() == com.fashionstore.enums.PaymentMethod.VNPAY
                    && payment.status() != com.fashionstore.enums.PaymentStatus.PAID
                    && target != OrderStatus.CANCELLED)
                throw new ConflictException("Đơn VNPay chưa được xác nhận thanh toán");
            // Hủy đi đường riêng vì còn phải xử lý thanh toán, vận đơn và kho.
            if (target == OrderStatus.CANCELLED) return cancel(c, current, actorId, reason);
            // Nhớ trạng thái cũ để làm điều kiện cập nhật và ghi lịch sử.
            OrderStatus from = current.status();
            // Gọi phương thức của model: model tự kiểm tra bước chuyển có hợp lệ không.
            try {
                switch (target) {
                    case CONFIRMED -> current.confirm();
                    case PROCESSING -> current.startProcessing();
                    // Mọi đích khác (SHIPPED, DELIVERED) chỉ đổi qua vận đơn, không đổi ở đây.
                    default -> throw new ConflictException("Đơn không chuyển được sang trạng thái này");
                }
            // Đổi lỗi của model thành lỗi 409 để giao diện hiểu.
            } catch (IllegalStateException e) {
                throw new ConflictException("Đơn không chuyển được sang trạng thái này");
            }
            // Cập nhật đơn và ghi người thực hiện cùng lý do vào lịch sử.
            change(c, current.id(), from, target, actorId, reason);
            // Xếp thư xác nhận vào outbox trong cùng giao dịch.
            if (target == OrderStatus.CONFIRMED) emails.enqueue(c, current.id(), target);
            // Đọc lại dữ liệu sau thay đổi để trả về cho giao diện.
            return requireOrder(c, id, false);
        });
    }

    // Hàm nội bộ tiếp tục dùng kết nối c và đơn đã khóa ở transition.
    // Hủy các đơn VNPay quá hạn trả tiền để nhả hàng. Trả về số đơn đã hủy.
    public int cancelExpiredVnPay(java.time.Duration age) {
        var cutoff = java.time.OffsetDateTime.now().minus(age);
        int cancelled = 0;
        for (long id : transactions.inTransaction(c -> orders.findUnpaidVnPay(c, cutoff, 50))) {
            // Mỗi đơn một giao dịch: một đơn lỗi không kéo theo đơn khác.
            boolean done = transactions.inTransaction(c -> {
                // Khóa rồi kiểm tra lại, vì tiền có thể vừa về sau lúc liệt kê.
                Order current = requireOrder(c, id, true);
                var payment = new PaymentDAO().findByOrder(c, id, true);
                if (current.status() != OrderStatus.PENDING || payment == null
                        || payment.status() != com.fashionstore.enums.PaymentStatus.PENDING) return false;
                cancel(c, current, null, "Quá hạn thanh toán VNPay");
                return true;
            });
            if (done) cancelled++;
        }
        return cancelled;
    }

    // customerId lấy từ phiên đăng nhập, không lấy từ form.
    public List<Order> listForCustomer(long customerId) {
        return transactions.inTransaction(c -> orders.findByCustomer(c, customerId, 100));
    }

    // Khách tự hủy đơn của mình trước khi hàng xuất kho.
    public void cancelByCustomer(long orderId, long customerId, String reason) {
        // Ghi rõ trong lịch sử là khách hủy, kèm lý do nếu có.
        String note = CommonValidation.reason(reason, "");
        String history = note.isEmpty() ? "Khách hủy đơn" : "Khách hủy đơn: " + note;
        transactions.inTransaction(c -> {
            // Khóa đơn để không chạy chồng với thao tác xuất kho của nhân viên.
            Order current = requireOrder(c, orderId, true);
            // Đơn của người khác trả lời như không tồn tại.
            if (current.customerId() != customerId) throw new NotFoundException("Không tìm thấy đơn hàng");
            // Dùng chung luồng hủy: kiểm tra vận đơn, thanh toán, nhả hàng, ghi lịch sử. actor null vì không phải nhân viên.
            return cancel(c, current, null, history.length() > 500 ? history.substring(0, 500) : history);
        });
    }

    Order cancel(Connection c, Order current, Long actorId, String reason) throws SQLException {
        // Tìm vận đơn dựa trên ID đơn hàng.
        Shipment shipment = shipments.findByOrder(c, current.id());
        // Đơn chưa tạo vận đơn thì để trạng thái vận chuyển là null.
        ShipmentStatus shipmentStatus = shipment == null ? null : shipment.status();
        // Chỉ hủy được khi chưa có vận đơn, hoặc vận đơn còn chờ xuất kho (hay đã hủy).
        if (shipmentStatus != null && shipmentStatus != ShipmentStatus.PENDING
                && shipmentStatus != ShipmentStatus.CANCELLED)
            // Hàng đã rời kho thì không hủy được nữa.
            throw new ConflictException("Đơn không còn hủy được");
        // Nhớ trạng thái cũ trước khi đổi.
        OrderStatus from = current.status();
        // Không nhập lý do thì dùng câu mặc định.
        String cancellationReason = CommonValidation.reason(reason, "Nhân viên cập nhật");
        // Model đơn kiểm tra trạng thái hiện tại có cho hủy không.
        try {
            current.cancel(cancellationReason);
        } catch (IllegalStateException e) {
            throw new ConflictException("Đơn không còn hủy được");
        }
        // Hủy khoản đang chờ thu trong cùng giao dịch trước khi trả tồn.
        new PaymentService(transactions).cancelPending(c, current.id());
        // Đổi trạng thái đơn trước khi nhả hàng. Nhả hàng lỗi thì rollback khôi phục tất cả.
        // Ghi CANCELLED cho đơn và thêm lịch sử tương ứng.
        change(c, current.id(), from, OrderStatus.CANCELLED, actorId, cancellationReason);
        // Thư báo hủy nằm cùng giao dịch: hủy bị hoàn tác thì thư cũng không tồn tại.
        emails.enqueue(c, current.id(), OrderStatus.CANCELLED);
        // Nếu đã tạo vận đơn nhưng chưa xuất, phải hủy cả vận đơn đó.
        if (shipmentStatus == ShipmentStatus.PENDING) {
            // Đổi trạng thái vận đơn trên đối tượng trước, rồi ghi xuống database.
            shipment.changeStatus(ShipmentStatus.CANCELLED);
            // Cập nhật có điều kiện trạng thái cũ là PENDING, không khớp nghĩa là người khác vừa đổi.
            if (!shipments.transition(c, shipment.id(), ShipmentStatus.PENDING, ShipmentStatus.CANCELLED))
                throw new ConflictException("Vận đơn vừa được người khác cập nhật, hãy tải lại");
        }
        // Lấy các dòng của đúng đơn đang hủy.
        for (OrderItem item : items.findByOrder(c, current.id()).stream()
                // Cùng thứ tự SKU rồi ID như lúc giữ và xuất hàng để giảm nguy cơ khóa chéo.
                .sorted(OrderItem.STOCK_LOCK_ORDER).toList()) {
            // Nhả lượng đã giữ của từng biến thể, không tăng số thực có.
            inventory.release(c, item.variantId(), item.quantity());
        }
        // Trả đơn vừa hủy sau khi mọi dòng kho đã được xử lý.
        return requireOrder(c, current.id(), false);
    }

    /**
     * Checkout-only integration contract. The external validator must verify customer/address ownership,
     * active variants and obtain canonical SKU/snapshot/prices from server-side product data. There is
     * intentionally no HTTP endpoint for this method and this method never accepts client prices.
     */
    // Checkout truyền kết nối, yêu cầu và hàm cung cấp dữ liệu đã xác minh ở máy chủ.
    public long createOrder(Connection c, CreateRequest request, ExternalOrderValidator validator) {
        // Kết nối và hàm kiểm tra là hai phụ thuộc bắt buộc.
        Objects.requireNonNull(c); Objects.requireNonNull(validator);
        // Ngăn JDBC tự chốt đơn trước khi checkout hoàn tất thanh toán và giỏ hàng.
        callerTransaction(c, "createOrder");
        // Phải có ít nhất một dòng được yêu cầu.
        if (request == null || request.lines() == null || request.lines().isEmpty())
            // Dừng trước khi tạo đơn rỗng.
            throw new ValidationException("Đơn cần ít nhất một sản phẩm");
        // Nhận thông tin người nhận, giá và biến thể đã kiểm tra từ checkout.
        ValidatedOrder validated = validator.validate(c, request);
        // So khớp chủ đơn với khách đang đăng nhập.
        if (validated == null || validated.customerId() != request.sessionCustomerId())
            // Từ chối khi dữ liệu đã xác minh thuộc khách khác hoặc bị thiếu.
            throw new ValidationException("Khách hàng không khớp phiên đăng nhập");
        // Kiểm tra và gộp các dòng có cùng variantId.
        List<CanonicalLine> lines = aggregateAndValidate(validated.lines());
        // Đối chiếu số lượng sau gộp với những gì khách yêu cầu.
        assertRequestedQuantities(request.lines(), lines);
        // Tính thành tiền của từng dòng bằng đơn giá nhân số lượng.
        BigDecimal subtotal = lines.stream().map(line -> OrderItem.calculateLineTotal(line.unitPrice(), line.quantity()))
                // Cộng các thành tiền từ giá trị 0 bằng BigDecimal.
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // Kiểm tra riêng tiền giảm giá và phí giao hàng.
        money(validated.discount(), "discount"); money(validated.shippingFee(), "shippingFee");
        // Tổng phải trả bằng tiền hàng trừ giảm giá cộng phí giao.
        BigDecimal total = Order.calculatePayableAmount(subtotal, validated.discount(), validated.shippingFee());
        // Không lưu đơn có số tiền phải trả âm.
        if (total.signum() < 0) throw new ValidationException("Tổng tiền không được âm");
        try {
            // Gộp dòng rồi giữ hàng theo thứ tự SKU cố định để giảm nguy cơ hai giao dịch khóa chéo nhau.
            // Giữ từng SKU trước khi ghi đơn. Một SKU thiếu sẽ làm rollback toàn bộ.
            for (CanonicalLine line : lines) inventory.reserve(c, line.variantId(), line.quantity());
            // ID 0 tạm chờ DB cấp khóa, mã hiển thị dùng UUID, paymentId chưa có.
            Order draft = new Order(0, "ORD-" + UUID.randomUUID(), validated.customerId(), null,
                    // Đơn mới chờ xác nhận và lưu các khoản tiền tại lúc mua.
                    OrderStatus.PENDING, subtotal, validated.discount(), validated.shippingFee(), total,
                    // Kiểm tra tên người nhận và bỏ khoảng trắng thừa ở hai đầu.
                    required(validated.recipientName(), "recipientName"),
                    // Số điện thoại được lưu dưới dạng chuỗi để giữ số 0 ở đầu.
                    required(validated.recipientPhone(), "recipientPhone"),
                    // Chụp lại địa chỉ giao. DB sẽ tạo hai mốc thời gian.
                    required(validated.shippingAddress(), "shippingAddress"), null, null);
            // Nhận ID thật từ INSERT RETURNING để liên kết các bảng con.
            long orderId = orders.insert(c, draft);
            // Mỗi biến thể sau gộp tạo một dòng hàng.
            for (CanonicalLine line : lines) {
                // Lưu liên kết với đơn, biến thể và bản sao SKU, tên sản phẩm.
                items.insert(c, new OrderItem(0, orderId, line.variantId(), line.sku(), line.productName(),
                        // Giữ màu, cỡ, giá và số lượng tại thời điểm mua dù catalog đổi sau này.
                        line.color(), line.size(), line.unitPrice(), line.quantity()));
            }
            // Lần đầu chưa có trạng thái trước đó. Checkout tự tạo nên chưa có nhân viên.
            history.append(c, orderId, null, OrderStatus.PENDING, null, "Khách đặt hàng");
            // Xếp thư tiếp nhận đơn vào outbox, nếu giao dịch lùi thì thư cũng không tồn tại.
            emails.enqueue(c, orderId, OrderStatus.PENDING);
            // Giao ID cho checkout để gắn COD và coupon trong cùng giao dịch.
            return orderId;
        // Lỗi SQL có thể xảy ra khi ghi đơn, dòng hàng hoặc lịch sử.
        } catch (SQLException e) {
            // Chuyển lỗi thành ngoại lệ dữ liệu, giữ nguyên nguyên nhân để rollback.
            throw new DataAccessException("Order creation failed", e);
        }
    }

    // Gộp nhiều dòng cùng biến thể thành một dòng trước khi thao tác kho.
    private List<CanonicalLine> aggregateAndValidate(List<CanonicalLine> source) {
        // Kết quả kiểm tra phía máy chủ cũng phải có hàng.
        if (source == null || source.isEmpty()) throw new ValidationException("Thiếu dòng hàng đã kiểm tra");
        // Dùng ID biến thể làm khóa vì cùng sản phẩm có thể có nhiều màu và cỡ.
        Map<Long, CanonicalLine> aggregate = new HashMap<>();
        // Xét lần lượt từng dòng đã xác minh.
        for (CanonicalLine line : source) {
            // Kiểm tra ID, số lượng, tên, SKU và đơn giá trước khi gộp.
            validateLine(line);
            // Nếu khóa chưa có thì thêm dòng. Nếu trùng, a là dòng cũ và b là dòng mới.
            aggregate.merge(line.variantId(), line, (a, b) -> {
                // Không gộp hai bản ghi cùng ID nhưng khác mô tả hoặc giá.
                if (!sameSnapshot(a, b)) throw new ValidationException("Thông tin SKU không thống nhất");
                // Tạo dòng mới giữ nguyên các thuộc tính đã đối chiếu.
                try { return new CanonicalLine(a.variantId(), a.sku(), a.productName(), a.color(), a.size(),
                        // addExact báo lỗi nếu tổng vượt phạm vi int thay vì quay thành số âm.
                        a.unitPrice(), Math.addExact(a.quantity(), b.quantity())); }
                // Chuyển lỗi tràn số thành thông báo số lượng không hợp lệ.
                catch (ArithmeticException e) { throw new ValidationException("Số lượng quá lớn"); }
            });
        }
        // Lấy các dòng đã gộp ra khỏi bảng tra cứu.
        return aggregate.values().stream()
                // Sắp theo SKU rồi ID để mọi giao dịch lấy khóa kho theo cùng thứ tự.
                .sorted(Comparator.comparing(CanonicalLine::sku).thenComparingLong(CanonicalLine::variantId)).toList();
    }
    // So sánh hai tập biến thể và tổng số lượng, không phụ thuộc thứ tự dòng.
    private void assertRequestedQuantities(List<RequestedLine> requested, List<CanonicalLine> canonical) {
        // Bảng expected ghi tổng số lượng mà khách yêu cầu cho từng ID.
        Map<Long, Integer> expected = new HashMap<>();
        // Duyệt yêu cầu gốc trước khi gộp.
        for (RequestedLine line : requested) {
            // Chặn dòng trống, mã hoặc số lượng không dương.
            if (line == null || line.variantId() <= 0 || line.quantity() <= 0)
                // Báo cho checkout biết dòng đầu vào không hợp lệ.
                throw new ValidationException("Sản phẩm yêu cầu không hợp lệ");
            // Cộng dồn số lượng theo ID và phát hiện tràn số.
            try { expected.merge(line.variantId(), line.quantity(), Math::addExact); }
            // Không tiếp tục với kết quả vượt giới hạn int.
            catch (ArithmeticException e) { throw new ValidationException("Số lượng quá lớn"); }
        }
        // Bảng actual chứa dữ liệu máy chủ sẽ ghi vào đơn.
        Map<Long, Integer> actual = new HashMap<>();
        // Các dòng chuẩn đã được gộp nên mỗi ID chỉ xuất hiện một lần.
        for (CanonicalLine line : canonical) actual.put(line.variantId(), line.quantity());
        // Map.equals kiểm tra cả tập khóa và giá trị tương ứng.
        if (!expected.equals(actual))
            // Từ chối nếu có hàng thừa, thiếu hoặc sai số lượng.
            throw new ValidationException("Số lượng không khớp với yêu cầu");
    }
    // So sánh dữ liệu tại thời điểm đặt của hai dòng trùng ID.
    private boolean sameSnapshot(CanonicalLine a, CanonicalLine b) {
        // SKU và tên bắt buộc phải giống nhau.
        return a.sku().equals(b.sku()) && a.productName().equals(b.productName())
                // Objects.equals so sánh an toàn cả khi màu hoặc cỡ là null.
                && Objects.equals(a.color(), b.color()) && Objects.equals(a.size(), b.size())
                // compareTo so giá trị tiền nên 10.0 và 10.00 được tính là bằng nhau.
                && a.unitPrice().compareTo(b.unitPrice()) == 0;
    }
    // Xác thực từng dòng do checkout cung cấp.
    private void validateLine(CanonicalLine line) {
        // Kiểm tra dòng tồn tại và có ID, số lượng dương.
        if (line == null || line.variantId() <= 0 || line.quantity() <= 0)
            // Ngừng xử lý khi thông tin dòng không hợp lệ.
            throw new ValidationException("Dòng hàng không hợp lệ");
        // SKU và tên dùng để hiển thị đơn cũ nên không được bỏ trống.
        required(line.sku(), "sku"); required(line.productName(), "productName");
        // Áp dụng quy tắc số tiền cho đơn giá.
        money(line.unitPrice(), "unitPrice");
    }
    // Đọc đơn theo ID, tùy chọn khóa khi sắp sửa dữ liệu.
    private Order requireOrder(Connection c, long id, boolean lock) throws SQLException {
        // Loại mã đơn không dương trước khi truy vấn.
        id(id, "orderId");
        // Chọn SELECT FOR UPDATE nếu cần khóa đến cuối giao dịch.
        Order order = lock ? orders.findByIdForUpdate(c, id) : orders.findById(c, id);
        // ID hợp lệ nhưng không có bản ghi thì báo 404.
        if (order == null) throw new NotFoundException("Không tìm thấy đơn hàng");
        // Các hàm gọi tiếp theo có thể dùng đơn mà không cần kiểm tra null.
        return order;
    }
    // Gộp đổi trạng thái và ghi lịch sử trên cùng kết nối.
    private void change(Connection c, long id, OrderStatus from, OrderStatus to, Long actor, String reason)
            throws SQLException {
        // Điều kiện WHERE kiểm tra trạng thái cũ để phát hiện thay đổi đồng thời.
        if (!orders.transition(c, id, from, to)) throw new ConflictException("Đơn vừa được người khác cập nhật, hãy tải lại");
        // Chỉ ghi lịch sử sau khi cập nhật thành công.
        history.append(c, id, from, to, actor, CommonValidation.reason(reason, "Nhân viên cập nhật"));
    }
    // Dữ liệu trả về khi nhân viên mở chi tiết một đơn.
    public record OrderDetail(Order order, List<OrderItem> items,
                              List<OrderStatusHistory> history, Shipment shipment, Payment payment) {}
    // Mỗi dòng yêu cầu chỉ cần ID biến thể và số lượng.
    public record RequestedLine(long variantId, int quantity) {}
    // Gắn dòng yêu cầu với khách trong phiên và địa chỉ được chọn.
    public record CreateRequest(long sessionCustomerId, Long addressId, List<RequestedLine> lines) {}
    // Dòng hàng chuẩn chứa cả mô tả, giá và số lượng đã xác minh.
    public record CanonicalLine(long variantId, String sku, String productName, String color,
                                String size, BigDecimal unitPrice, int quantity) {
        // Các getter để JSP và EL (${line.sku}) đọc được dữ liệu của record.
        public String getSku() { return sku; }
        public String getProductName() { return productName; }
        public String getColor() { return color; }
        public String getSize() { return size; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public int getQuantity() { return quantity; }
    }
    // Gom thông tin người nhận, chi phí và dòng hàng để tạo đơn.
    public record ValidatedOrder(long customerId, String recipientName, String recipientPhone,
                                 String shippingAddress, BigDecimal discount, BigDecimal shippingFee,
                                 List<CanonicalLine> lines) {}
    // Giao diện một phương thức cho phép checkout truyền biểu thức lambda.
    @FunctionalInterface public interface ExternalOrderValidator {
        // Hàm nhận cùng kết nối và yêu cầu rồi trả về dữ liệu hợp lệ để ghi đơn.
        ValidatedOrder validate(Connection connection, CreateRequest request);
    }

    // Một trang đơn cho màn hình quản trị.
    // filter gồm trạng thái, từ khóa, việc cần làm. page bắt đầu từ 1, size là số dòng mỗi trang.
    public com.fashionstore.dto.PageResult<Order> search(com.fashionstore.dto.OrderFilter filter, int page, int size) {
        // Kiểm tra số trang, số dòng và độ dài từ khóa trước khi truy vấn.
        CatalogValidation.offset(page, size);
        CatalogValidation.optional(filter.keyword(), 100, "Từ khóa");
        // Database lọc và phân trang, không tải hết đơn về rồi lọc trong Java.
        return transactions.inTransaction(c -> orders.search(c, filter, page, size));
    }
}
