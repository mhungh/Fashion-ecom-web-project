-- Chạy sau V014. Cho phép xếp hàng thư báo đã hoàn tiền (REFUNDED).
ALTER TABLE email_outbox DROP CONSTRAINT IF EXISTS email_outbox_event_type_check;
ALTER TABLE email_outbox ADD CONSTRAINT email_outbox_event_type_check
    CHECK (event_type IN ('PENDING','PAID','CONFIRMED','SHIPPED','CANCELLED','REFUNDED'));
