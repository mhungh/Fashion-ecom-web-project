package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.integration.inventory.InventoryStockPort;
import java.math.*;
import java.sql.*;

public class ProductService {
    private final ProductVariantDAO variants = new ProductVariantDAO();
    private final InventoryStockPort inventory;

    public ProductService(InventoryStockPort inventory) {
        this.inventory = inventory;
    }

    public static String required(String value, int max) {
        if (value == null || value.isBlank() || value.strip().length() > max)
            throw new IllegalArgumentException("Missing or too long text field");
        return value.strip();
    }

    public static BigDecimal price(String text) {
        String value = required(text, 100);
        if (!value.matches("[0-9]+([.][0-9]+)?")) throw new IllegalArgumentException("Invalid price");
        BigDecimal price = new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
        if (price.precision() > 12) throw new IllegalArgumentException("Price exceeds NUMERIC(12,2)");
        return price;
    }

    public long createProduct(Connection c, long categoryId, String name, String description) throws SQLException {
        return new ProductDAO().create(c, categoryId, required(name, 255), description);
    }

    public void updateProduct(Connection c, long id, String name, String description) throws SQLException {
        new ProductDAO().update(c, id, required(name, 255), description);
    }

    public long createVariant(Connection c, long productId, String sku, String size, String color, String amount)
            throws SQLException {
        if (c.getAutoCommit()) throw new SQLException("Variant creation requires an active transaction");
        sku = required(sku, 100);
        long id = variants.create(c, productId, sku, required(size, 100), required(color, 100), price(amount));
        inventory.create(c, id, sku);
        return id;
    }

    public void updateVariant(Connection c, long id, String sku, String size, String color, String amount)
            throws SQLException {
        sku = required(sku, 100);
        variants.update(c, id, sku, required(size, 100), required(color, 100), price(amount));
        inventory.rename(c, id, sku);
    }

    public void deleteVariant(Connection c, long id) throws SQLException {
        // Serialize with updates before touching inventory. The order FK protects historical lines.
        variants.lock(c, id);
        inventory.removeEmpty(c, id);
        variants.delete(c, id);
    }
}
