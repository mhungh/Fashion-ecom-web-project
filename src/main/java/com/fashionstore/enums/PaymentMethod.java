package com.fashionstore.enums;
public enum PaymentMethod {
    COD("Thanh toán khi nhận hàng"),
    VNPAY("Thanh toán qua VNPAY (thử nghiệm)");

    private final String label;

    PaymentMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
}
