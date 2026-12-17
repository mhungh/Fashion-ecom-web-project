-- Run after V004, before V005; read-only. All bad-reference counts must be 0.
SELECT 'inventory_variant_or_sku_mismatch' AS check_name,count(*) AS issues
FROM inventory_items i LEFT JOIN product_variants v ON v.id=i.variant_id AND v.sku=i.sku WHERE v.id IS NULL
UNION ALL
SELECT 'cart_items_without_variant',count(*)
FROM cart_items i LEFT JOIN product_variants v ON v.id=i.variant_id WHERE v.id IS NULL
UNION ALL
SELECT 'order_items_without_variant',count(*)
FROM order_items i LEFT JOIN product_variants v ON v.id=i.variant_id WHERE v.id IS NULL;
