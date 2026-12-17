-- Never synthesize historical payment/coupon rows; FK validation fails on orphan IDs.
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid='order_payments'::regclass AND conname='fk_order_payment_payment') THEN
        ALTER TABLE order_payments ADD CONSTRAINT fk_order_payment_payment FOREIGN KEY(payment_id) REFERENCES payments(id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid='order_coupons'::regclass AND conname='fk_order_coupon_coupon') THEN
        ALTER TABLE order_coupons ADD CONSTRAINT fk_order_coupon_coupon FOREIGN KEY(coupon_id) REFERENCES coupons(id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid='order_payments'::regclass AND conname='uq_payment_order_pair') THEN
        ALTER TABLE order_payments ADD CONSTRAINT uq_payment_order_pair UNIQUE(payment_id,order_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid='orders'::regclass AND conname='fk_order_primary_payment_pair') THEN
        ALTER TABLE orders ADD CONSTRAINT fk_order_primary_payment_pair FOREIGN KEY(payment_id,id) REFERENCES order_payments(payment_id,order_id);
    END IF;
END $$;
