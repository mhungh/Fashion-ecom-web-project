-- Chạy sau V008 trong một transaction. Giữ nguyên các khoản COD cũ.
ALTER TABLE payments DROP CONSTRAINT IF EXISTS payments_method_check;
ALTER TABLE payments ADD CONSTRAINT payments_method_check CHECK (method IN ('COD','VNPAY'));
ALTER TABLE payments ADD COLUMN IF NOT EXISTS vnp_transaction_no VARCHAR(64) UNIQUE;
