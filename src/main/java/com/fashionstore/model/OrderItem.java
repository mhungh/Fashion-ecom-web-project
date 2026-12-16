package com.fashionstore.model;

import java.math.BigDecimal;

public class OrderItem {
    private long id;
    private long orderId;
    private long variantId;
    private String sku;
    private String productName;
    private String color;
    private String size;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal lineTotal;

    public OrderItem() {}

    public OrderItem(long id, long orderId, long variantId, String sku,
                        String productName, String color, String size,
                        BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
        this.id = id;
        this.orderId = orderId;
        this.variantId = variantId;
        this.sku = sku;
        this.productName = productName;
        this.color = color;
        this.size = size;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long id() { return getId(); }

    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }
    public long orderId() { return getOrderId(); }

    public long getVariantId() { return variantId; }
    public void setVariantId(long variantId) { this.variantId = variantId; }
    public long variantId() { return getVariantId(); }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String sku() { return getSku(); }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String productName() { return getProductName(); }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String color() { return getColor(); }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public String size() { return getSize(); }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal unitPrice() { return getUnitPrice(); }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public int quantity() { return getQuantity(); }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    public BigDecimal lineTotal() { return getLineTotal(); }

    public static BigDecimal calculateLineTotal(BigDecimal price, int quantity) {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
