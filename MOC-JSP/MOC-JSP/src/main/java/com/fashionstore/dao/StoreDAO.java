package com.fashionstore.dao;

import com.fashionstore.dto.StoreProduct;
import com.fashionstore.dto.StoreProduct.Colour;
import com.fashionstore.dto.StoreProduct.Variant;
import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class StoreDAO {
    // Hai truy vấn cho cả danh sách, không truy vấn thêm cho từng màu hay từng cỡ.
    public Map<Long, StoreProduct> list(Connection c) throws SQLException {
        String sql = """
            SELECT p.id, p.name, p.description, p.store_code, p.audience, p.collection_name,
                   k.name AS category, k.id AS category_id, v.id AS variant_id,
                   v.sku, v.size, v.color, v.price, coalesce(i.on_hand-i.reserved,0) AS available,
                   coalesce(s.sold,0) AS sold
            FROM products p
            JOIN categories k ON k.id=p.category_id AND k.active
            JOIN product_variants v ON v.product_id=p.id AND v.active
            LEFT JOIN inventory_items i ON i.inventory_id=1 AND i.variant_id=v.id
            LEFT JOIN (
                SELECT oi.variant_id, sum(oi.quantity) AS sold
                FROM order_items oi JOIN orders o ON o.id=oi.order_id
                WHERE o.status='DELIVERED' GROUP BY oi.variant_id
            ) s ON s.variant_id=v.id
            WHERE p.active
            ORDER BY p.id DESC, v.id
            """;
        Map<Long, StoreProduct> products = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id");
                StoreProduct p = products.get(id);
                if (p == null) {
                    p = new StoreProduct();
                    p.setId(id);
                    p.setActive(true);
                    p.setCode(rs.getString("store_code"));
                    p.setCategoryId(rs.getLong("category_id"));
                    p.setCategory(rs.getString("category"));
                    p.setName(rs.getString("name"));
                    p.setDescription(rs.getString("description"));
                    p.setAudience(rs.getString("audience"));
                    p.setCollectionName(rs.getString("collection_name"));
                    products.put(id, p);
                }
                Variant v = new Variant();
                v.setId(rs.getLong("variant_id"));
                v.setProductId(id);
                v.setActive(true);
                v.setSku(rs.getString("sku"));
                v.setColor(rs.getString("color"));
                v.setSize(rs.getString("size"));
                v.setPrice(rs.getBigDecimal("price"));
                v.setAvailable(rs.getInt("available"));
                p.colour(v.getColor()).getVariants().add(v);
                p.setSold(p.getSold() + rs.getLong("sold"));
                if (p.getPrice() == null || v.getPrice().compareTo(p.getPrice()) < 0) p.setPrice(v.getPrice());
            }
        }
        loadImages(c, products);
        return products;
    }

    private void loadImages(Connection c, Map<Long, StoreProduct> products) throws SQLException {
        String sql = """
            SELECT id, product_id, color, is_primary, is_closeup, zoom
            FROM product_images ORDER BY product_id, is_primary DESC, sort_order, id
            """;
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                StoreProduct product = products.get(rs.getLong("product_id"));
                if (product == null) continue;
                String name = rs.getString("color");
                for (Colour colour : product.getColours()) {
                    if (name != null && !name.equals(colour.getName())) continue;
                    long id = rs.getLong("id");
                    colour.getImages().add(id);
                    if (product.getPreview() == null) product.setPreview(colour);
                    if (rs.getBoolean("is_closeup")) {
                        colour.setCloseup(id);
                        colour.setZoom(rs.getBoolean("zoom"));
                    }
                }
            }
        }
        for (StoreProduct product : products.values()) {
            if (product.getPreview() == null) product.setPreview(product.getColours().get(0));
        }
    }
}
