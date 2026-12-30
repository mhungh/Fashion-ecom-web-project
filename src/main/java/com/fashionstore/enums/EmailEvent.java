package com.fashionstore.enums;

/** Sự kiện của đơn cần gửi thư cho khách; khớp ràng buộc email_outbox.event_type. */
public enum EmailEvent { PENDING, PAID, CONFIRMED, SHIPPED, CANCELLED, REFUNDED }
