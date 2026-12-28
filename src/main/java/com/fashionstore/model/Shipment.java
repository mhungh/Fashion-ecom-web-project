// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng các lớp nội bộ của cửa hàng, kiểu thời gian có độ lệch múi giờ.
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import com.fashionstore.enums.ShipmentStatus;
import java.time.OffsetDateTime;

// Biểu diễn vận đơn và kiểm tra các bước chuyển trạng thái của vận chuyển.
public final class Shipment {
    private final long id;
    private final long orderId;
    private final String orderNumber;
    private final String recipientName;
    private final String carrier;
    private final String trackingNumber;
    private ShipmentStatus status;
    private final OffsetDateTime shippedAt;
    private final OffsetDateTime deliveredAt;
    private final OffsetDateTime updatedAt;

    // Nhận các giá trị của vận đơn theo thứ tự tham số bên dưới.
    public Shipment(long id, long orderId, String carrier, String trackingNumber,
                       ShipmentStatus status, OffsetDateTime shippedAt,
                       OffsetDateTime deliveredAt, OffsetDateTime updatedAt) {
        this(id, orderId, carrier, trackingNumber, status, shippedAt, deliveredAt, updatedAt, null, null);
    }

    public Shipment(long id, long orderId, String carrier, String trackingNumber,
                    ShipmentStatus status, OffsetDateTime shippedAt, OffsetDateTime deliveredAt,
                    OffsetDateTime updatedAt, String orderNumber, String recipientName) {
        this.orderNumber = orderNumber;
        this.recipientName = recipientName;
        this.id = id;
        this.orderId = orderId;
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.status = java.util.Objects.requireNonNull(status, "status");
        this.shippedAt = shippedAt;
        this.deliveredAt = deliveredAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }  // Đọc khóa chính của vận đơn.
    public long id() { return getId(); }  // Cách gọi ngắn của getId().

    public long getOrderId() { return orderId; }  // Đọc ID đơn hàng liên quan.
    public long orderId() { return getOrderId(); }  // Cách gọi ngắn của getOrderId().

    public String getOrderNumber() { return orderNumber; }
    public String getRecipientName() { return recipientName; }

    public String getCarrier() { return carrier; }  // Đọc đơn vị vận chuyển.
    public String carrier() { return getCarrier(); }  // Cách gọi ngắn của getCarrier().

    public String getTrackingNumber() { return trackingNumber; }  // Đọc mã theo dõi của hãng vận chuyển.
    public String trackingNumber() { return getTrackingNumber(); }  // Cách gọi ngắn của getTrackingNumber().

    public ShipmentStatus getStatus() { return status; }  // Đọc trạng thái hiện tại.
    public ShipmentStatus status() { return getStatus(); }  // Cách gọi ngắn của getStatus().

    public OffsetDateTime getShippedAt() { return shippedAt; }  // Đọc thời điểm xuất kho.
    public OffsetDateTime shippedAt() { return getShippedAt(); }  // Cách gọi ngắn của getShippedAt().

    public OffsetDateTime getDeliveredAt() { return deliveredAt; }  // Đọc thời điểm giao thành công.
    public OffsetDateTime deliveredAt() { return getDeliveredAt(); }  // Cách gọi ngắn của getDeliveredAt().

    public OffsetDateTime getUpdatedAt() { return updatedAt; }  // Đọc thời điểm cập nhật gần nhất.
    public OffsetDateTime updatedAt() { return getUpdatedAt(); }  // Cách gọi ngắn của getUpdatedAt().

    public void changeStatus(ShipmentStatus target) {
        if (target == null || !isAllowed(status, target))
            throw new IllegalStateException("Vận đơn không chuyển được sang trạng thái này");
        status = target;
    }

    public static boolean isAllowed(ShipmentStatus from, ShipmentStatus to) {
        return (from == ShipmentStatus.PENDING
                    && (to == ShipmentStatus.SHIPPED || to == ShipmentStatus.CANCELLED))
                || (from == ShipmentStatus.SHIPPED
                    && (to == ShipmentStatus.IN_TRANSIT || to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
                || (from == ShipmentStatus.IN_TRANSIT
                    && (to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
                || (from == ShipmentStatus.FAILED && to == ShipmentStatus.IN_TRANSIT);
    }
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    @JsonIgnore
    public String getUpdatedAtDisplay() {
        return updatedAt == null ? "" : DISPLAY_TIME.format(updatedAt);
    }

}
