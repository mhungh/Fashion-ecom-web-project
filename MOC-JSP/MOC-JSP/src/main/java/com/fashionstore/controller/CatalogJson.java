package com.fashionstore.controller;

import com.fashionstore.model.*;
import java.util.List;

public final class CatalogJson {
    private CatalogJson() {}

    public static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (ch < 32) out.append(String.format("\\u%04x", (int) ch));
                    else out.append(ch);
            }
        }
        return out.append('"').toString();
    }

    public static String json(Category item) {
        return "{\"id\":" + item.getId()
                + ",\"name\":" + quote(item.getName())
                + ",\"active\":" + item.isActive() + "}";
    }

    public static String listCategory(List<Category> items) {
        java.util.StringJoiner out = new java.util.StringJoiner(",", "[", "]");
        for (Category item : items) out.add(json(item));
        return out.toString();
    }

    public static String json(Product item) {
        return "{\"id\":" + item.getId()
                + ",\"categoryId\":" + item.getCategoryId()
                + ",\"name\":" + quote(item.getName())
                + ",\"description\":" + quote(item.getDescription())
                + ",\"active\":" + item.isActive() + "}";
    }

    public static String listProduct(List<Product> items) {
        java.util.StringJoiner out = new java.util.StringJoiner(",", "[", "]");
        for (Product item : items) out.add(json(item));
        return out.toString();
    }

    public static String json(ProductVariant item) {
        return "{\"id\":" + item.getId()
                + ",\"productId\":" + item.getProductId()
                + ",\"sku\":" + quote(item.getSku())
                + ",\"size\":" + quote(item.getSize())
                + ",\"color\":" + quote(item.getColor())
                + ",\"price\":" + item.getPrice().toPlainString()
                + ",\"active\":" + item.isActive() + "}";
    }

    public static String listProductVariant(List<ProductVariant> items) {
        java.util.StringJoiner out = new java.util.StringJoiner(",", "[", "]");
        for (ProductVariant item : items) out.add(json(item));
        return out.toString();
    }

    public static String json(ProductImage item) {
        return "{\"id\":" + item.getId()
                + ",\"productId\":" + item.getProductId()
                + ",\"filename\":" + quote(item.getFilename())
                + ",\"sortOrder\":" + item.getSortOrder()
                + ",\"primary\":" + item.isPrimary()
                + ",\"createdAt\":" + quote(item.getCreatedAt().toString()) + "}";
    }

    public static String listProductImage(List<ProductImage> items) {
        java.util.StringJoiner out = new java.util.StringJoiner(",", "[", "]");
        for (ProductImage item : items) out.add(json(item));
        return out.toString();
    }
}
