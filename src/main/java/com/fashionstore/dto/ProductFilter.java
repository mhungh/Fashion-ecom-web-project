package com.fashionstore.dto;

import java.math.BigDecimal;

public class ProductFilter {
    private final String query;
    private final long categoryId;
    private final String size;
    private final String color;
    private final BigDecimal minPrice;
    private final BigDecimal maxPrice;
    private final int page;

    public ProductFilter(String query, long categoryId, String size, String color,
                         BigDecimal minPrice, BigDecimal maxPrice, int page) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0)
            throw new IllegalArgumentException("minPrice must not exceed maxPrice");
        this.query = query.strip();
        this.categoryId = categoryId;
        this.size = size.strip();
        this.color = color.strip();
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.page = page;
    }

    public String getQuery() { return query; }
    public long getCategoryId() { return categoryId; }
    public String getSize() { return size; }
    public String getColor() { return color; }
    public BigDecimal getMinPrice() { return minPrice; }
    public BigDecimal getMaxPrice() { return maxPrice; }
    public int getPage() { return page; }
}
