// Gói model biểu diễn dữ liệu nghiệp vụ.
package com.fashionstore.model;

// Sử dụng BigDecimal để tính tiền.
import java.math.BigDecimal;
import java.util.Objects;

// Snapshot bất biến của một dòng hàng đã mua.
public final class OrderItem {
    // Mọi giao dịch khóa dòng kho theo cùng thứ tự SKU rồi ID để giảm nguy cơ khóa chéo.
    public static final java.util.Comparator<OrderItem> STOCK_LOCK_ORDER =
            java.util.Comparator.comparing(OrderItem::sku).thenComparingLong(OrderItem::variantId);

    private final long id;
    private final long orderId;
    private final long variantId;
    private final String sku;
    private final String productName;
    private final String color;
    private final String size;
    private final BigDecimal unitPrice;
    private final int quantity;

    public OrderItem(long id, long orderId, long variantId, String sku,
                        String productName, String color, String size,
                        BigDecimal unitPrice, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
        this.id = id;
        this.orderId = orderId;
        this.variantId = variantId;
        this.sku = Objects.requireNonNull(sku, "sku");
        this.productName = Objects.requireNonNull(productName, "productName");
        this.color = color;
        this.size = size;
        this.unitPrice = Objects.requireNonNull(unitPrice, "unitPrice");
        if (unitPrice.signum() < 0) throw new IllegalArgumentException("unitPrice must not be negative");
        this.quantity = quantity;
    }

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
    public BigDecimal lineTotal() { return calculateLineTotal(unitPrice, quantity); }

    public static BigDecimal calculateLineTotal(BigDecimal price, int quantity) {
        if (price == null || price.signum() < 0 || quantity <= 0)
            throw new IllegalArgumentException("price must be non-negative and quantity must be positive");
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
