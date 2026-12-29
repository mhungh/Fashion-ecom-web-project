-- Chạy sau V012. Cho phép xếp hàng thư báo đã thanh toán (PAID).
ALTER TABLE email_outbox DROP CONSTRAINT IF EXISTS email_outbox_event_type_check;
ALTER TABLE email_outbox ADD CONSTRAINT email_outbox_event_type_check
    CHECK (event_type IN ('PENDING','PAID','CONFIRMED','SHIPPED'));
