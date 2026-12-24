-- Chạy sau 02_catalog.sql. Không sửa dữ liệu có sẵn.
BEGIN;
ALTER TABLE products
    ADD COLUMN IF NOT EXISTS store_code VARCHAR(100),
    ADD COLUMN IF NOT EXISTS audience VARCHAR(20),
    ADD COLUMN IF NOT EXISTS collection_name VARCHAR(100);
CREATE UNIQUE INDEX IF NOT EXISTS uq_products_store_code ON products(store_code);
-- color NULL là ảnh dùng chung. is_primary vẫn duy nhất trên toàn sản phẩm.
ALTER TABLE product_images
    ADD COLUMN IF NOT EXISTS color VARCHAR(100),
    ADD COLUMN IF NOT EXISTS is_closeup BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS zoom BOOLEAN NOT NULL DEFAULT false;
COMMIT;
