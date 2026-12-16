package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class Order {
    private long id;
    private String orderNumber;
    private long customerId;
    private Long paymentId;
    private OrderStatus status;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal shippingFee;
    private BigDecimal total;
    private String recipientName;
    private String recipientPhone;
    private String shippingAddress;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private java.util.List<OrderItem> items = java.util.List.of();

    public Order() {}

    public Order(long id, String orderNumber, long customerId, Long paymentId,
                    OrderStatus status, BigDecimal subtotal, BigDecimal discount,
                    BigDecimal shippingFee, BigDecimal total,
                    String recipientName, String recipientPhone, String shippingAddress,
                    OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.orderNumber = orderNumber;
        this.customerId = customerId;
        this.paymentId = paymentId;
        this.status = status;
        this.subtotal = subtotal;
        this.discount = discount;
        this.shippingFee = shippingFee;
        this.total = total;
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.shippingAddress = shippingAddress;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long id() { return getId(); }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public String orderNumber() { return getOrderNumber(); }

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }
    public long customerId() { return getCustomerId(); }

    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
    public Long paymentId() { return getPaymentId(); }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public OrderStatus status() { return getStatus(); }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal subtotal() { return getSubtotal(); }

    public BigDecimal getDiscount() { return discount; }
    public void setDiscount(BigDecimal discount) { this.discount = discount; }
    public BigDecimal discount() { return getDiscount(); }

    public BigDecimal getShippingFee() { return shippingFee; }
    public void setShippingFee(BigDecimal shippingFee) { this.shippingFee = shippingFee; }
    public BigDecimal shippingFee() { return getShippingFee(); }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public BigDecimal total() { return getTotal(); }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public String recipientName() { return getRecipientName(); }

    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }
    public String recipientPhone() { return getRecipientPhone(); }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
    public String shippingAddress() { return getShippingAddress(); }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime createdAt() { return getCreatedAt(); }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public OffsetDateTime updatedAt() { return getUpdatedAt(); }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public java.util.List<OrderItem> getItems() { return items; }
    public void setItems(java.util.List<OrderItem> items) { this.items = java.util.List.copyOf(items); }

    public static BigDecimal calculate(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee) {
        return subtotal.subtract(discount).add(shippingFee);
    }
}
