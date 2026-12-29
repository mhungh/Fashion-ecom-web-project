// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng BigDecimal để tính tiền.
import java.math.BigDecimal;
import java.util.Objects;

// Snapshot bất biến của một dòng hàng đã mua.
public final class OrderItem {
    // Mọi giao dịch khóa dòng kho theo cùng thứ tự SKU rồi ID để giảm nguy cơ khóa chéo.
    public static final java.util.Comparator<OrderItem> STOCK_LOCK_ORDER =
            // Sắp theo SKU rồi theo ID biến thể khi SKU trùng để các đơn khóa kho cùng thứ tự.
            java.util.Comparator.comparing(OrderItem::sku).thenComparingLong(OrderItem::variantId);

    // Lưu khóa định danh của dòng hàng.
    private final long id;
    // Lưu khóa của đơn hàng liên quan.
    private final long orderId;
    // Lưu khóa biến thể theo màu và cỡ.
    private final long variantId;
    // Lưu mã SKU để nhận diện biến thể.
    private final String sku;
    // Lưu tên sản phẩm tại lúc mua.
    private final String productName;
    // Lưu màu của biến thể lúc mua.
    private final String color;
    // Lưu cỡ của biến thể lúc mua.
    private final String size;
    // Lưu đơn giá đã chốt khi đặt hàng.
    private final BigDecimal unitPrice;
    // Lưu số lượng sản phẩm trên dòng hàng.
    private final int quantity;

    // Tạo dòng hàng gắn với đơn, biến thể và mã SKU.
    public OrderItem(long id, long orderId, long variantId, String sku,
                        // Nhận tên sản phẩm, màu và cỡ lúc mua để lưu bản chụp.
                        String productName, String color, String size,
                        // Nhận đơn giá đã chốt và số lượng dùng tính thành tiền.
                        BigDecimal unitPrice, int quantity) {
        // Mỗi dòng phải đại diện cho ít nhất một sản phẩm được mua.
        if (quantity <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
        // Gán khóa định danh của dòng hàng.
        this.id = id;
        // Gán khóa của đơn hàng liên quan.
        this.orderId = orderId;
        // Gán khóa biến thể theo màu và cỡ.
        this.variantId = variantId;
        // Từ chối null trước khi gán mã SKU để nhận diện biến thể.
        this.sku = Objects.requireNonNull(sku, "sku");
        // Từ chối null trước khi gán tên sản phẩm tại lúc mua.
        this.productName = Objects.requireNonNull(productName, "productName");
        // Gán màu của biến thể lúc mua.
        this.color = color;
        // Gán cỡ của biến thể lúc mua.
        this.size = size;
        // Từ chối null trước khi gán đơn giá đã chốt khi đặt hàng.
        this.unitPrice = Objects.requireNonNull(unitPrice, "unitPrice");
        // Từ chối đơn giá âm nhưng vẫn cho phép giá bằng không.
        if (unitPrice.signum() < 0) throw new IllegalArgumentException("Đơn giá không được âm");
        // Gán số lượng sản phẩm trên dòng hàng.
        this.quantity = quantity;
    }

    // Các getter cho JSP đọc thuộc tính bằng EL; mã Java cũng có thể gọi trực tiếp.
    public long getId() { return id; }  // Đọc khóa chính của dòng hàng tại thời điểm đặt.
    public long id() { return getId(); }  // Cách gọi ngắn của getId().

    public long getOrderId() { return orderId; }  // Đọc ID đơn hàng liên quan.
    public long orderId() { return getOrderId(); }  // Cách gọi ngắn của getOrderId().

    public long getVariantId() { return variantId; }  // Đọc ID biến thể tương ứng màu và cỡ.
    public long variantId() { return getVariantId(); }  // Cách gọi ngắn của getVariantId().

    public String getSku() { return sku; }  // Đọc mã SKU của biến thể.
    public String sku() { return getSku(); }  // Cách gọi ngắn của getSku().

    public String getProductName() { return productName; }  // Đọc tên sản phẩm lúc đặt.
    public String productName() { return getProductName(); }  // Cách gọi ngắn của getProductName().

    public String getColor() { return color; }  // Đọc màu đã chọn.
    public String color() { return getColor(); }  // Cách gọi ngắn của getColor().

    public String getSize() { return size; }  // Đọc cỡ đã chọn.
    public String size() { return getSize(); }  // Cách gọi ngắn của getSize().

    public BigDecimal getUnitPrice() { return unitPrice; }  // Đọc đơn giá lúc mua.
    public BigDecimal unitPrice() { return getUnitPrice(); }  // Cách gọi ngắn của getUnitPrice().

    public int getQuantity() { return quantity; }  // Đọc số lượng đặt mua.
    public int quantity() { return getQuantity(); }  // Cách gọi ngắn của getQuantity().

    public BigDecimal getLineTotal() { return lineTotal(); }  // Giữ tên thuộc tính bean cho JSP và JSON.
    // Dùng đơn giá và số lượng của chính dòng này để tính thành tiền.
    public BigDecimal lineTotal() { return calculateLineTotal(unitPrice, quantity); }

    // Tập trung phép tính để mọi nơi dùng cùng quy tắc cho một dòng hàng.
    public static BigDecimal calculateLineTotal(BigDecimal price, int quantity) {
        // Kiểm tra có đơn giá, giá không âm và số lượng dương.
        if (price == null || price.signum() < 0 || quantity <= 0)
            // Từ chối tính thành tiền khi dữ liệu không hợp lệ.
            throw new IllegalArgumentException("Giá không được âm và số lượng phải lớn hơn 0");
        // Nhân đơn giá với số lượng bằng BigDecimal để giữ độ chính xác.
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
