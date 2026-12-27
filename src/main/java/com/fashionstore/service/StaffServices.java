package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.util.TransactionManager;

/** Một nơi duy nhất nối DAO với service kho, đơn và vận chuyển, để các servlet không lặp lại. */
public final class StaffServices {
    private StaffServices() {}

    public static InventoryService inventory(TransactionManager tx) {
        return new InventoryService(new InventoryItemDAO(), tx);
    }

    public static OrderService orders(TransactionManager tx) {
        return new OrderService(new OrderDAO(), new OrderItemDAO(), new OrderStatusHistoryDAO(),
                new ShipmentDAO(), inventory(tx), tx);
    }

    public static ShipmentService shipments(TransactionManager tx) {
        return new ShipmentService(new ShipmentDAO(), new OrderDAO(), new OrderItemDAO(),
                new OrderStatusHistoryDAO(), inventory(tx), tx);
    }
}
