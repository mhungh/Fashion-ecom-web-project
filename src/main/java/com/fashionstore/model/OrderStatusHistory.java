// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng các lớp nội bộ của cửa hàng, kiểu thời gian có độ lệch múi giờ.
import com.fashionstore.enums.OrderStatus;
import java.time.OffsetDateTime;

// Bản ghi bất biến của một lần thay đổi trạng thái đơn.
public final class OrderStatusHistory {
    private final long id;
    private final long orderId;
    private final OrderStatus fromStatus;
    private final OrderStatus toStatus;
    private final Long changedByStaffId;
    private final String reason;
    private final OffsetDateTime changedAt;

    // Nhận các giá trị của mốc thay đổi trạng thái đơn theo thứ tự tham số bên dưới.
    public OrderStatusHistory(long id, long orderId, OrderStatus fromStatus,
                                 OrderStatus toStatus, Long changedByStaffId,
                                 String reason, OffsetDateTime changedAt) {
        if (toStatus == null || toStatus == fromStatus)
            throw new IllegalArgumentException("History requires a distinct destination status");
        this.id = id;
        this.orderId = orderId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedByStaffId = changedByStaffId;
        this.reason = reason;
        this.changedAt = changedAt;
    }

    public long getId() { return id; }  // Đọc khóa chính của mốc thay đổi trạng thái đơn.
    public long id() { return getId(); }  // Cách gọi ngắn của getId().

    public long getOrderId() { return orderId; }  // Đọc ID đơn hàng liên quan.
    public long orderId() { return getOrderId(); }  // Cách gọi ngắn của getOrderId().

    public OrderStatus getFromStatus() { return fromStatus; }  // Đọc trạng thái cũ, có thể trống khi tạo đơn.
    public OrderStatus fromStatus() { return getFromStatus(); }  // Cách gọi ngắn của getFromStatus().

    public OrderStatus getToStatus() { return toStatus; }  // Đọc trạng thái mới của đơn.
    public OrderStatus toStatus() { return getToStatus(); }  // Cách gọi ngắn của getToStatus().

    public Long getChangedByStaffId() { return changedByStaffId; }  // Đọc ID nhân viên, để trống khi hệ thống tự tạo đơn.
    public Long changedByStaffId() { return getChangedByStaffId(); }  // Cách gọi ngắn của getChangedByStaffId().

    public String getReason() { return reason; }  // Đọc lý do đổi trạng thái.
    public String reason() { return getReason(); }  // Cách gọi ngắn của getReason().

    public OffsetDateTime getChangedAt() { return changedAt; }  // Đọc thời điểm chuyển trạng thái.
    public OffsetDateTime changedAt() { return getChangedAt(); }  // Cách gọi ngắn của getChangedAt().
}
