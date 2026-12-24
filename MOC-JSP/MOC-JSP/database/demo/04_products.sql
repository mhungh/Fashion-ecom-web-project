-- Dữ liệu mẫu, giá tính bằng VND. Chạy lại bỏ qua sản phẩm đã có store_code.
-- Tạo SKU và tồn kho 0 trong cùng giao dịch. Lỗi trùng SKU sẽ rollback.
BEGIN;
LOCK TABLE products, categories IN SHARE ROW EXCLUSIVE MODE;
DO $$
DECLARE
    cat_id BIGINT;
    pid BIGINT;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM products WHERE store_code = 'ether-dress') THEN
        SELECT id INTO cat_id FROM categories WHERE name = 'Đầm nữ' ORDER BY id LIMIT 1;
        IF cat_id IS NULL THEN
            INSERT INTO categories(name) VALUES ('Đầm nữ') RETURNING id INTO cat_id;
        END IF;
        INSERT INTO products(category_id, name, description, store_code, audience, collection_name)
        VALUES (cat_id, 'Ether Dress', 'Đầm trắng dáng dài với lớp choàng mỏng phủ vai và tà váy thả nhẹ phía sau.',
                'ether-dress', 'Nữ', 'Bridal') RETURNING id INTO pid;
        INSERT INTO product_variants(product_id, sku, size, color, price) VALUES
            (pid, 'MOC-ETHER-DRESS-1-S', 'S', 'Trắng', 2190000.00),
            (pid, 'MOC-ETHER-DRESS-1-M', 'M', 'Trắng', 2190000.00),
            (pid, 'MOC-ETHER-DRESS-1-L', 'L', 'Trắng', 2190000.00);
        INSERT INTO inventory_items(inventory_id, variant_id, sku, on_hand, reserved)
        SELECT 1, id, sku, 0, 0 FROM product_variants WHERE product_id = pid;
        INSERT INTO product_images(product_id, filename, color, sort_order, is_primary, is_closeup, zoom) VALUES
            (pid, '03c3ee5a-664b-50d1-8c9f-ad108b17b327.png', 'Trắng', 0, true, false, false),
            (pid, 'b6b78aa7-5575-552e-92c4-fa2f9d093ea2.png', 'Trắng', 1, false, false, false),
            (pid, 'acd25830-5561-5c82-8c2a-6680ec3759a3.png', 'Trắng', 2, false, true, true);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM products WHERE store_code = 'cecilia-skirt') THEN
        SELECT id INTO cat_id FROM categories WHERE name = 'Chân váy nữ' ORDER BY id LIMIT 1;
        IF cat_id IS NULL THEN
            INSERT INTO categories(name) VALUES ('Chân váy nữ') RETURNING id INTO cat_id;
        END IF;
        INSERT INTO products(category_id, name, description, store_code, audience, collection_name)
        VALUES (cat_id, 'Cecilia Skirt', 'Chân váy màu ngà dáng dài với đường xẻ sau, ôm nhẹ từ eo xuống hông.',
                'cecilia-skirt', 'Nữ', 'Bridal') RETURNING id INTO pid;
        INSERT INTO product_variants(product_id, sku, size, color, price) VALUES
            (pid, 'MOC-CECILIA-SKIRT-1-S', 'S', 'Ngà', 1190000.00),
            (pid, 'MOC-CECILIA-SKIRT-1-M', 'M', 'Ngà', 1190000.00),
            (pid, 'MOC-CECILIA-SKIRT-1-L', 'L', 'Ngà', 1190000.00);
        INSERT INTO inventory_items(inventory_id, variant_id, sku, on_hand, reserved)
        SELECT 1, id, sku, 0, 0 FROM product_variants WHERE product_id = pid;
        INSERT INTO product_images(product_id, filename, color, sort_order, is_primary, is_closeup, zoom) VALUES
            (pid, 'c4c7e9cb-a709-59f3-b147-9314981807af.png', 'Ngà', 0, true, false, false),
            (pid, '6bde3464-1940-5c12-8af5-e3d88ee7a693.png', 'Ngà', 1, false, true, true);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM products WHERE store_code = 'caily-dress') THEN
        SELECT id INTO cat_id FROM categories WHERE name = 'Đầm nữ' ORDER BY id LIMIT 1;
        IF cat_id IS NULL THEN
            INSERT INTO categories(name) VALUES ('Đầm nữ') RETURNING id INTO cat_id;
        END IF;
        INSERT INTO products(category_id, name, description, store_code, audience, collection_name)
        VALUES (cat_id, 'Caily Dress', 'Đầm dài lệch vai, phần thân rủ nhẹ và dây mảnh vắt ngang lưng. Có hai lựa chọn màu.',
                'caily-dress', 'Nữ', 'Bridal') RETURNING id INTO pid;
        INSERT INTO product_variants(product_id, sku, size, color, price) VALUES
            (pid, 'MOC-CAILY-DRESS-1-S', 'S', 'Kem', 1790000.00),
            (pid, 'MOC-CAILY-DRESS-1-M', 'M', 'Kem', 1790000.00),
            (pid, 'MOC-CAILY-DRESS-1-L', 'L', 'Kem', 1790000.00),
            (pid, 'MOC-CAILY-DRESS-2-S', 'S', 'Baby Blue', 1790000.00),
            (pid, 'MOC-CAILY-DRESS-2-M', 'M', 'Baby Blue', 1790000.00),
            (pid, 'MOC-CAILY-DRESS-2-L', 'L', 'Baby Blue', 1790000.00);
        INSERT INTO inventory_items(inventory_id, variant_id, sku, on_hand, reserved)
        SELECT 1, id, sku, 0, 0 FROM product_variants WHERE product_id = pid;
        INSERT INTO product_images(product_id, filename, color, sort_order, is_primary, is_closeup, zoom) VALUES
            (pid, 'c79b3241-79fd-5aea-8077-e4fb0ce7378f.png', 'Kem', 0, true, false, false),
            (pid, '44c3fd2b-73dc-5a7a-a59a-81228cbbe6f4.png', 'Kem', 1, false, true, true),
            (pid, '188de1cc-4729-5c27-8afc-06c23afabac3.png', 'Baby Blue', 0, false, false, false),
            (pid, '405de56f-9c81-543d-8f7c-820d97768e20.png', 'Baby Blue', 1, false, true, false),
            (pid, 'c0f62bfb-c27c-55cd-8205-a8d4dbbe7d37.webp', 'Baby Blue', 2, false, false, false);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM products WHERE store_code = 'noah-pant') THEN
        SELECT id INTO cat_id FROM categories WHERE name = 'Quần nam' ORDER BY id LIMIT 1;
        IF cat_id IS NULL THEN
            INSERT INTO categories(name) VALUES ('Quần nam') RETURNING id INTO cat_id;
        END IF;
        INSERT INTO products(category_id, name, description, store_code, audience, collection_name)
        VALUES (cat_id, 'Noah Pant', 'Quần đen ống rộng, ly trước chạy dọc thân quần. Đường cạp gọn với đỉa thắt lưng.',
                'noah-pant', 'Nam', 'Mute') RETURNING id INTO pid;
        INSERT INTO product_variants(product_id, sku, size, color, price) VALUES
            (pid, 'MOC-NOAH-PANT-1-S', 'S', 'Đen', 890000.00),
            (pid, 'MOC-NOAH-PANT-1-M', 'M', 'Đen', 890000.00),
            (pid, 'MOC-NOAH-PANT-1-L', 'L', 'Đen', 890000.00);
        INSERT INTO inventory_items(inventory_id, variant_id, sku, on_hand, reserved)
        SELECT 1, id, sku, 0, 0 FROM product_variants WHERE product_id = pid;
        INSERT INTO product_images(product_id, filename, color, sort_order, is_primary, is_closeup, zoom) VALUES
            (pid, '5baca528-2276-5898-ad7d-1348a9ad9caa.jpg', 'Đen', 0, true, false, false),
            (pid, '8f4ffff6-1bd3-554b-89ef-cc907969ae17.jpg', 'Đen', 1, false, false, false),
            (pid, 'f74a7545-fc4b-583b-8f2d-3000ac3b4b8b.jpg', 'Đen', 2, false, false, false),
            (pid, '0b90c718-3630-5026-b8e2-01420aec7741.jpg', 'Đen', 3, false, true, false);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM products WHERE store_code = 'slay-skirt') THEN
        SELECT id INTO cat_id FROM categories WHERE name = 'Chân váy nữ' ORDER BY id LIMIT 1;
        IF cat_id IS NULL THEN
            INSERT INTO categories(name) VALUES ('Chân váy nữ') RETURNING id INTO cat_id;
        END IF;
        INSERT INTO products(category_id, name, description, store_code, audience, collection_name)
        VALUES (cat_id, 'Slay Skirt', 'Chân váy ngắn màu nâu có bề mặt bóng nhẹ, kết hợp viền ren đen tương phản.',
                'slay-skirt', 'Nữ', 'Mute') RETURNING id INTO pid;
        INSERT INTO product_variants(product_id, sku, size, color, price) VALUES
            (pid, 'MOC-SLAY-SKIRT-1-S', 'S', 'Nâu', 790000.00),
            (pid, 'MOC-SLAY-SKIRT-1-M', 'M', 'Nâu', 790000.00),
            (pid, 'MOC-SLAY-SKIRT-1-L', 'L', 'Nâu', 790000.00);
        INSERT INTO inventory_items(inventory_id, variant_id, sku, on_hand, reserved)
        SELECT 1, id, sku, 0, 0 FROM product_variants WHERE product_id = pid;
        INSERT INTO product_images(product_id, filename, color, sort_order, is_primary, is_closeup, zoom) VALUES
            (pid, '83b2c8fb-9981-567b-8630-2df4cc35f424.jpg', 'Nâu', 0, true, false, false),
            (pid, '2924cde5-6dc2-51a0-a9e5-e2c2565c46f0.jpg', 'Nâu', 1, false, false, false),
            (pid, '0c45fee3-64da-518a-b158-026226140139.jpg', 'Nâu', 2, false, true, false),
            (pid, 'ea1dd90f-4353-5159-92ff-0684584f54f0.jpg', 'Nâu', 3, false, false, false);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM products WHERE store_code = 'racer-jacket') THEN
        SELECT id INTO cat_id FROM categories WHERE name = 'Áo khoác nam' ORDER BY id LIMIT 1;
        IF cat_id IS NULL THEN
            INSERT INTO categories(name) VALUES ('Áo khoác nam') RETURNING id INTO cat_id;
        END IF;
        INSERT INTO products(category_id, name, description, store_code, audience, collection_name)
        VALUES (cat_id, 'Racer Jacket', 'Áo khoác nâu đậm với cổ bẻ, khóa kéo dọc thân và hai túi bên hông.',
                'racer-jacket', 'Nam', 'Mute') RETURNING id INTO pid;
        INSERT INTO product_variants(product_id, sku, size, color, price) VALUES
            (pid, 'MOC-RACER-JACKET-1-S', 'S', 'Nâu đậm', 1590000.00),
            (pid, 'MOC-RACER-JACKET-1-M', 'M', 'Nâu đậm', 1590000.00),
            (pid, 'MOC-RACER-JACKET-1-L', 'L', 'Nâu đậm', 1590000.00);
        INSERT INTO inventory_items(inventory_id, variant_id, sku, on_hand, reserved)
        SELECT 1, id, sku, 0, 0 FROM product_variants WHERE product_id = pid;
        INSERT INTO product_images(product_id, filename, color, sort_order, is_primary, is_closeup, zoom) VALUES
            (pid, 'ece4b672-b5b5-5ff0-97a4-72455a049601.jpg', 'Nâu đậm', 0, true, false, false),
            (pid, 'e621689a-d626-59d3-96e5-f43b25f5e7fc.jpg', 'Nâu đậm', 1, false, false, false),
            (pid, '9ea466b0-bf1e-54a0-bfc7-d370575431f0.jpg', 'Nâu đậm', 2, false, false, false),
            (pid, '4bf6b937-12ef-566a-98f6-2abb6a23d395.jpg', 'Nâu đậm', 3, false, true, true),
            (pid, '67b7e4c0-2e1b-5278-bc91-e2cb0c68803f.jpg', 'Nâu đậm', 4, false, false, false);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM products WHERE store_code = 'moonlit-dress') THEN
        SELECT id INTO cat_id FROM categories WHERE name = 'Đầm nữ' ORDER BY id LIMIT 1;
        IF cat_id IS NULL THEN
            INSERT INTO categories(name) VALUES ('Đầm nữ') RETURNING id INTO cat_id;
        END IF;
        INSERT INTO products(category_id, name, description, store_code, audience, collection_name)
        VALUES (cat_id, 'Moonlit Dress', 'Đầm đen dáng ngắn, phần cổ yếm xếp nhẹ và đường viền ren mềm ở gấu váy.',
                'moonlit-dress', 'Nữ', 'Mute') RETURNING id INTO pid;
        INSERT INTO product_variants(product_id, sku, size, color, price) VALUES
            (pid, 'MOC-MOONLIT-DRESS-1-S', 'S', 'Đen', 1290000.00),
            (pid, 'MOC-MOONLIT-DRESS-1-M', 'M', 'Đen', 1290000.00),
            (pid, 'MOC-MOONLIT-DRESS-1-L', 'L', 'Đen', 1290000.00);
        INSERT INTO inventory_items(inventory_id, variant_id, sku, on_hand, reserved)
        SELECT 1, id, sku, 0, 0 FROM product_variants WHERE product_id = pid;
        INSERT INTO product_images(product_id, filename, color, sort_order, is_primary, is_closeup, zoom) VALUES
            (pid, '2206d8e8-add3-55d5-b9f8-557e63a61769.jpg', 'Đen', 0, true, false, false),
            (pid, '78a5dfab-0065-5413-8ab5-a6043fd6d773.jpg', 'Đen', 1, false, false, false),
            (pid, '953d4339-f256-5abe-b974-b6f775ebe69b.jpg', 'Đen', 2, false, false, false),
            (pid, '41aee6d1-c58a-569b-9073-e1f96bb664fe.jpg', 'Đen', 3, false, true, false);
    END IF;
END;
$$;
COMMIT;
