package com.fashionstore.config;

import com.fashionstore.dao.*;
import com.fashionstore.dto.CheckoutRequest;
import com.fashionstore.enums.*;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.service.*;
import com.fashionstore.util.TransactionManager;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

final class CheckoutChecks {
    private static final BigDecimal PRICE = new BigDecimal("100000.00");

    static String unique() {
        return UUID.randomUUID().toString();
    }

    record Buyer(long id, long address) {
    }

    record SKU(long product, long variant, String code) {
    }

    static Buyer buyer(TransactionManager tx) {
        long id = new AuthService(tx).register("checkout-" + unique() + "@example.invalid", "synthetic-password-for-IT-only", "Test Buyer", "0901234567");
        Address a = new Address();
        a.setStreet("123 Test");
        a.setWard("Ward");
        a.setCity("City");
        a.setDefault(true);
        return new Buyer(id, new AddressService(tx).addAddress(id, a));
    }

    static SKU sku(TransactionManager tx, int onHand) {
        long category = new CategoryService(tx).save(null, "Category " + unique(), true);
        var products = new ProductService(tx);
        long product = products.saveProduct(null, category, "Checkout " + unique(), "Fixture", true);
        String code = "SKU-" + unique();
        long variant = products.saveVariant(null, product, code, "Blue L", "L", "Blue", PRICE, true);
        new InventoryService(new InventoryItemDAO(), tx).adjust(UUID.randomUUID(), variant, onHand, null, null);
        return new SKU(product, variant, code);
    }

    private static Coupon coupon(TransactionManager tx, int limit) {
        OffsetDateTime now = OffsetDateTime.now();
        Coupon draft = new Coupon(0, "SAVE-" + unique().toUpperCase(Locale.ROOT), CouponType.PERCENTAGE, new BigDecimal("10.00"),
                BigDecimal.ZERO, null, now.minusHours(1), now.plusDays(1), limit, true);
        long id = new CouponService(tx).save(draft);
        return new Coupon(id, draft.code(), draft.type(), draft.value(), draft.minOrderAmount(), null, draft.startsAt(), draft.endsAt(), limit, true);
    }

    static CheckoutRequest request(Buyer buyer, String coupon) {
        return new CheckoutRequest(buyer.address(), "Test Buyer", "0901234567", coupon, UUID.randomUUID(), null);
    }

    static CheckoutRequest ready(CheckoutService service, Buyer buyer, CheckoutRequest request) {
        var review = service.preview(buyer.id(), request);
        return new CheckoutRequest(request.addressId(), request.recipientName(), request.recipientPhone(), request.couponCode(), request.requestKey(), review.hash());
    }

    static long count(TransactionManager tx, String sql, long id) {
        return tx.inTransaction(c -> {
            try (var s = c.prepareStatement(sql)) {
                s.setLong(1, id);
                try (var r = s.executeQuery()) {
                    r.next();
                    return r.getLong(1);
                }
            }
        });
    }

    static void commitReplayAndCancel(TransactionManager tx, long admin) throws Exception {
        Buyer buyer = buyer(tx), other = buyer(tx);
        SKU sku = sku(tx, 4);
        Coupon coupon = coupon(tx, 2);
        CartService cart = new CartService(tx, new CatalogService(tx));
        CheckoutService service = new CheckoutService(tx);
        cart.addItem(buyer.id(), sku.variant(), 2);
        assertThrows(NotFoundException.class, () -> service.preview(buyer.id(), request(other, coupon.code())));
        var request = ready(service, buyer, request(buyer, coupon.code()));
        assertEquals(0, count(tx, "SELECT count(*) FROM order_coupons WHERE coupon_id=?", coupon.id()));
        assertEquals(0, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));
        ExecutorService workers = Executors.newFixedThreadPool(2);
        long order;
        try {
            CountDownLatch go = new CountDownLatch(1);
            Callable<Long> submit = () -> {
                go.await();
                return service.place(buyer.id(), request);
            };
            var a = workers.submit(submit);
            var b = workers.submit(submit);
            go.countDown();
            order = a.get(20, TimeUnit.SECONDS);
            assertEquals(order, b.get(20, TimeUnit.SECONDS).longValue());
        } finally {
            workers.shutdownNow();
        }
        assertEquals(1, count(tx, "SELECT count(*) FROM orders WHERE customer_id=?", buyer.id()));
        var receipt = service.receipt(buyer.id(), order);
        assertEquals(new BigDecimal("180000.00"), receipt.order().total());
        assertEquals(new BigDecimal("180000.00"), receipt.payment().amount());
        assertEquals(PaymentStatus.PENDING, receipt.payment().status());
        assertEquals(2, receipt.items().get(0).quantity());
        assertEquals(PRICE, receipt.items().get(0).unitPrice());
        assertEquals(1, count(tx, "SELECT count(*) FROM order_status_history WHERE order_id=?", order));
        assertEquals(1, count(tx, "SELECT count(*) FROM order_payments WHERE order_id=?", order));
        assertEquals(1, count(tx, "SELECT count(*) FROM order_coupons WHERE order_id=?", order));
        assertEquals(2, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));
        assertTrue(cart.getCart(buyer.id()).getItems().isEmpty());
        assertEquals(order, service.place(buyer.id(), request)); // empty cart replay
        assertEquals(1, count(tx, "SELECT count(*) FROM email_outbox WHERE order_id=?", order));
        var changed = new CheckoutRequest(request.addressId(), request.recipientName(), request.recipientPhone(), request.couponCode(), request.requestKey(), "0".repeat(64));
        assertThrows(ConflictException.class, () -> service.place(buyer.id(), changed));
        cart.addItem(buyer.id(), sku.variant(), 1);
        assertEquals(order, service.place(buyer.id(), request)); // old replay never clears a new cart
        assertEquals(1, cart.getCart(buyer.id()).getItems().size());
        assertThrows(NotFoundException.class, () -> service.receipt(other.id(), order));
        var paymentService = new PaymentService(tx);
        assertThrows(ConflictException.class, () -> paymentService.recordCodCollected(order, admin));
        new OrderService(new OrderDAO(), new OrderItemDAO(), new OrderStatusHistoryDAO(), new ShipmentDAO(),
                new InventoryService(new InventoryItemDAO(), tx), tx).transition(order, OrderStatus.CANCELLED, admin, "Test cancel");
        assertEquals(PaymentStatus.CANCELLED, paymentService.get(order).status());
        assertEquals(0, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));
        assertEquals(1, count(tx, "SELECT count(*) FROM order_coupons WHERE coupon_id=?", coupon.id())); // no restoration
    }

    static void staleReviewAndRollback(TransactionManager tx) {
        Buyer buyer = buyer(tx);
        SKU sku = sku(tx, 3);
        Coupon coupon = coupon(tx, 3);
        CartService cart = new CartService(tx, new CatalogService(tx));
        CheckoutService service = new CheckoutService(tx);
        cart.addItem(buyer.id(), sku.variant(), 1);
        var stale = ready(service, buyer, request(buyer, coupon.code()));
        cart.updateQuantity(buyer.id(), sku.variant(), 2);
        assertThrows(ConflictException.class, () -> service.place(buyer.id(), stale));
        var priceReview = ready(service, buyer, request(buyer, coupon.code()));
        new ProductService(tx).saveVariant(sku.variant(), sku.product(), sku.code(), "Blue L", "L", "Blue", new BigDecimal("110000.00"), true);
        assertThrows(ConflictException.class, () -> service.place(buyer.id(), priceReview));
        var request = ready(service, buyer, request(buyer, coupon.code()));
        // Force a failure at the last checkout write, after order, item, payment, coupon and cart clear.
        // Only used inside guarded ephemeral IT schema; no production migration includes this trigger.
        tx.inTransaction(c -> {
            try (var s = c.createStatement()) {
                s.execute("CREATE FUNCTION it_reject_checkout() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'forced rollback'; END; $$");
                s.execute("CREATE TRIGGER it_reject_checkout BEFORE INSERT ON checkout_requests FOR EACH ROW EXECUTE FUNCTION it_reject_checkout()");
            }
            return null;
        });
        long paymentCount = count(tx, "SELECT count(*) FROM payments WHERE id>?", 0);
        long emailCount = count(tx, "SELECT count(*) FROM email_outbox WHERE id>?", 0);
        try {
            assertThrows(DataAccessException.class, () -> service.place(buyer.id(), request));
        } finally {
            tx.inTransaction(c -> {
                try (var s = c.createStatement()) {
                    s.execute("DROP TRIGGER it_reject_checkout ON checkout_requests");
                    s.execute("DROP FUNCTION it_reject_checkout()");
                }
                return null;
            });
        }
        assertEquals(0, count(tx, "SELECT count(*) FROM orders WHERE customer_id=?", buyer.id()));
        assertEquals(paymentCount, count(tx, "SELECT count(*) FROM payments WHERE id>?", 0));
        assertEquals(emailCount, count(tx, "SELECT count(*) FROM email_outbox WHERE id>?", 0));
        assertEquals(0, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));
        assertEquals(0, count(tx, "SELECT count(*) FROM order_coupons WHERE coupon_id=?", coupon.id()));
        assertEquals(2, cart.getCart(buyer.id()).getItems().get(0).getQuantity());
        assertTrue(service.place(buyer.id(), request) > 0);
    }

    static void competingBuyers(TransactionManager tx, boolean stockLimited) throws Exception {
        Buyer one = buyer(tx), two = buyer(tx);
        SKU sku = sku(tx, stockLimited ? 1 : 2);
        Coupon coupon = coupon(tx, stockLimited ? 2 : 1);
        CartService cart = new CartService(tx, new CatalogService(tx));
        CheckoutService service = new CheckoutService(tx);
        cart.addItem(one.id(), sku.variant(), 1);
        cart.addItem(two.id(), sku.variant(), 1);
        var first = ready(service, one, request(one, coupon.code()));
        var second = ready(service, two, request(two, coupon.code()));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            var a = pool.submit(() -> attempt(service, one, first, go));
            var b = pool.submit(() -> attempt(service, two, second, go));
            go.countDown();
            boolean aSuccess = a.get(20, TimeUnit.SECONDS), bSuccess = b.get(20, TimeUnit.SECONDS);
            assertNotEquals(aSuccess, bSuccess);
            assertEquals(1, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));
            assertEquals(1, count(tx, "SELECT count(*) FROM order_coupons WHERE coupon_id=?", coupon.id()));
            assertEquals(1, cart.getCart(aSuccess ? two.id() : one.id()).getItems().size());
        } finally {
            pool.shutdownNow();
        }
    }

    private static boolean attempt(CheckoutService service, Buyer buyer, CheckoutRequest request, CountDownLatch latch) throws Exception {
        latch.await();
        try {
            service.place(buyer.id(), request);
            return true;
        } catch (ConflictException e) {
            return false;
        }
    }

    static void emailOutboxLifecycleAndRetry(TransactionManager tx,long admin) {
        Buyer buyer=buyer(tx); SKU sku=sku(tx,2), noImage=sku(tx,2);
        var cart=new CartService(tx,new CatalogService(tx)); var checkout=new CheckoutService(tx);
        cart.addItem(buyer.id(),sku.variant(),1);
        cart.addItem(buyer.id(),noImage.variant(),1);
        var request=ready(checkout,buyer,request(buyer,""));
        long order=checkout.place(buyer.id(),request);
        assertEquals(order,checkout.place(buyer.id(),request));
        assertEquals(1,count(tx,"SELECT count(*) FROM email_outbox WHERE order_id=?",order));
        var inventory=new InventoryService(new InventoryItemDAO(),tx);
        var orders=new OrderService(new OrderDAO(),new OrderItemDAO(),new OrderStatusHistoryDAO(),
                new ShipmentDAO(),inventory,tx);
        var shipments=new ShipmentService(new ShipmentDAO(),new OrderDAO(),new OrderItemDAO(),
                new OrderStatusHistoryDAO(),inventory,tx);
        orders.transition(order,OrderStatus.CONFIRMED,admin,"Confirmed");
        assertThrows(ConflictException.class,()->orders.transition(order,OrderStatus.CONFIRMED,admin,"Repeat"));
        orders.transition(order,OrderStatus.PROCESSING,admin,"Processing");
        var shipment=shipments.create(order,"Test carrier","TRACK-EMAIL");
        shipments.transition(shipment.id(),ShipmentStatus.SHIPPED,admin,"Dispatched");
        assertThrows(ConflictException.class,()->shipments.transition(shipment.id(),ShipmentStatus.SHIPPED,admin,"Repeat"));
        assertEquals(3,count(tx,"SELECT count(*) FROM email_outbox WHERE order_id=?",order));
        // A failed SMTP attempt must not change the committed order.
        String number=checkout.receipt(buyer.id(),order).order().orderNumber();
        List<String> attempts=new ArrayList<>();
        String primaryImage="https://images.example.invalid/primary.jpg";
        String secondaryImage="https://images.example.invalid/secondary.jpg";
        var worker=new EmailNotificationService(tx,(recipient,subject,body)->{
            if (subject.endsWith(number)) {
                attempts.add(subject);
                assertTrue(body.contains(sku.code()));
                assertTrue(body.contains(noImage.code()));
                if (attempts.size()==1) {
                    assertFalse(body.contains("<img "));
                    throw new jakarta.mail.MessagingException("Synthetic SMTP failure");
                }
                assertTrue(body.contains(primaryImage));
                assertFalse(body.contains(secondaryImage));
                assertEquals(1,body.split("<img ",-1).length-1);
                if (attempts.size()==4) assertTrue(body.contains("TRACK-EMAIL"));
            }
        });
        // Other tests in this isolated schema may have queued messages; the fake sender is safe for all.
        for (int i=0;i<500 && worker.processOne();i++) {}
        assertEquals(1,attempts.size());
        assertEquals(1,count(tx,"SELECT count(*) FROM email_outbox WHERE order_id=? AND attempts=1 AND status='PENDING'",order));
        assertEquals(OrderStatus.SHIPPED,checkout.receipt(buyer.id(),order).order().status());
        // Images added by Admin after enqueue must appear at the next delivery attempt.
        var products=new ProductService(tx);
        products.saveImage(null,sku.product(),secondaryImage,false,0);
        products.saveImage(null,sku.product(),primaryImage,true,10);
        tx.inTransaction(c->{
            try (var ps=c.prepareStatement("UPDATE email_outbox SET next_attempt_at=now() WHERE order_id=? AND event_type='PENDING'")) {
                ps.setLong(1,order); ps.executeUpdate();
            }
            return null;
        });
        for (int i=0;i<500 && worker.processOne();i++) {}
        assertEquals(4,attempts.size());
        assertEquals(attempts.get(0),attempts.get(1));
        assertTrue(attempts.get(2).contains("xác nhận"));
        assertTrue(attempts.get(3).contains("xuất kho"));
        assertEquals(3,count(tx,"SELECT count(*) FROM email_outbox WHERE order_id=? AND status='SENT'",order));
    }

    static void collectCod(TransactionManager tx, long admin) {
        Buyer buyer = buyer(tx);
        SKU sku = sku(tx, 1);
        CartService cart = new CartService(tx, new CatalogService(tx));
        CheckoutService checkout = new CheckoutService(tx);
        cart.addItem(buyer.id(), sku.variant(), 1);
        long order = checkout.place(buyer.id(), ready(checkout, buyer, request(buyer, "")));
        var inventory = new InventoryService(new InventoryItemDAO(), tx);
        var orders = new OrderService(new OrderDAO(), new OrderItemDAO(), new OrderStatusHistoryDAO(), new ShipmentDAO(), inventory, tx);
        var shipments = new ShipmentService(new ShipmentDAO(), new OrderDAO(), new OrderItemDAO(), new OrderStatusHistoryDAO(), inventory, tx);
        orders.transition(order, OrderStatus.CONFIRMED, admin, "Confirmed");
        orders.transition(order, OrderStatus.PROCESSING, admin, "Processing");
        var shipment = shipments.create(order, "Test carrier", "TRACK-" + unique());
        shipments.transition(shipment.id(), ShipmentStatus.SHIPPED, admin, "Sent");
        shipments.transition(shipment.id(), ShipmentStatus.IN_TRANSIT, admin, "Transit");
        shipments.transition(shipment.id(), ShipmentStatus.DELIVERED, admin, "Delivered");
        var payment = new PaymentService(tx);
        var paid = payment.recordCodCollected(order, admin);
        assertEquals(PaymentStatus.PAID, paid.status());
        assertEquals(admin, paid.collectedByStaffId().longValue());
        assertEquals(paid.collectedAt(), payment.recordCodCollected(order, admin).collectedAt());
    }

    static void concurrentCancelAndDispatch(TransactionManager tx, long admin) throws Exception {
        Buyer buyer = buyer(tx);
        SKU sku = sku(tx, 5);

        StaffService staff = new StaffService(tx);
        long sales = staff.createStaff(admin, "sales-" + unique() + "@example.invalid",
                "synthetic-password-for-IT-only", StaffRole.SALES_STAFF);
        long warehouse = staff.createStaff(admin, "stock-" + unique() + "@example.invalid",
                "synthetic-password-for-IT-only", StaffRole.INVENTORY_STAFF);

        CartService cart = new CartService(tx, new CatalogService(tx));
        CheckoutService checkout = new CheckoutService(tx);
        InventoryService inventory = new InventoryService(new InventoryItemDAO(), tx);

        OrderService orders = new OrderService(new OrderDAO(), new OrderItemDAO(),
                new OrderStatusHistoryDAO(), new ShipmentDAO(), inventory, tx);

        ShipmentService shipments = new ShipmentService(new ShipmentDAO(), new OrderDAO(),
                new OrderItemDAO(), new OrderStatusHistoryDAO(), inventory, tx);

        // Tao don hang gom 2 san pham.
        cart.addItem(buyer.id(), sku.variant(), 2);

        long orderId = checkout.place(buyer.id(), ready(checkout, buyer, request(buyer, null)));

        orders.transition(orderId, OrderStatus.CONFIRMED, sales, "Confirm order");
        orders.transition(orderId, OrderStatus.PROCESSING, sales, "Prepare order");

        long shipmentId = shipments.create(orderId, "Test Carrier", "TRACK-" + unique()).id();

        assertEquals(5, count(tx, "SELECT on_hand FROM inventory_items WHERE variant_id=?", sku.variant()));
        assertEquals(2, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));

        // Hai nhan vien bat dau thao tac cung luc.
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CyclicBarrier start = new CyclicBarrier(2);

        boolean cancelled;
        boolean dispatched;

        try {
            Future<Boolean> cancel = workers.submit(() -> {
                start.await(15, TimeUnit.SECONDS);

                try {
                    orders.transition(orderId, OrderStatus.CANCELLED, sales, "Customer cancellation");
                    return true;
                } catch (ConflictException e) {
                    return false;
                }
            });

            Future<Boolean> dispatch = workers.submit(() -> {
                start.await(15, TimeUnit.SECONDS);

                try {
                    shipments.transition(shipmentId, ShipmentStatus.SHIPPED, warehouse, "Dispatch order");
                    return true;
                } catch (ConflictException e) {
                    return false;
                }
            });

            cancelled = cancel.get(30, TimeUnit.SECONDS);
            dispatched = dispatch.get(30, TimeUnit.SECONDS);
        } finally {
            workers.shutdownNow();
        }

        // Chi mot thao tac duoc thanh cong.
        assertNotEquals(cancelled, dispatched, "Exactly one operation must succeed");

        var result = orders.get(orderId);

        OrderStatus expectedOrder = cancelled ? OrderStatus.CANCELLED : OrderStatus.SHIPPED;
        ShipmentStatus expectedShipment = cancelled ? ShipmentStatus.CANCELLED : ShipmentStatus.SHIPPED;
        PaymentStatus expectedPayment = cancelled ? PaymentStatus.CANCELLED : PaymentStatus.PENDING;

        // Kiem tra tinh nhat quan cua du lieu.
        assertEquals(expectedOrder, result.order().status());
        assertEquals(expectedShipment, result.shipment().status());
        assertEquals(expectedPayment, result.payment().status());

        assertEquals(cancelled ? 5 : 3,
                count(tx, "SELECT on_hand FROM inventory_items WHERE variant_id=?", sku.variant()));

        assertEquals(0, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));

        var history = result.history().stream()
                .filter(h -> h.fromStatus() == OrderStatus.PROCESSING)
                .toList();

        assertEquals(1, history.size());
        assertEquals(expectedOrder, history.get(0).toStatus());
        assertEquals(Long.valueOf(cancelled ? sales : warehouse), history.get(0).changedByStaffId());

        System.out.println("Cancel success: " + cancelled);
        System.out.println("Dispatch success: " + dispatched);
        System.out.println("Final order status: " + result.order().status());

    }

    static void online(TransactionManager tx,long admin,boolean success) throws Exception {
        var buyer = buyer(tx);
        var sku = sku(tx,2);
        new CartService(tx,new CatalogService(tx)).addItem(buyer.id(),sku.variant(),1);
        var service = new CheckoutService(tx);
        var draft = new CheckoutRequest(buyer.address(),"Test Buyer","0901234567","",UUID.randomUUID(),null,PaymentMethod.VNPAY);
        var review = service.preview(buyer.id(),draft);
        var req = new CheckoutRequest(draft.addressId(),draft.recipientName(),draft.recipientPhone(),"",
                draft.requestKey(),review.hash(),PaymentMethod.VNPAY);
        var sent = new java.util.concurrent.atomic.AtomicInteger();
        java.util.function.BiConsumer<String,Order> notify = (email,order) -> {
            assertTrue(email.endsWith("@example.invalid"));
            assertEquals(order.id(),service.receipt(buyer.id(),order.id()).order().id());
            sent.incrementAndGet();
        };
        long id = service.place(buyer.id(),req,notify);
        assertEquals(id,service.place(buyer.id(),req,notify));
        assertEquals(1,sent.get());
        var orders = new OrderService(new OrderDAO(),new OrderItemDAO(),new OrderStatusHistoryDAO(),
                new ShipmentDAO(),new InventoryService(new InventoryItemDAO(),tx),tx);
        assertThrows(ConflictException.class,()->orders.transition(id,OrderStatus.CONFIRMED,admin,"test"));
        var payment = service.receipt(buyer.id(),id).payment();
        var gateway = new com.fashionstore.integration.VnPay(Map.of("VNP_TMN_CODE","TEST0001",
                "VNP_HASH_SECRET","fixture","VNP_RETURN_URL","https://example.invalid/payment/vnpay/return"));
        assertTrue(gateway.url(payment,"127.0.0.1").contains("vnp_Amount=10000000"));
        var ipn = new VnPayService(tx,gateway);
        var params = new TreeMap<String,String>();
        params.put("vnp_TmnCode","TEST0001");
        params.put("vnp_TxnRef",payment.transactionReference());
        params.put("vnp_TransactionNo","1234567");
        params.put("vnp_ResponseCode",success?"00":"24");
        params.put("vnp_TransactionStatus",success?"00":"02");
        params.put("vnp_Amount","1");
        assertEquals("97",ipn.notifyPayment(params));
        sign(params);
        assertEquals("04",ipn.notifyPayment(params));
        params.put("vnp_Amount","10000000");
        sign(params);
        assertEquals(id,ipn.returnedOrder(params));
        assertEquals(PaymentStatus.PENDING,orders.get(id).payment().status());
        assertEquals("00",ipn.notifyPayment(params));
        assertEquals("02",ipn.notifyPayment(params));
        assertEquals(success?1:0,count(tx,"SELECT count(*) FROM email_outbox WHERE order_id=? AND event_type='PAID'",id));
        assertEquals(success?PaymentStatus.PAID:PaymentStatus.CANCELLED,orders.get(id).payment().status());
        assertEquals(success?1:0,count(tx,"SELECT reserved FROM inventory_items WHERE variant_id=?",sku.variant()));
    }

    /** Nhân viên hủy đơn, sau đó VNPay mới báo khách đã trả: tiền không được phép mất dấu. */
    static void paidAfterCancel(TransactionManager tx,long admin) throws Exception {
        var buyer = buyer(tx);
        var sku = sku(tx,2);
        new CartService(tx,new CatalogService(tx)).addItem(buyer.id(),sku.variant(),1);
        var service = new CheckoutService(tx);
        var draft = new CheckoutRequest(buyer.address(),"Test Buyer","0901234567","",UUID.randomUUID(),null,PaymentMethod.VNPAY);
        var req = new CheckoutRequest(draft.addressId(),draft.recipientName(),draft.recipientPhone(),"",
                draft.requestKey(),service.preview(buyer.id(),draft).hash(),PaymentMethod.VNPAY);
        long id = service.place(buyer.id(),req,(email,order) -> {});
        var orders = new OrderService(new OrderDAO(),new OrderItemDAO(),new OrderStatusHistoryDAO(),
                new ShipmentDAO(),new InventoryService(new InventoryItemDAO(),tx),tx);
        var payment = service.receipt(buyer.id(),id).payment();
        orders.transition(id,OrderStatus.CANCELLED,admin,"Cancel before IPN");

        var gateway = new com.fashionstore.integration.VnPay(Map.of("VNP_TMN_CODE","TEST0001",
                "VNP_HASH_SECRET","fixture","VNP_RETURN_URL","https://example.invalid/payment/vnpay/return"));
        var params = new TreeMap<String,String>(Map.of("vnp_TmnCode","TEST0001",
                "vnp_TxnRef",payment.transactionReference(),"vnp_TransactionNo","7654321",
                "vnp_ResponseCode","00","vnp_TransactionStatus","00","vnp_Amount","10000000"));
        sign(params);
        var ipn = new VnPayService(tx,gateway);
        assertEquals("00",ipn.notifyPayment(params));
        assertEquals("02",ipn.notifyPayment(params));
        assertEquals(PaymentStatus.PAID,orders.get(id).payment().status());
        assertEquals(OrderStatus.CANCELLED,orders.get(id).order().status());
        assertEquals(0,count(tx,"SELECT reserved FROM inventory_items WHERE variant_id=?",sku.variant()));
        // Vào danh sách chờ hoàn, hoàn một lần rồi ra khỏi danh sách; không hoàn lần hai.
        var money = new PaymentService(tx);
        assertTrue(money.refundDue().stream().anyMatch(x -> x.orderId()==id));
        money.recordRefund(id);
        assertEquals(1,count(tx,"SELECT count(*) FROM email_outbox WHERE event_type='REFUNDED' AND order_id=?",id));
        assertTrue(money.refundDue().stream().noneMatch(x -> x.orderId()==id));
        assertEquals(PaymentStatus.REFUNDED,orders.get(id).payment().status());
        assertThrows(ConflictException.class,()->money.recordRefund(id));
        assertEquals(1,count(tx,"SELECT count(*) FROM email_outbox WHERE event_type='REFUNDED' AND order_id=?",id)); // bấm lại không xếp thêm thư
    }

    private static void sign(TreeMap<String,String> p) throws Exception {
        p.remove("vnp_SecureHash");
        var mac=javax.crypto.Mac.getInstance("HmacSHA512");
        mac.init(new javax.crypto.spec.SecretKeySpec("fixture".getBytes(),"HmacSHA512"));
        String query=String.join("&",p.entrySet().stream().map(Object::toString).toList());
        p.put("vnp_SecureHash",HexFormat.of().formatHex(mac.doFinal(query.getBytes())));
    }

    /** Khách tự hủy: chỉ đơn của mình, chỉ trước khi xuất kho, đơn VNPay đã trả thì vào danh sách chờ hoàn. */
    static void customerCancel(TransactionManager tx, long admin) throws Exception {
        var buyer = buyer(tx);
        var other = buyer(tx);
        var sku = sku(tx, 5);
        var cart = new CartService(tx, new CatalogService(tx));
        var checkout = new CheckoutService(tx);
        var orders = com.fashionstore.service.StaffServices.orders(tx);
        var shipments = com.fashionstore.service.StaffServices.shipments(tx);
        cart.addItem(buyer.id(), sku.variant(), 2);
        long mine = checkout.place(buyer.id(), ready(checkout, buyer, request(buyer, "")));
        assertThrows(NotFoundException.class, () -> orders.cancelByCustomer(mine, other.id(), ""));
        orders.cancelByCustomer(mine, buyer.id(), "Doi y");
        assertEquals(OrderStatus.CANCELLED, orders.get(mine).order().status());
        assertEquals(0, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));
        assertThrows(ConflictException.class, () -> orders.cancelByCustomer(mine, buyer.id(), ""));
        assertEquals(1, count(tx, "SELECT count(*) FROM email_outbox WHERE event_type='CANCELLED' AND order_id=?", mine));

        cart.addItem(buyer.id(), sku.variant(), 1);
        long sent = checkout.place(buyer.id(), ready(checkout, buyer, request(buyer, "")));
        orders.transition(sent, OrderStatus.CONFIRMED, admin, "t");
        orders.transition(sent, OrderStatus.PROCESSING, admin, "t");
        long shipment = shipments.create(sent, "Carrier", "TRACK-" + unique()).id();
        shipments.transition(shipment, ShipmentStatus.SHIPPED, admin, "t");
        assertThrows(ConflictException.class, () -> orders.cancelByCustomer(sent, buyer.id(), ""));
        assertEquals(OrderStatus.SHIPPED, orders.get(sent).order().status());

        cart.addItem(buyer.id(), sku.variant(), 1);
        var draft = new CheckoutRequest(buyer.address(), "Test Buyer", "0901234567", "", UUID.randomUUID(), null, PaymentMethod.VNPAY);
        var req = new CheckoutRequest(draft.addressId(), draft.recipientName(), draft.recipientPhone(), "",
                draft.requestKey(), checkout.preview(buyer.id(), draft).hash(), PaymentMethod.VNPAY);
        long paid = checkout.place(buyer.id(), req, (email, order) -> {});
        tx.inTransaction(c -> {
            try (var s = c.prepareStatement("UPDATE payments SET status='PAID', collected_at=now(), vnp_transaction_no='99' "
                    + "WHERE id=(SELECT payment_id FROM orders WHERE id=?)")) {
                s.setLong(1, paid);
                s.executeUpdate();
            }
            return null;
        });
        orders.cancelByCustomer(paid, buyer.id(), "");
        assertEquals(PaymentStatus.PAID, orders.get(paid).payment().status());
        var payments = new PaymentService(tx);
        assertTrue(payments.refundDue().stream().anyMatch(r -> r.orderId() == paid));
        payments.recordRefund(paid);
        assertEquals(PaymentStatus.REFUNDED, orders.get(paid).payment().status());
    }

    /** Đơn VNPay bỏ dở bị hủy và nhả hàng; đơn còn mới và đơn COD không bị đụng. */
    static void expiredVnPayReleasesStock(TransactionManager tx) {
        var buyer = buyer(tx);
        var sku = sku(tx, 3);
        var cart = new CartService(tx, new CatalogService(tx));
        var checkout = new CheckoutService(tx);
        var orders = com.fashionstore.service.StaffServices.orders(tx);
        cart.addItem(buyer.id(), sku.variant(), 1);
        var draft = new CheckoutRequest(buyer.address(), "Test Buyer", "0901234567", "", UUID.randomUUID(), null, PaymentMethod.VNPAY);
        var req = new CheckoutRequest(draft.addressId(), draft.recipientName(), draft.recipientPhone(), "",
                draft.requestKey(), checkout.preview(buyer.id(), draft).hash(), PaymentMethod.VNPAY);
        long online = checkout.place(buyer.id(), req, (email, order) -> {});
        cart.addItem(buyer.id(), sku.variant(), 1);
        long cod = checkout.place(buyer.id(), ready(checkout, buyer, request(buyer, "")));
        orders.cancelExpiredVnPay(java.time.Duration.ofMinutes(30));
        assertEquals(OrderStatus.PENDING, orders.get(online).order().status());
        orders.cancelExpiredVnPay(java.time.Duration.ofMinutes(-1));
        assertEquals(OrderStatus.CANCELLED, orders.get(online).order().status());
        assertEquals(PaymentStatus.CANCELLED, orders.get(online).payment().status());
        assertEquals(OrderStatus.PENDING, orders.get(cod).order().status());
        assertEquals(1, count(tx, "SELECT reserved FROM inventory_items WHERE variant_id=?", sku.variant()));
    }
}
