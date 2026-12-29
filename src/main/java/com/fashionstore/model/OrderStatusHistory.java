// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng các lớp nội bộ của cửa hàng, kiểu thời gian có độ lệch múi giờ.
import com.fashionstore.enums.OrderStatus;
import java.time.OffsetDateTime;

// Bản ghi bất biến của một lần thay đổi trạng thái đơn.
public final class OrderStatusHistory {
    // Lưu khóa định danh của mốc lịch sử.
    private final long id;
    // Lưu khóa của đơn hàng liên quan.
    private final long orderId;
    // Lưu trạng thái trước khi đổi, có thể trống ở mốc đầu tiên.
    private final OrderStatus fromStatus;
    // Lưu trạng thái sau khi đổi.
    private final OrderStatus toStatus;
    // Lưu khóa nhân viên thực hiện, có thể trống với sự kiện tự động.
    private final Long changedByStaffId;
    // Lưu lý do ghi vào lịch sử.
    private final String reason;
    // Lưu thời điểm đổi trạng thái.
    private final OffsetDateTime changedAt;

    // Nhận các giá trị của mốc thay đổi trạng thái đơn theo thứ tự tham số bên dưới.
    public OrderStatusHistory(long id, long orderId, OrderStatus fromStatus,
                                 // Nhận trạng thái mới và ID nhân viên, có thể thiếu ID khi hệ thống tự ghi.
                                 OrderStatus toStatus, Long changedByStaffId,
                                 // Nhận lý do và thời điểm thay đổi để tra cứu lịch sử.
                                 String reason, OffsetDateTime changedAt) {
        // Kiểm tra có trạng thái đích và trạng thái này khác trạng thái nguồn.
        if (toStatus == null || toStatus == fromStatus)
            // Từ chối mốc lịch sử không thể hiện một lần chuyển trạng thái.
            throw new IllegalArgumentException("Trạng thái mới phải khác trạng thái cũ");
        // Gán khóa định danh của mốc lịch sử.
        this.id = id;
        // Gán khóa của đơn hàng liên quan.
        this.orderId = orderId;
        // Gán trạng thái trước khi đổi, có thể trống ở mốc đầu tiên.
        this.fromStatus = fromStatus;
        // Gán trạng thái sau khi đổi.
        this.toStatus = toStatus;
        // Gán khóa nhân viên thực hiện, có thể trống với sự kiện tự động.
        this.changedByStaffId = changedByStaffId;
        // Gán lý do ghi vào lịch sử.
        this.reason = reason;
        // Gán thời điểm đổi trạng thái.
        this.changedAt = changedAt;
    }

    // Các getter cho JSP đọc thuộc tính bằng EL; mã Java cũng có thể gọi trực tiếp.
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
