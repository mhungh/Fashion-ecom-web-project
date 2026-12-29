package com.fashionstore.enums;
public enum PaymentStatus {
    PENDING("Chờ thanh toán"),
    PAID("Đã thanh toán"),
    FAILED("Thanh toán thất bại"),
    CANCELLED("Đã hủy"),
    REFUNDED("Đã hoàn tiền");

    private final String label;

    PaymentStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
