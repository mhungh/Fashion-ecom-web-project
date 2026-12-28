package com.fashionstore.dao;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Số liệu kinh doanh cho trang Tổng quan. Chỉ đọc. */
public final class SalesReportDAO {

    /** Tiền đã thu thật (khoản PAID), tính theo ngày Việt Nam. */
    public record Revenue(BigDecimal today, BigDecimal week, BigDecimal month) {
        public BigDecimal getToday() { return today; }
        public BigDecimal getWeek() { return week; }
        public BigDecimal getMonth() { return month; }
    }

    public record StatusCount(String status, int count, int percent) {
        public String getStatus() { return status; }
        public int getCount() { return count; }
        public int getPercent() { return percent; }
    }

    public record TopProduct(String name, int quantity, BigDecimal amount) {
        public String getName() { return name; }
        public int getQuantity() { return quantity; }
        public BigDecimal getAmount() { return amount; }
    }

    public Revenue revenue(Connection c) throws SQLException {
        // Mốc 00:00 hôm nay theo giờ Việt Nam. 7 ngày và 30 ngày đều tính cả hôm nay.
        String sql = """
                WITH d AS (SELECT date_trunc('day', now() AT TIME ZONE 'Asia/Ho_Chi_Minh')
                                  AT TIME ZONE 'Asia/Ho_Chi_Minh' AS start)
                SELECT coalesce(sum(p.amount) FILTER (WHERE p.collected_at >= d.start), 0),
                       coalesce(sum(p.amount) FILTER (WHERE p.collected_at >= d.start - interval '6 days'), 0),
                       coalesce(sum(p.amount) FILTER (WHERE p.collected_at >= d.start - interval '29 days'), 0)
                FROM d LEFT JOIN payments p ON p.status='PAID'
                    AND NOT EXISTS (SELECT 1 FROM orders x WHERE x.payment_id = p.id AND x.status = 'CANCELLED')
                """;
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new Revenue(rs.getBigDecimal(1), rs.getBigDecimal(2), rs.getBigDecimal(3));
        }
    }

    /** Một cột trên biểu đồ; percent là chiều cao so với ngày thu nhiều nhất. */
    public record DailyRevenue(String day, BigDecimal amount, int percent) {
        public String getDay() { return day; }
        public BigDecimal getAmount() { return amount; }
        public int getPercent() { return percent; }
    }

    /** Đủ 30 ngày gần nhất theo giờ Việt Nam, ngày không thu được tiền là 0. */
    public List<DailyRevenue> revenueByDay(Connection c) throws SQLException {
        String sql = """
                WITH today AS (SELECT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS d),
                daily AS (
                    SELECT g::date AS day, coalesce(sum(p.amount), 0) AS amount
                    FROM today CROSS JOIN generate_series(today.d - 29, today.d, interval '1 day') g
                    LEFT JOIN payments p ON p.status = 'PAID'
                        AND NOT EXISTS (SELECT 1 FROM orders x WHERE x.payment_id = p.id AND x.status = 'CANCELLED')
                        AND (p.collected_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date = g::date
                    GROUP BY g)
                SELECT to_char(day, 'DD/MM'), amount,
                       coalesce(round(100 * amount / nullif(max(amount) OVER (), 0)), 0)
                FROM daily ORDER BY day
                """;
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<DailyRevenue> result = new ArrayList<>();
            while (rs.next()) result.add(new DailyRevenue(rs.getString(1), rs.getBigDecimal(2), rs.getInt(3)));
            return result;
        }
    }

    /** Đủ sáu trạng thái, kể cả trạng thái chưa có đơn nào. */
    public List<StatusCount> ordersByStatus(Connection c) throws SQLException {
        String sql = """
                SELECT s.status, count(o.id),
                       coalesce(round(100.0 * count(o.id) / nullif((SELECT count(*) FROM orders), 0)), 0)
                FROM (VALUES (1,'PENDING'),(2,'CONFIRMED'),(3,'PROCESSING'),(4,'SHIPPED'),
                             (5,'DELIVERED'),(6,'CANCELLED')) AS s(position, status)
                LEFT JOIN orders o ON o.status = s.status
                GROUP BY s.position, s.status ORDER BY s.position
                """;
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<StatusCount> result = new ArrayList<>();
            while (rs.next()) result.add(new StatusCount(rs.getString(1), rs.getInt(2), rs.getInt(3)));
            return result;
        }
    }

    /** Sản phẩm đặt nhiều nhất trong 30 ngày, không tính đơn đã hủy. */
    public List<TopProduct> topProducts(Connection c, int limit) throws SQLException {
        String sql = """
                SELECT i.product_name, sum(i.quantity), sum(i.line_total)
                FROM order_items i JOIN orders o ON o.id = i.order_id
                WHERE o.status <> 'CANCELLED' AND o.created_at >= now() - interval '30 days'
                GROUP BY i.product_name
                ORDER BY sum(i.quantity) DESC, sum(i.line_total) DESC, i.product_name LIMIT ?
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<TopProduct> result = new ArrayList<>();
                while (rs.next()) result.add(new TopProduct(rs.getString(1), rs.getInt(2), rs.getBigDecimal(3)));
                return result;
            }
        }
    }
}
