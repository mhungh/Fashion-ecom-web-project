-- Chạy sau V010. Mỗi lần nhân viên điều chỉnh tồn có một request_id do trình duyệt sinh.
-- Khóa chính chặn việc cộng hoặc trừ hai lần khi trình duyệt gửi lại yêu cầu đã commit.
CREATE TABLE IF NOT EXISTS inventory_adjustment_requests (
    request_id  UUID PRIMARY KEY,
    variant_id  BIGINT NOT NULL REFERENCES product_variants(id),
    delta       INTEGER NOT NULL CHECK (delta <> 0),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
