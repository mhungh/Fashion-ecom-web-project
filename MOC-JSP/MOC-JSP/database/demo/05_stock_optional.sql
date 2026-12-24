-- CHỈ dùng trên DB demo mới, chạy một lần nếu cần thử thêm giỏ hàng.
-- Không chạy ở cửa hàng thật. Không tạo đơn, không cập nhật reserved.
UPDATE inventory_items i SET on_hand = 5, updated_at = now()
FROM product_variants v JOIN products p ON p.id = v.product_id
WHERE i.variant_id = v.id AND i.inventory_id = 1 AND i.on_hand = 0 AND i.reserved = 0
  AND v.sku LIKE 'MOC-%' AND p.store_code IN ('moonlit-dress', 'racer-jacket', 'slay-skirt', 'noah-pant', 'caily-dress', 'cecilia-skirt', 'ether-dress')
  AND NOT EXISTS (SELECT 1 FROM order_items o WHERE o.variant_id = v.id);
