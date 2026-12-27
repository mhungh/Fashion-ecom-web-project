package com.fashionstore.dto;

import java.math.BigDecimal;

/** Một dòng trong danh sách sản phẩm của trang quản trị. price là giá thấp nhất, null khi chưa có biến thể. */
public record AdminProduct(long id, String name, String categoryName, boolean active,
                           BigDecimal price, int variants, String imageUrl) {}
