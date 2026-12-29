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
    // Lưu khóa định danh của vận đơn.
    private final long id;
    // Lưu khóa của đơn hàng liên quan.
    private final long orderId;
    // Lưu mã đơn hiển thị cho người dùng.
    private final String orderNumber;
    // Lưu tên người nhận của đơn.
    private final String recipientName;
    // Lưu tên đơn vị vận chuyển.
    private final String carrier;
    // Lưu mã theo dõi của bên vận chuyển.
    private final String trackingNumber;
    // Lưu trạng thái hiện tại.
    private ShipmentStatus status;
    // Lưu thời điểm xuất kho.
    private final OffsetDateTime shippedAt;
    // Lưu thời điểm giao thành công.
    private final OffsetDateTime deliveredAt;
    // Lưu thời điểm cập nhật gần nhất.
    private final OffsetDateTime updatedAt;

    // Nhận các giá trị của vận đơn theo thứ tự tham số bên dưới.
    public Shipment(long id, long orderId, String carrier, String trackingNumber,
                       // Nhận trạng thái vận đơn và thời điểm xuất kho nếu đã xuất.
                       ShipmentStatus status, OffsetDateTime shippedAt,
                       // Nhận thời điểm giao thành công và thời điểm cập nhật gần nhất.
                       OffsetDateTime deliveredAt, OffsetDateTime updatedAt) {
        // Dùng lại hàm khởi tạo đầy đủ, để trống mã đơn hiển thị và tên người nhận.
        this(id, orderId, carrier, trackingNumber, status, shippedAt, deliveredAt, updatedAt, null, null);
    }

    // Tạo vận đơn kèm thông tin của đơn hàng liên quan.
    public Shipment(long id, long orderId, String carrier, String trackingNumber,
                    // Nhận trạng thái cùng hai mốc xuất kho và giao hàng.
                    ShipmentStatus status, OffsetDateTime shippedAt, OffsetDateTime deliveredAt,
                    // Nhận lần cập nhật cuối, mã đơn hiển thị và tên người nhận.
                    OffsetDateTime updatedAt, String orderNumber, String recipientName) {
        // Gán mã đơn hiển thị cho người dùng.
        this.orderNumber = orderNumber;
        // Gán tên người nhận của đơn.
        this.recipientName = recipientName;
        // Gán khóa định danh của vận đơn.
        this.id = id;
        // Gán khóa của đơn hàng liên quan.
        this.orderId = orderId;
        // Gán tên đơn vị vận chuyển.
        this.carrier = carrier;
        // Gán mã theo dõi của bên vận chuyển.
        this.trackingNumber = trackingNumber;
        // Từ chối null trước khi gán trạng thái hiện tại.
        this.status = java.util.Objects.requireNonNull(status, "status");
        // Gán thời điểm xuất kho.
        this.shippedAt = shippedAt;
        // Gán thời điểm giao thành công.
        this.deliveredAt = deliveredAt;
        // Gán thời điểm cập nhật gần nhất.
        this.updatedAt = updatedAt;
    }

    // Các getter cho JSP đọc thuộc tính bằng EL; mã Java cũng có thể gọi trực tiếp.
    public long getId() { return id; }  // Đọc khóa chính của vận đơn.
    public long id() { return getId(); }  // Cách gọi ngắn của getId().

    public long getOrderId() { return orderId; }  // Đọc ID đơn hàng liên quan.
    public long orderId() { return getOrderId(); }  // Cách gọi ngắn của getOrderId().

    // Các getter cung cấp mã đơn và tên người nhận để JSP hiển thị bằng EL.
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

    // Kiểm tra quy tắc chuyển bước trước khi cập nhật vận đơn trong bộ nhớ.
    public void changeStatus(ShipmentStatus target) {
        // Từ chối trạng thái đích rỗng hoặc cặp trạng thái ngoài quy tắc.
        if (target == null || !isAllowed(status, target))
            // Báo bước chuyển không hợp lệ cho bên gọi.
            throw new IllegalStateException("Vận đơn không chuyển được sang trạng thái này");
        // Gán trạng thái mới sau khi kiểm tra thành công.
        status = target;
    }

    // Liệt kê các cặp trạng thái nguồn và đích được phép.
    public static boolean isAllowed(ShipmentStatus from, ShipmentStatus to) {
        // Xét vận đơn còn chờ xuất.
        return (from == ShipmentStatus.PENDING
                    // Từ bước chờ chỉ được xuất kho hoặc hủy.
                    && (to == ShipmentStatus.SHIPPED || to == ShipmentStatus.CANCELLED))
                // Xét vận đơn đã xuất kho.
                || (from == ShipmentStatus.SHIPPED
                    // Cho phép đang vận chuyển, giao thành công hoặc giao thất bại.
                    && (to == ShipmentStatus.IN_TRANSIT || to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
                // Xét vận đơn đang trên đường giao.
                || (from == ShipmentStatus.IN_TRANSIT
                    // Kết thúc lần giao bằng thành công hoặc thất bại.
                    && (to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
                // Sau lần giao thất bại chỉ được chuyển về đang vận chuyển để giao lại.
                || (from == ShipmentStatus.FAILED && to == ShipmentStatus.IN_TRANSIT);
    }
    // Dùng chung mẫu ngày/tháng/năm và giờ 24 giờ cho giao diện.
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            // Đổi sang giờ Việt Nam khi định dạng để các máy chủ hiển thị thống nhất.
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    // Loại thuộc tính hiển thị này khỏi JSON; JSP vẫn đọc được getter.
    @JsonIgnore
    // Cung cấp chuỗi thời gian đã định dạng cho JSP.
    public String getUpdatedAtDisplay() {
        // Nếu thiếu thời điểm thì hiển thị chuỗi rỗng, còn lại dùng định dạng đã khai báo.
        return updatedAt == null ? "" : DISPLAY_TIME.format(updatedAt);
    }

}
