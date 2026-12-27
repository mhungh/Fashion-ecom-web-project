-- Chạy sau V011. Ghi lại ai điều chỉnh tồn và vì sao.
-- Hai cột cho phép NULL vì các dòng tạo trước V012 không có thông tin này.
ALTER TABLE inventory_adjustment_requests
    ADD COLUMN IF NOT EXISTS staff_id BIGINT REFERENCES staff(user_id),
    ADD COLUMN IF NOT EXISTS reason VARCHAR(500);

CREATE INDEX IF NOT EXISTS idx_inventory_adjustments_created
    ON inventory_adjustment_requests(created_at DESC);
