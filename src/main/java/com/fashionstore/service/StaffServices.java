package com.fashionstore.service;

// Cần các DAO và bộ quản lý giao dịch.
import com.fashionstore.dao.*;
import com.fashionstore.util.TransactionManager;

/** Một nơi duy nhất nối DAO với service kho, đơn và vận chuyển, để các servlet không lặp lại. */
// final: không cho kế thừa, lớp chỉ chứa hàm tĩnh.
public final class StaffServices {
    // Hàm tạo private: không ai tạo đối tượng của lớp này.
    private StaffServices() {}

    // Dịch vụ kho chỉ cần DAO dòng tồn.
    public static InventoryService inventory(TransactionManager tx) {
        return new InventoryService(new InventoryItemDAO(), tx);
    }

    // Dịch vụ đơn cần DAO đơn, dòng hàng, lịch sử, vận đơn và dịch vụ kho.
    public static OrderService orders(TransactionManager tx) {
        return new OrderService(new OrderDAO(), new OrderItemDAO(), new OrderStatusHistoryDAO(),
                new ShipmentDAO(), inventory(tx), tx);
    }

    // Dịch vụ vận chuyển dùng cùng bộ DAO và cùng dịch vụ kho, nên chung một quy tắc trừ kho.
    public static ShipmentService shipments(TransactionManager tx) {
        return new ShipmentService(new ShipmentDAO(), new OrderDAO(), new OrderItemDAO(),
                new OrderStatusHistoryDAO(), inventory(tx), tx);
    }
}
