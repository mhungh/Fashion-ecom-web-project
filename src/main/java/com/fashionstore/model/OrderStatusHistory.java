package com.fashionstore.model;

import com.fashionstore.enums.OrderStatus;
import java.time.OffsetDateTime;

public class OrderStatusHistory {
    private long id;
    private long orderId;
    private OrderStatus fromStatus;
    private OrderStatus toStatus;
    private Long changedByStaffId;
    private String reason;
    private OffsetDateTime changedAt;

    public OrderStatusHistory() {}

    public OrderStatusHistory(long id, long orderId, OrderStatus fromStatus,
                                 OrderStatus toStatus, Long changedByStaffId,
                                 String reason, OffsetDateTime changedAt) {
        this.id = id;
        this.orderId = orderId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedByStaffId = changedByStaffId;
        this.reason = reason;
        this.changedAt = changedAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long id() { return getId(); }

    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }
    public long orderId() { return getOrderId(); }

    public OrderStatus getFromStatus() { return fromStatus; }
    public void setFromStatus(OrderStatus fromStatus) { this.fromStatus = fromStatus; }
    public OrderStatus fromStatus() { return getFromStatus(); }

    public OrderStatus getToStatus() { return toStatus; }
    public void setToStatus(OrderStatus toStatus) { this.toStatus = toStatus; }
    public OrderStatus toStatus() { return getToStatus(); }

    public Long getChangedByStaffId() { return changedByStaffId; }
    public void setChangedByStaffId(Long changedByStaffId) { this.changedByStaffId = changedByStaffId; }
    public Long changedByStaffId() { return getChangedByStaffId(); }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String reason() { return getReason(); }

    public OffsetDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(OffsetDateTime changedAt) { this.changedAt = changedAt; }
    public OffsetDateTime changedAt() { return getChangedAt(); }
}
