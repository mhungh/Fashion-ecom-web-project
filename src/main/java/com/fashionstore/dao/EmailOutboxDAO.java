package com.fashionstore.dao;

import com.fashionstore.enums.EmailEvent;
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.EmailNotification;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class EmailOutboxDAO {
    public static final int MAX_ATTEMPTS = 5;

    /** Thư theo trạng thái đơn: tên trạng thái trùng tên sự kiện. */
    public void enqueue(Connection c, long orderId, OrderStatus status) throws SQLException {
        enqueue(c, orderId, EmailEvent.valueOf(status.name()));
    }

    public void enqueue(Connection c, long orderId, EmailEvent event) throws SQLException {
        String sql = """
                INSERT INTO email_outbox(order_id,event_type,recipient_email,order_number,
                    order_total,item_summary,carrier,tracking_number)
                SELECT o.id,?,u.email,o.order_number,o.total,
                    COALESCE((SELECT string_agg(concat(oi.product_name, ' x ', oi.quantity),
                        chr(10) ORDER BY oi.id) FROM order_items oi WHERE oi.order_id=o.id),''),
                    CASE WHEN ?='SHIPPED' THEN s.carrier END,
                    CASE WHEN ?='SHIPPED' THEN s.tracking_number END
                FROM orders o JOIN users u ON u.id=o.customer_id
                LEFT JOIN shipments s ON s.order_id=o.id
                WHERE o.id=?
                ON CONFLICT (order_id,event_type) DO NOTHING
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1,event.name()); ps.setString(2,event.name());
            ps.setString(3,event.name()); ps.setLong(4,orderId);
            ps.executeUpdate();
        }
    }

    public EmailNotification claimNext(Connection c, UUID token) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE email_outbox SET status='FAILED', claim_token=NULL, lease_until=NULL,
                    last_error='LeaseExpiredAtLimit'
                WHERE status='SENDING' AND lease_until<=now() AND attempts>=?
                """)) {
            ps.setInt(1, MAX_ATTEMPTS);
            ps.executeUpdate();
        }
        // Avoid two workers claiming the same message or reversing the events of one order.
        String sql = """
                WITH candidate AS (
                    SELECT e.id FROM email_outbox e
                    WHERE e.attempts<? AND
                        ((e.status='PENDING' AND e.next_attempt_at<=now())
                        OR (e.status='SENDING' AND e.lease_until<=now()))
                    AND NOT EXISTS (
                        SELECT 1 FROM email_outbox earlier
                        WHERE earlier.order_id=e.order_id AND earlier.id<e.id
                            AND earlier.status IN ('PENDING','SENDING'))
                    ORDER BY e.id LIMIT 1 FOR UPDATE OF e SKIP LOCKED
                )
                UPDATE email_outbox e SET status='SENDING', attempts=e.attempts+1,
                    claim_token=?, lease_until=now()+interval '5 minutes'
                FROM candidate c WHERE e.id=c.id
                RETURNING e.*
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, MAX_ATTEMPTS);
            ps.setObject(2, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new EmailNotification(rs.getLong("id"), rs.getLong("order_id"),
                        EmailEvent.valueOf(rs.getString("event_type")), rs.getString("recipient_email"),
                        rs.getString("order_number"), rs.getBigDecimal("order_total"),
                        rs.getString("item_summary"), rs.getString("carrier"),
                        rs.getString("tracking_number"), rs.getInt("attempts"), token,
                        findItems(c,rs.getLong("order_id")));
            }
        }
    }

    // Keep purchased names/prices from order_items; resolve the current catalog image at delivery.
    private List<EmailNotification.Item> findItems(Connection c, long orderId) throws SQLException {
        String sql = """
                SELECT oi.product_name, oi.sku, oi.quantity, oi.unit_price, img.image_url
                FROM order_items oi
                LEFT JOIN product_variants v ON v.id=oi.variant_id
                LEFT JOIN LATERAL (
                    SELECT i.image_url FROM product_images i
                    WHERE i.product_id=v.product_id
                    ORDER BY i.is_primary DESC,i.sort_order,i.id
                    LIMIT 1
                ) img ON true
                WHERE oi.order_id=?
                ORDER BY oi.id
                """;
        List<EmailNotification.Item> items = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new EmailNotification.Item(rs.getString("product_name"),
                            rs.getString("sku"), rs.getInt("quantity"), rs.getBigDecimal("unit_price"),
                            rs.getString("image_url")));
                }
            }
        }
        return items;
    }

    public boolean markSent(Connection c, EmailNotification mail) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE email_outbox SET status='SENT', sent_at=now(),
                    claim_token=NULL, lease_until=NULL, last_error=NULL
                WHERE id=? AND status='SENDING' AND claim_token=?
                """)) {
            ps.setLong(1, mail.id());
            ps.setObject(2, mail.claimToken());
            return ps.executeUpdate()==1;
        }
    }

    public boolean markFailed(Connection c, EmailNotification mail, String error) throws SQLException {
        boolean terminal = mail.attempts()>=MAX_ATTEMPTS;
        try (PreparedStatement ps = c.prepareStatement("""
                UPDATE email_outbox SET status=?, next_attempt_at=now()+?*interval '1 second',
                    claim_token=NULL, lease_until=NULL, last_error=?
                WHERE id=? AND status='SENDING' AND claim_token=?
                """)) {
            ps.setString(1, terminal ? "FAILED" : "PENDING");
            ps.setInt(2, 30 * (1 << (mail.attempts()-1)));
            ps.setString(3, error);
            ps.setLong(4, mail.id());
            ps.setObject(5, mail.claimToken());
            return ps.executeUpdate()==1;
        }
    }
}
