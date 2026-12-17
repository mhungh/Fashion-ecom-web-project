-- Apply after V004 and the read-only catalog preflight; transaction required.
-- If legacy inventory/cart/order IDs lack matching variants, validation fails and rolls back.
-- For a legacy DB import real catalog rows preserving original IDs/SKUs before final validation
-- (coordinate with migration owner; never invent products or remove order history).
DO $migration$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='fk_inventory_variant_sku' AND conrelid='inventory_items'::regclass) THEN
        ALTER TABLE inventory_items ADD CONSTRAINT fk_inventory_variant_sku
            FOREIGN KEY (variant_id,sku) REFERENCES product_variants(id,sku) NOT VALID;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='fk_cart_variant' AND conrelid='cart_items'::regclass) THEN
        ALTER TABLE cart_items ADD CONSTRAINT fk_cart_variant FOREIGN KEY (variant_id) REFERENCES product_variants(id) NOT VALID;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='fk_order_variant' AND conrelid='order_items'::regclass) THEN
        ALTER TABLE order_items ADD CONSTRAINT fk_order_variant FOREIGN KEY (variant_id) REFERENCES product_variants(id) NOT VALID;
    END IF;
END;
$migration$;
ALTER TABLE inventory_items VALIDATE CONSTRAINT fk_inventory_variant_sku;
ALTER TABLE cart_items VALIDATE CONSTRAINT fk_cart_variant;
ALTER TABLE order_items VALIDATE CONSTRAINT fk_order_variant;
-- For any real variants imported by agreement, ensure their central stock row exists.
INSERT INTO inventory_items(inventory_id,variant_id,sku,on_hand,reserved)
SELECT 1,v.id,v.sku,0,0 FROM product_variants v
WHERE NOT EXISTS (SELECT 1 FROM inventory_items i WHERE i.variant_id=v.id);
