// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng các lớp nội bộ của cửa hàng, BigDecimal để tính tiền, kiểu thời gian có độ lệch múi giờ.
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import com.fashionstore.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;

// Biểu diễn đơn hàng, các snapshot lúc mua và các bước chuyển trạng thái hợp lệ.
public class Order {
    private final long id;
    private final String orderNumber;
    private final long customerId;
    private final Long paymentId;
    private OrderStatus status;
    private final Amounts amounts;
    private final DeliverySnapshot delivery;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
    private List<OrderItem> items = List.of();

    // Nhận các giá trị của đơn hàng theo thứ tự tham số bên dưới.
    public Order(long id, String orderNumber, long customerId, Long paymentId,
                    OrderStatus status, BigDecimal subtotal, BigDecimal discount,
                    BigDecimal shippingFee, BigDecimal total,
                    String recipientName, String recipientPhone, String shippingAddress,
                    OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.orderNumber = Objects.requireNonNull(orderNumber, "orderNumber");
        this.customerId = customerId;
        this.paymentId = paymentId;
        this.status = Objects.requireNonNull(status, "status");
        this.amounts = new Amounts(subtotal, discount, shippingFee, total);
        this.delivery = new DeliverySnapshot(recipientName, recipientPhone, shippingAddress);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }  // Đọc khóa chính của đơn hàng.
    public long id() { return getId(); }  // Cách gọi ngắn của getId().

    public String getOrderNumber() { return orderNumber; }  // Đọc mã đơn hiển thị cho người dùng.
    public String orderNumber() { return getOrderNumber(); }  // Cách gọi ngắn của getOrderNumber().

    public long getCustomerId() { return customerId; }  // Đọc ID khách sở hữu đơn.
    public long customerId() { return getCustomerId(); }  // Cách gọi ngắn của getCustomerId().

    public Long getPaymentId() { return paymentId; }  // Đọc ID thanh toán chính, có thể chưa được gắn.
    public Long paymentId() { return getPaymentId(); }  // Cách gọi ngắn của getPaymentId().

    public OrderStatus getStatus() { return status; }  // Đọc trạng thái hiện tại.
    public OrderStatus status() { return getStatus(); }  // Cách gọi ngắn của getStatus().

    public BigDecimal getSubtotal() { return amounts.subtotal(); }  // Đọc tổng tiền hàng trước khi giảm.
    public BigDecimal subtotal() { return getSubtotal(); }  // Cách gọi ngắn của getSubtotal().

    public BigDecimal getDiscount() { return amounts.discount(); }  // Đọc số tiền được giảm.
    public BigDecimal discount() { return getDiscount(); }  // Cách gọi ngắn của getDiscount().

    public BigDecimal getShippingFee() { return amounts.shippingFee(); }  // Đọc phí vận chuyển.
    public BigDecimal shippingFee() { return getShippingFee(); }  // Cách gọi ngắn của getShippingFee().

    public BigDecimal getTotal() { return amounts.total(); }  // Đọc tổng tiền khách phải trả.
    public BigDecimal total() { return getTotal(); }  // Cách gọi ngắn của getTotal().

    public String getRecipientName() { return delivery.recipientName(); }  // Đọc tên người nhận lúc đặt.
    public String recipientName() { return getRecipientName(); }  // Cách gọi ngắn của getRecipientName().

    public String getRecipientPhone() { return delivery.recipientPhone(); }  // Đọc số điện thoại người nhận.
    public String recipientPhone() { return getRecipientPhone(); }  // Cách gọi ngắn của getRecipientPhone().

    public String getShippingAddress() { return delivery.shippingAddress(); }  // Đọc địa chỉ giao lúc đặt.
    public String shippingAddress() { return getShippingAddress(); }  // Cách gọi ngắn của getShippingAddress().

    public OffsetDateTime getCreatedAt() { return createdAt; }  // Đọc thời điểm tạo bản ghi.
    public OffsetDateTime createdAt() { return getCreatedAt(); }  // Cách gọi ngắn của getCreatedAt().

    public OffsetDateTime getUpdatedAt() { return updatedAt; }  // Đọc thời điểm cập nhật gần nhất.
    public OffsetDateTime updatedAt() { return getUpdatedAt(); }  // Cách gọi ngắn của getUpdatedAt().

    // Jackson bỏ qua danh sách lồng này khi chuyển đối tượng sang JSON.
    @com.fasterxml.jackson.annotation.JsonIgnore
    public List<OrderItem> getItems() { return items; }  // Đọc danh sách dòng hàng.
    public void setItems(List<OrderItem> items) {
        List<OrderItem> snapshot = List.copyOf(items);
        if (snapshot.stream().anyMatch(item -> item.orderId() != id))
            throw new IllegalArgumentException("Dòng hàng phải thuộc đơn này");
        this.items = snapshot;
    }

    public BigDecimal calculate() {
        if (items.isEmpty()) throw new IllegalStateException("Đơn chưa có sản phẩm nên không tính được tiền");
        return items.stream().map(OrderItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void confirm() { requireStatus(OrderStatus.PENDING); status = OrderStatus.CONFIRMED; }
    public void startProcessing() { requireStatus(OrderStatus.CONFIRMED); status = OrderStatus.PROCESSING; }
    public void markShipped() { requireStatus(OrderStatus.PROCESSING); status = OrderStatus.SHIPPED; }
    public void markDelivered() { requireStatus(OrderStatus.SHIPPED); status = OrderStatus.DELIVERED; }

    public void cancel(String reason) {
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Cần nhập lý do hủy");
        if (status != OrderStatus.PENDING && status != OrderStatus.CONFIRMED && status != OrderStatus.PROCESSING)
            throw new IllegalStateException("Không hủy được đơn đang ở trạng thái " + status);
        status = OrderStatus.CANCELLED;
    }

    public static BigDecimal calculatePayableAmount(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee) {
        Objects.requireNonNull(subtotal, "subtotal");
        Objects.requireNonNull(discount, "discount");
        Objects.requireNonNull(shippingFee, "shippingFee");
        if (subtotal.signum() < 0 || discount.signum() < 0 || discount.compareTo(subtotal) > 0
                || shippingFee.signum() < 0)
            throw new IllegalArgumentException("Số tiền của đơn không hợp lệ");
        return subtotal.subtract(discount).add(shippingFee);
    }

    private void requireStatus(OrderStatus expected) {
        if (status != expected) throw new IllegalStateException("Không chuyển được trạng thái đơn từ " + status);
    }

    private record Amounts(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee, BigDecimal total) {
        private Amounts {
            if (total == null || total.compareTo(calculatePayableAmount(subtotal, discount, shippingFee)) != 0)
                throw new IllegalArgumentException("Tổng tiền không khớp các khoản của đơn");
        }
    }

    private record DeliverySnapshot(String recipientName, String recipientPhone, String shippingAddress) {
        private DeliverySnapshot {
            Objects.requireNonNull(recipientName, "recipientName");
            Objects.requireNonNull(recipientPhone, "recipientPhone");
            Objects.requireNonNull(shippingAddress, "shippingAddress");
        }
    }
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    @JsonIgnore
    public String getUpdatedAtDisplay() {
        return updatedAt == null ? "" : DISPLAY_TIME.format(updatedAt);
    }

}
