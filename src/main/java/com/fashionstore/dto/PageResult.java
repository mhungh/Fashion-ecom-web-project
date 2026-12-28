package com.fashionstore.dto;

import java.util.List;

/** Một trang của danh sách dài, kèm tổng số dòng để giao diện biết còn trang nào. */
public record PageResult<T>(List<T> rows, long total, int page, int size) {
    public List<T> getRows() { return rows; }
    public long getTotal() { return total; }
    public int getPage() { return page; }
    @com.fasterxml.jackson.annotation.JsonIgnore
    public int getPages() { return pages(); }

    /** Số trang, ít nhất là 1 kể cả khi không có dòng nào. */
    public static int pages(long total, int size) { return (int) Math.max(1, (total + size - 1) / size); }

    /** Trang yêu cầu có thể đã hết dữ liệu sau khi đơn đổi trạng thái, khi đó lùi về trang cuối. */
    public static int clamp(int page, long total, int size) { return Math.max(1, Math.min(page, pages(total, size))); }

    public int pages() { return pages(total, size); }
}
