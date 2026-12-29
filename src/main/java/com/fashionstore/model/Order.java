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
    // Lưu khóa định danh của đơn hàng.
    private final long id;
    // Lưu mã đơn hiển thị cho người dùng.
    private final String orderNumber;
    // Lưu khóa của khách đặt hàng.
    private final long customerId;
    // Lưu khóa khoản thanh toán chính, có thể trống.
    private final Long paymentId;
    // Lưu trạng thái hiện tại.
    private OrderStatus status;
    // Lưu các khoản tiền đã chốt của đơn.
    private final Amounts amounts;
    // Lưu thông tin giao hàng lúc đặt.
    private final DeliverySnapshot delivery;
    // Lưu thời điểm tạo bản ghi.
    private final OffsetDateTime createdAt;
    // Lưu thời điểm cập nhật gần nhất.
    private final OffsetDateTime updatedAt;
    // Khởi tạo danh sách rỗng để có thể duyệt ngay cả khi chưa nạp chi tiết.
    private List<OrderItem> items = List.of();

    // Nhận các giá trị của đơn hàng theo thứ tự tham số bên dưới.
    public Order(long id, String orderNumber, long customerId, Long paymentId,
                    // Nhận trạng thái đơn, tiền hàng và khoản giảm giá.
                    OrderStatus status, BigDecimal subtotal, BigDecimal discount,
                    // Nhận phí giao hàng và tổng cuối cùng để đối chiếu phép tính.
                    BigDecimal shippingFee, BigDecimal total,
                    // Nhận thông tin người nhận tại thời điểm đặt hàng.
                    String recipientName, String recipientPhone, String shippingAddress,
                    // Nhận hai mốc thời gian tạo và cập nhật đơn.
                    OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        // Gán khóa định danh của đơn hàng.
        this.id = id;
        // Từ chối null trước khi gán mã đơn hiển thị cho người dùng.
        this.orderNumber = Objects.requireNonNull(orderNumber, "orderNumber");
        // Gán khóa của khách đặt hàng.
        this.customerId = customerId;
        // Gán khóa khoản thanh toán chính, có thể trống.
        this.paymentId = paymentId;
        // Từ chối null trước khi gán trạng thái hiện tại.
        this.status = Objects.requireNonNull(status, "status");
        // Gom các khoản tiền vào một đối tượng có kiểm tra tổng.
        this.amounts = new Amounts(subtotal, discount, shippingFee, total);
        // Chụp lại thông tin giao hàng để đơn cũ giữ địa chỉ lúc mua.
        this.delivery = new DeliverySnapshot(recipientName, recipientPhone, shippingAddress);
        // Gán thời điểm tạo bản ghi.
        this.createdAt = createdAt;
        // Gán thời điểm cập nhật gần nhất.
        this.updatedAt = updatedAt;
    }

    // Các getter cho JSP đọc thuộc tính bằng EL; mã Java cũng có thể gọi trực tiếp.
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
    // Gắn các dòng hàng đã tải vào đúng đơn.
    public void setItems(List<OrderItem> items) {
        // Sao chép danh sách để bên gọi không thể thay đổi cấu trúc của nó.
        List<OrderItem> snapshot = List.copyOf(items);
        // Kiểm tra có dòng nào mang ID của đơn khác hay không.
        if (snapshot.stream().anyMatch(item -> item.orderId() != id))
            // Từ chối cả danh sách nếu có dòng thuộc đơn khác.
            throw new IllegalArgumentException("Dòng hàng phải thuộc đơn này");
        // Chỉ thay danh sách sau khi mọi dòng đã qua kiểm tra.
        this.items = snapshot;
    }

    // Tính tổng tiền hàng từ các dòng hiện có, trước giảm giá và phí giao.
    public BigDecimal calculate() {
        // Báo lỗi nếu chưa có dòng hàng để tính.
        if (items.isEmpty()) throw new IllegalStateException("Đơn chưa có sản phẩm nên không tính được tiền");
        // Cộng thành tiền từng dòng bằng BigDecimal, bắt đầu từ số không.
        return items.stream().map(OrderItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Chỉ đơn chờ xác nhận mới được chuyển sang đã xác nhận.
    public void confirm() { requireStatus(OrderStatus.PENDING); status = OrderStatus.CONFIRMED; }
    // Chỉ bắt đầu chuẩn bị sau khi đơn đã được xác nhận.
    public void startProcessing() { requireStatus(OrderStatus.CONFIRMED); status = OrderStatus.PROCESSING; }
    // Ghi nhận gửi hàng khi đơn đang được chuẩn bị.
    public void markShipped() { requireStatus(OrderStatus.PROCESSING); status = OrderStatus.SHIPPED; }
    // Chỉ đánh dấu đã giao sau bước gửi hàng.
    public void markDelivered() { requireStatus(OrderStatus.SHIPPED); status = OrderStatus.DELIVERED; }

    // Còn hủy được khi hàng chưa rời kho. JSP dùng để quyết định có hiện nút hủy.
    @JsonIgnore
    public boolean isCancellable() {
        return status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED || status == OrderStatus.PROCESSING;
    }

    // Hủy đơn khi có lý do và trạng thái còn cho phép.
    public void cancel(String reason) {
        // Chặn lý do bị thiếu hoặc chỉ gồm khoảng trắng.
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Cần nhập lý do hủy");
        // Chỉ cho phép hủy ở ba trạng thái trước khi gửi hàng.
        if (status != OrderStatus.PENDING && status != OrderStatus.CONFIRMED && status != OrderStatus.PROCESSING)
            // Báo trạng thái hiện tại để giải thích vì sao không thể hủy.
            throw new IllegalStateException("Không hủy được đơn đang ở trạng thái " + status);
        // Ghi trạng thái đã hủy vào đối tượng đơn.
        status = OrderStatus.CANCELLED;
    }

    // Tính số tiền phải trả theo cùng một công thức cho toàn bộ đơn.
    public static BigDecimal calculatePayableAmount(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee) {
        // Kiểm tra thành phần tiền này đã được cung cấp trước khi tính toán.
        Objects.requireNonNull(subtotal, "subtotal");
        // Kiểm tra thành phần tiền này đã được cung cấp trước khi tính toán.
        Objects.requireNonNull(discount, "discount");
        // Kiểm tra thành phần tiền này đã được cung cấp trước khi tính toán.
        Objects.requireNonNull(shippingFee, "shippingFee");
        // Loại tiền hàng âm, giảm giá âm hoặc giảm nhiều hơn tiền hàng.
        if (subtotal.signum() < 0 || discount.signum() < 0 || discount.compareTo(subtotal) > 0
                // Loại cả phí giao hàng âm.
                || shippingFee.signum() < 0)
            // Báo lỗi đầu vào nếu bất kỳ điều kiện tiền nào bị vi phạm.
            throw new IllegalArgumentException("Số tiền của đơn không hợp lệ");
        // Lấy tiền hàng trừ giảm giá rồi cộng phí giao.
        return subtotal.subtract(discount).add(shippingFee);
    }

    // Dùng chung phép kiểm tra trạng thái nguồn cho các bước chuyển đơn.
    private void requireStatus(OrderStatus expected) {
        // Từ chối chuyển bước nếu trạng thái thực tế khác trạng thái yêu cầu.
        if (status != expected) throw new IllegalStateException("Không chuyển được trạng thái đơn từ " + status);
    }

    // Giữ bốn khoản tiền cùng nhau để kiểm tra tính nhất quán khi tạo đơn.
    private record Amounts(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee, BigDecimal total) {
        // Kiểm tra các tham số ngay trong hàm khởi tạo rút gọn của record.
        private Amounts {
            // So sánh tổng được truyền vào với tổng tính lại theo giá trị số.
            if (total == null || total.compareTo(calculatePayableAmount(subtotal, discount, shippingFee)) != 0)
                // Từ chối tổng bị thiếu hoặc không khớp công thức.
                throw new IllegalArgumentException("Tổng tiền không khớp các khoản của đơn");
        }
    }

    // Giữ cố định thông tin nhận hàng của đơn tại thời điểm mua.
    private record DeliverySnapshot(String recipientName, String recipientPhone, String shippingAddress) {
        // Kiểm tra dữ liệu giao hàng trước khi record được tạo.
        private DeliverySnapshot {
            // Yêu cầu trường giao hàng này có giá trị khác null.
            Objects.requireNonNull(recipientName, "recipientName");
            // Yêu cầu trường giao hàng này có giá trị khác null.
            Objects.requireNonNull(recipientPhone, "recipientPhone");
            // Yêu cầu trường giao hàng này có giá trị khác null.
            Objects.requireNonNull(shippingAddress, "shippingAddress");
        }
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
