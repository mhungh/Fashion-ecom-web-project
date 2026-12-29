package com.fashionstore.config;

import static com.fashionstore.config.CheckoutChecks.*;
import static org.junit.jupiter.api.Assertions.*;

import com.fashionstore.dao.*;
import com.fashionstore.dto.OrderFilter;
import com.fashionstore.enums.*;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.service.*;
import com.fashionstore.util.TransactionManager;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;

/** Kiểm tra nghiệp vụ kho, đơn, vận chuyển trên PostgreSQL thật. Mỗi hàm tự tạo dữ liệu riêng. */
final class StaffOrderChecks {
    private final TransactionManager tx;
    private final long staff;
    private final InventoryService inventory;
    private final OrderService orders;
    private final ShipmentService shipments;

    StaffOrderChecks(TransactionManager tx, long staff) {
        this.tx = tx;
        this.staff = staff;
        inventory = StaffServices.inventory(tx);
        orders = StaffServices.orders(tx);
        shipments = StaffServices.shipments(tx);
    }

    // ----- Dữ liệu dùng chung -----

    private void assertStock(SKU sku, int onHand, int reserved) {
        InventoryItem item = tx.inTransaction(c -> new InventoryItemDAO().findByVariant(c, sku.variant()));
        assertEquals(onHand, item.onHand(), "on_hand");
        assertEquals(reserved, item.reserved(), "reserved");
    }

    private void assertStates(long orderId, OrderStatus order, ShipmentStatus shipment, PaymentStatus payment) {
        var detail = orders.get(orderId);
        assertEquals(order, detail.order().status());
        assertEquals(shipment, detail.shipment() == null ? null : detail.shipment().status());
        assertEquals(payment, detail.payment().status());
    }

    /** Khách đặt đơn COD qua đúng luồng checkout. */
    private long place(int quantity, SKU... skus) {
        Buyer buyer = buyer(tx);
        CartService cart = new CartService(tx, new CatalogService(tx));
        for (SKU sku : skus) cart.addItem(buyer.id(), sku.variant(), quantity);
        CheckoutService checkout = new CheckoutService(tx);
        return checkout.place(buyer.id(), ready(checkout, buyer, request(buyer, null)));
    }

    private long placeProcessing(int quantity, SKU... skus) {
        long id = place(quantity, skus);
        orders.transition(id, OrderStatus.CONFIRMED, staff, "Confirm");
        orders.transition(id, OrderStatus.PROCESSING, staff, "Prepare");
        return id;
    }

    private long ship(long orderId) {
        return shipments.create(orderId, "Test carrier", "TRACK-" + unique()).id();
    }

    private OrderService.CanonicalLine line(SKU sku, int quantity) {
        return new OrderService.CanonicalLine(sku.variant(), sku.code(), "Fixture", "Blue", "L",
                new BigDecimal("100000.00"), quantity);
    }

    private long createDirect(long customer, long validatedCustomer, List<OrderService.RequestedLine> requested,
                              List<OrderService.CanonicalLine> validated) {
        return tx.inTransaction(c -> orders.createOrder(c,
                new OrderService.CreateRequest(customer, null, requested),
                (connection, r) -> new OrderService.ValidatedOrder(validatedCustomer, "Buyer", "0901234567",
                        "Address", BigDecimal.ZERO, BigDecimal.ZERO, validated)));
    }

    /** Chạy hai thao tác cùng lúc, trả số lần thành công. ConflictException được tính là bị từ chối. */
    private static int race(Runnable first, Runnable second) throws Exception {
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (Runnable work : List.of(first, second)) results.add(workers.submit(() -> {
                start.await(15, TimeUnit.SECONDS);
                try { work.run(); return true; } catch (ConflictException e) { return false; }
            }));
            int succeeded = 0;
            for (Future<Boolean> result : results) if (result.get(30, TimeUnit.SECONDS)) succeeded++;
            return succeeded;
        } finally {
            workers.shutdownNow();
        }
    }

    // ----- Đơn hàng -----

    void fullLifecycleKeepsStockAndHistory() {
        SKU sku = sku(tx, 10);
        long id = place(2, sku);
        assertStock(sku, 10, 2);
        orders.transition(id, OrderStatus.CONFIRMED, staff, "Confirm");
        orders.transition(id, OrderStatus.PROCESSING, staff, "Prepare");
        long shipment = ship(id);
        assertStock(sku, 10, 2);
        shipments.transition(shipment, ShipmentStatus.SHIPPED, staff, "Dispatch");
        assertStock(sku, 8, 0);
        shipments.transition(shipment, ShipmentStatus.DELIVERED, staff, "Delivered");
        assertStock(sku, 8, 0);
        // Giao xong chưa có nghĩa là đã thu tiền.
        assertStates(id, OrderStatus.DELIVERED, ShipmentStatus.DELIVERED, PaymentStatus.PENDING);
        var history = orders.get(id).history();
        assertEquals(List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PROCESSING,
                OrderStatus.SHIPPED, OrderStatus.DELIVERED), history.stream().map(OrderStatusHistory::toStatus).toList());
        assertNull(history.get(0).changedByStaffId());
        assertTrue(history.stream().skip(1).allMatch(h -> h.changedByStaffId() == staff));
    }

    void skippedAndBackwardTransitionsRejected() {
        long id = place(1, sku(tx, 3));
        for (OrderStatus target : List.of(OrderStatus.PENDING, OrderStatus.PROCESSING,
                OrderStatus.SHIPPED, OrderStatus.DELIVERED))
            assertThrows(ConflictException.class, () -> orders.transition(id, target, staff, "Skip"));
        orders.transition(id, OrderStatus.CONFIRMED, staff, "Confirm");
        assertThrows(ConflictException.class, () -> orders.transition(id, OrderStatus.CONFIRMED, staff, "Repeat"));
        assertThrows(ConflictException.class, () -> orders.transition(id, OrderStatus.PENDING, staff, "Back"));
        assertThrows(ValidationException.class, () -> orders.transition(id, null, staff, "Null"));
        assertThrows(NotFoundException.class, () -> orders.transition(Long.MAX_VALUE, OrderStatus.CONFIRMED, staff, ""));
        // Chỉ hai bước hợp lệ được ghi lịch sử.
        assertEquals(2, orders.get(id).history().size());
    }

    void cancelProcessingReleasesEverything() {
        SKU a = sku(tx, 5), b = sku(tx, 4);
        long id = placeProcessing(2, a, b);
        ship(id);
        orders.transition(id, OrderStatus.CANCELLED, staff, "Customer request");
        assertStates(id, OrderStatus.CANCELLED, ShipmentStatus.CANCELLED, PaymentStatus.CANCELLED);
        assertStock(a, 5, 0);
        assertStock(b, 4, 0);
        // Hủy lần hai không được nhả tồn thêm.
        assertThrows(ConflictException.class, () -> orders.transition(id, OrderStatus.CANCELLED, staff, "Again"));
        assertStock(a, 5, 0);
    }

    void cancelAfterDispatchRejected() {
        SKU sku = sku(tx, 5);
        long id = placeProcessing(2, sku);
        shipments.transition(ship(id), ShipmentStatus.SHIPPED, staff, "Dispatch");
        assertThrows(ConflictException.class, () -> orders.transition(id, OrderStatus.CANCELLED, staff, "Late"));
        assertStates(id, OrderStatus.SHIPPED, ShipmentStatus.SHIPPED, PaymentStatus.PENDING);
        assertStock(sku, 3, 0);
    }

    void createOrderIsAllOrNothing() {
        SKU enough = sku(tx, 5), scarce = sku(tx, 1);
        long customer = buyer(tx).id();
        assertThrows(ConflictException.class, () -> createDirect(customer, customer,
                List.of(new OrderService.RequestedLine(enough.variant(), 2), new OrderService.RequestedLine(scarce.variant(), 2)),
                List.of(line(enough, 2), line(scarce, 2))));
        assertStock(enough, 5, 0);
        assertStock(scarce, 1, 0);
        assertEquals(0, count(tx, "SELECT count(*) FROM orders WHERE customer_id=?", customer));
    }

    void createOrderRejectsForeignOrMismatchedLines() {
        SKU sku = sku(tx, 5);
        long customer = buyer(tx).id(), other = buyer(tx).id();
        var one = List.of(new OrderService.RequestedLine(sku.variant(), 1));
        assertThrows(ValidationException.class, () -> createDirect(customer, other, one, List.of(line(sku, 1))));
        assertThrows(ValidationException.class, () -> createDirect(customer, customer, one, List.of(line(sku, 2))));
        assertThrows(ValidationException.class, () -> createDirect(customer, customer, List.of(), List.of()));
        assertStock(sku, 5, 0);
        // Hai dòng trùng SKU được gộp thành một dòng hàng.
        long id = createDirect(customer, customer,
                List.of(new OrderService.RequestedLine(sku.variant(), 1), new OrderService.RequestedLine(sku.variant(), 2)),
                List.of(line(sku, 1), line(sku, 2)));
        var detail = orders.get(id);
        assertEquals(1, detail.items().size());
        assertEquals(3, detail.items().get(0).quantity());
        assertEquals(0, new BigDecimal("300000").compareTo(detail.order().total()));
        assertStock(sku, 5, 3);
    }

    void discountAboveSubtotalRejected() {
        SKU sku = sku(tx, 5);
        long customer = buyer(tx).id();
        // Tiền hàng 100.000, giảm 100.001, phí giao 50.000: tổng vẫn dương nhưng mức giảm không hợp lệ.
        assertThrows(IllegalArgumentException.class, () -> tx.inTransaction(c -> orders.createOrder(c,
                new OrderService.CreateRequest(customer, null, List.of(new OrderService.RequestedLine(sku.variant(), 1))),
                (connection, r) -> new OrderService.ValidatedOrder(customer, "Buyer", "0901234567", "Address",
                        new BigDecimal("100001"), new BigDecimal("50000"), List.of(line(sku, 1))))));
        assertStock(sku, 5, 0);
        assertEquals(0, count(tx, "SELECT count(*) FROM orders WHERE customer_id=?", customer));
    }

    // ----- Vận chuyển -----

    void shipmentCreationRules() {
        long id = place(1, sku(tx, 2));
        assertThrows(ConflictException.class, () -> ship(id)); // đơn còn PENDING
        orders.transition(id, OrderStatus.CONFIRMED, staff, "Confirm");
        orders.transition(id, OrderStatus.PROCESSING, staff, "Prepare");
        assertThrows(ValidationException.class, () -> shipments.create(id, " ", "T"));
        assertThrows(ValidationException.class, () -> shipments.create(id, "Carrier", "x".repeat(151)));
        long shipment = ship(id);
        assertThrows(ConflictException.class, () -> ship(id)); // mỗi đơn một vận đơn
        // Hủy lẻ vận đơn sẽ để lại hàng đang giữ, phải hủy cả đơn.
        assertThrows(ConflictException.class,
                () -> shipments.transition(shipment, ShipmentStatus.CANCELLED, staff, "Only shipment"));
        assertThrows(ConflictException.class,
                () -> shipments.transition(shipment, ShipmentStatus.DELIVERED, staff, "Skip dispatch"));
        assertThrows(NotFoundException.class,
                () -> shipments.transition(Long.MAX_VALUE, ShipmentStatus.SHIPPED, staff, ""));
    }

    void failedDeliveryRetryDeductsOnce() {
        SKU sku = sku(tx, 5);
        long id = placeProcessing(2, sku);
        long shipment = ship(id);
        for (ShipmentStatus next : List.of(ShipmentStatus.SHIPPED, ShipmentStatus.IN_TRANSIT, ShipmentStatus.FAILED)) {
            shipments.transition(shipment, next, staff, "Step");
            assertStock(sku, 3, 0);
        }
        assertStates(id, OrderStatus.SHIPPED, ShipmentStatus.FAILED, PaymentStatus.PENDING);
        shipments.transition(shipment, ShipmentStatus.IN_TRANSIT, staff, "Retry");
        shipments.transition(shipment, ShipmentStatus.DELIVERED, staff, "Delivered");
        assertStock(sku, 3, 0);
        assertStates(id, OrderStatus.DELIVERED, ShipmentStatus.DELIVERED, PaymentStatus.PENDING);
    }

    /** Số việc ở trang chủ quản trị phải đổi theo từng bước của đơn. So chênh lệch vì database có dữ liệu của test khác. */
    void dashboardFollowsOrder() {
        StaffDashboardService dashboard = new StaffDashboardService(tx);
        SKU sku = sku(tx, 7);
        var before = dashboard.summary();
        long id = place(2, sku); // còn bán được 5, đúng ngưỡng sắp hết
        var placed = dashboard.summary();
        assertEquals(before.pendingOrders() + 1, placed.pendingOrders());
        assertEquals(before.lowStock() + 1, placed.lowStock());
        orders.transition(id, OrderStatus.CONFIRMED, staff, "Confirm");
        assertEquals(before.confirmedOrders() + 1, dashboard.summary().confirmedOrders());
        orders.transition(id, OrderStatus.PROCESSING, staff, "Prepare");
        assertEquals(before.ordersToShip() + 1, dashboard.summary().ordersToShip());
        long shipment = ship(id);
        assertEquals(before.ordersToShip(), dashboard.summary().ordersToShip());
        assertEquals(before.pendingShipments() + 1, dashboard.summary().pendingShipments());
        var detail = shipments.get(shipment);
        assertEquals(id, detail.shipment().orderId());
        assertEquals(1, detail.items().size());
        assertThrows(NotFoundException.class, () -> shipments.get(Long.MAX_VALUE));
        shipments.transition(shipment, ShipmentStatus.SHIPPED, staff, "Dispatch");
        shipments.transition(shipment, ShipmentStatus.FAILED, staff, "Failed");
        assertEquals(before.failedShipments() + 1, dashboard.summary().failedShipments());
        shipments.transition(shipment, ShipmentStatus.IN_TRANSIT, staff, "Retry");
        shipments.transition(shipment, ShipmentStatus.DELIVERED, staff, "Delivered");
        assertEquals(before.failedShipments(), dashboard.summary().failedShipments());
        assertEquals(before.codToCollect() + 1, dashboard.summary().codToCollect());
    }

    // ----- Tìm kiếm và phân trang ở trang quản trị -----

    void ordersAreSearchedAndPaged() {
        SKU sku = sku(tx, 9);
        long first = place(1, sku), second = place(1, sku), third = place(1, sku);
        var all = orders.search(new OrderFilter(null, null, null), 1, 2);
        assertEquals(List.of(third, second), all.rows().stream().map(Order::id).toList());
        assertTrue(all.total() >= 3);
        assertEquals(first, orders.search(new OrderFilter(null, "", null), 2, 2).rows().get(0).id());
        // Trang vượt quá thì lùi về trang cuối, không trả bảng rỗng.
        var last = orders.search(new OrderFilter(null, null, null), 9999, 2);
        assertEquals(last.pages(), last.page());
        assertFalse(last.rows().isEmpty());

        assertEquals(second, orders.search(new OrderFilter(null, "#" + second, null), 1, 20).rows().get(0).id());
        String number = orders.get(second).order().orderNumber();
        assertEquals(1, orders.search(new OrderFilter(null, number.toLowerCase(Locale.ROOT), null), 1, 20).total());
        assertEquals(0, orders.search(new OrderFilter(OrderStatus.DELIVERED, number, null), 1, 20).total());
        // Ký tự đặc biệt chỉ là chữ thường, không phải ký tự đại diện hay lệnh SQL.
        for (String word : List.of("%", "_____", "' OR '1'='1")) assertEquals(0,
                orders.search(new OrderFilter(null, word, null), 1, 20).rows().stream()
                        .filter(o -> !(o.orderNumber() + o.recipientName() + o.recipientPhone()).contains(word)).count());
        assertThrows(ValidationException.class, () -> orders.search(new OrderFilter(null, null, null), 0, 20));

        orders.transition(first, OrderStatus.CONFIRMED, staff, "Confirm");
        orders.transition(first, OrderStatus.PROCESSING, staff, "Prepare");
        var waiting = new OrderFilter(null, "#" + first, OrderFilter.Todo.NO_SHIPMENT);
        assertTrue(orders.search(waiting, 1, 20).rows().stream().anyMatch(o -> o.id() == first));
        ship(first);
        assertTrue(orders.search(waiting, 1, 20).rows().stream().noneMatch(o -> o.id() == first));
    }

    void shipmentsAreSearchedAndPaged() {
        long order = placeProcessing(1, sku(tx, 5));
        long shipment = ship(order);
        String tracking = shipments.get(shipment).shipment().trackingNumber();
        assertEquals(shipment, shipments.search(null, tracking.toLowerCase(Locale.ROOT), 1, 20).rows().get(0).id());
        assertEquals(1, shipments.search(ShipmentStatus.PENDING, tracking, 1, 20).total());
        assertEquals(0, shipments.search(ShipmentStatus.DELIVERED, tracking, 1, 20).total());
        assertTrue(shipments.search(null, "#" + order, 1, 100).rows().stream().anyMatch(s -> s.orderId() == order));
        assertEquals(1, shipments.search(null, null, 1, 1).rows().size());
    }

    void codWaitingListEmptiesAfterCollection() {
        PaymentService payments = new PaymentService(tx);
        long before = payments.waitingCod(null, 1, 20).total();
        long id = placeProcessing(1, sku(tx, 5));
        long shipment = ship(id);
        shipments.transition(shipment, ShipmentStatus.SHIPPED, staff, "Dispatch");
        assertEquals(before, payments.waitingCod(null, 1, 20).total());
        shipments.transition(shipment, ShipmentStatus.DELIVERED, staff, "Delivered");
        assertEquals(before + 1, payments.waitingCod(null, 1, 20).total());
        assertEquals(id, payments.waitingCod(null, 1, 20).rows().get(0).id());
        payments.recordCodCollected(id, staff);
        assertEquals(before, payments.waitingCod(null, 1, 20).total());
        // Dashboard: khoản COD vừa thu phải vào doanh thu, đủ sáu trạng thái, tối đa 5 sản phẩm.
        var dashboard = new com.fashionstore.service.StaffDashboardService(tx);
        assertTrue(dashboard.revenue().today().signum() > 0);
        assertEquals(6, dashboard.ordersByStatus().size());
        assertTrue(dashboard.topProducts().size() <= 5);
    }

    void adjustmentKeepsStaffAndReason() {
        SKU sku = sku(tx, 5);
        UUID request = UUID.randomUUID();
        inventory.adjust(request, sku.variant(), 3, staff, "  Nhập hàng  ");
        inventory.adjust(request, sku.variant(), 3, staff, "Nhập hàng");
        assertThrows(ConflictException.class, () -> inventory.adjust(request, sku.variant(), 3, staff, "Bấm lại"));
        assertThrows(ConflictException.class, () -> inventory.adjust(request, sku.variant(), 3, null, "Nhập hàng"));
        UUID second = UUID.randomUUID();
        inventory.adjust(second, sku.variant(), -1, staff, " ");
        inventory.adjust(second, sku.variant(), -1, staff, null);
        assertThrows(ConflictException.class, () -> inventory.adjust(second, sku.variant(), -1, staff, "Xuất hàng"));
        var mine = inventory.recentAdjustments(100).stream().filter(e -> e.sku().equals(sku.code()) && e.staff() != null).toList();
        assertEquals(List.of(-1, 3), mine.stream().map(InventoryAdjustmentDAO.Entry::delta).toList());
        assertNull(mine.get(0).reason());
        assertEquals("Nhập hàng", mine.get(1).reason());
        assertStock(sku, 7, 0);
        // Bị từ chối thì không để lại dòng lịch sử.
        assertThrows(ConflictException.class, () -> inventory.adjust(UUID.randomUUID(), sku.variant(), -99, staff, "Sai"));
        assertEquals(2, inventory.recentAdjustments(100).stream().filter(e -> e.sku().equals(sku.code()) && e.staff() != null).count());
    }

    void adminProductSearch() {
        SKU sku = sku(tx, 1);
        ProductService products = new ProductService(tx);
        var found = products.search(sku.code().toLowerCase(Locale.ROOT), 1, 20);
        assertEquals(1, found.total());
        assertEquals(1, found.rows().get(0).variants());
        assertNotNull(found.rows().get(0).price());
        assertEquals(0, products.search("không-có-" + unique(), 1, 20).total());
        assertTrue(products.search("", 1, 1).total() >= 1);
    }

    void concurrentDoubleDispatchDeductsOnce() throws Exception {
        for (int round = 0; round < 5; round++) {
            SKU sku = sku(tx, 10); // đủ hàng, nên chỉ kiểm tra trạng thái mới chặn được lần hai
            long id = placeProcessing(2, sku);
            long other = place(2, sku); // đơn khác cũng đang giữ 2, để lần trừ thừa không bị che bởi reserved = 0
            long shipment = ship(id);
            Runnable dispatch = () -> shipments.transition(shipment, ShipmentStatus.SHIPPED, staff, "Dispatch");
            assertEquals(1, race(dispatch, dispatch));
            assertStock(sku, 8, 2);
            assertEquals(1, count(tx, "SELECT count(*) FROM order_status_history WHERE to_status='SHIPPED' AND order_id=?", id));
            assertEquals(1, count(tx, "SELECT count(*) FROM email_outbox WHERE event_type='SHIPPED' AND order_id=?", id));
            assertEquals(OrderStatus.PENDING, orders.get(other).order().status());
        }
    }

    void dispatchRollsBackWhenSecondSkuFails() {
        SKU x = sku(tx, 5), y = sku(tx, 5);
        SKU first = x.code().compareTo(y.code()) < 0 ? x : y, second = first == x ? y : x;
        long id = placeProcessing(2, first, second);
        long shipment = ship(id);
        // Làm lệch reserved của SKU thứ hai để bước trừ sau cùng thất bại.
        tx.inTransaction(c -> new InventoryItemDAO().release(c, second.variant(), 1));
        assertThrows(ConflictException.class,
                () -> shipments.transition(shipment, ShipmentStatus.SHIPPED, staff, "Dispatch"));
        assertStates(id, OrderStatus.PROCESSING, ShipmentStatus.PENDING, PaymentStatus.PENDING);
        assertStock(first, 5, 2); // đã trừ rồi được hoàn tác
        assertStock(second, 5, 1);
        assertEquals(0, count(tx, "SELECT count(*) FROM order_status_history WHERE to_status='SHIPPED' AND order_id=?", id));
        assertEquals(0, count(tx, "SELECT count(*) FROM email_outbox WHERE event_type='SHIPPED' AND order_id=?", id));
    }

    // ----- Tồn kho -----

    void concurrentAdjustmentsAreNotLost() throws Exception {
        SKU sku = sku(tx, 10);
        assertEquals(2, race(() -> inventory.adjust(UUID.randomUUID(), sku.variant(), 5, staff, null), () -> inventory.adjust(UUID.randomUUID(), sku.variant(), 3, staff, null)));
        assertStock(sku, 18, 0);
    }

    void concurrentSameRequestAdjustsOnce() throws Exception {
        for (int round = 0; round < 5; round++) {
            SKU sku = sku(tx, 10);
            UUID request = UUID.randomUUID();
            Runnable click = () -> inventory.adjust(request, sku.variant(), 5, staff, null);
            assertEquals(2, race(click, click)); // cả hai đều nhận phản hồi thành công
            assertStock(sku, 15, 0);
        }
    }

    void adjustmentInputRules() {
        SKU sku = sku(tx, 3);
        place(2, sku);
        assertThrows(ValidationException.class, () -> inventory.adjust(UUID.randomUUID(), sku.variant(), 0, staff, null));
        assertThrows(ValidationException.class, () -> inventory.adjust(null, sku.variant(), 1, staff, null));
        assertThrows(ValidationException.class, () -> inventory.adjust(UUID.randomUUID(), 0, 1, staff, null));
        assertThrows(ConflictException.class, () -> inventory.adjust(UUID.randomUUID(), Long.MAX_VALUE, 1, staff, null));
        assertThrows(ConflictException.class, () -> inventory.adjust(UUID.randomUUID(), sku.variant(), -2, staff, null)); // còn 1, thấp hơn 2 đang giữ
        assertStock(sku, 3, 2);
        inventory.adjust(UUID.randomUUID(), sku.variant(), -1, staff, null); // đúng biên
        assertStock(sku, 2, 2);
    }
}
