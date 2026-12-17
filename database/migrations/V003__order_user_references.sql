-- Run AFTER 01_schema.sql and 02_user_cart_schema.sql.
-- Execute in one transaction (psql --single-transaction or TransactionManager).
-- Existing orphan data must be resolved by the team; never delete or invent references.
DO $migration$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'fk_orders_customer' AND conrelid = 'orders'::regclass
    ) THEN
        ALTER TABLE orders ADD CONSTRAINT fk_orders_customer
            FOREIGN KEY (customer_id) REFERENCES customers(user_id) NOT VALID;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'fk_history_staff' AND conrelid = 'order_status_history'::regclass
    ) THEN
        ALTER TABLE order_status_history ADD CONSTRAINT fk_history_staff
            FOREIGN KEY (changed_by_staff_id) REFERENCES staff(user_id) NOT VALID;
    END IF;
END;
$migration$;

ALTER TABLE orders VALIDATE CONSTRAINT fk_orders_customer;
ALTER TABLE order_status_history VALIDATE CONSTRAINT fk_history_staff;

-- A NULL actor is valid under the existing history schema.
-- Variant, coupon and payment FKs wait for corresponding module migrations.
