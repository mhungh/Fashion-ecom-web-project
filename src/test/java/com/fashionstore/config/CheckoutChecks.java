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
    private static final BigDecimal PRICE=new BigDecimal("100000.00");
    private static String unique(){return UUID.randomUUID().toString();}
    private record Buyer(long id,long address){}
    private record SKU(long product,long variant,String code){}
    private static Buyer buyer(TransactionManager tx){
        long id=new AuthService(tx).register("checkout-"+unique()+"@example.invalid","synthetic-password-for-IT-only","Test Buyer","0901234567");
        Address a=new Address();a.setStreet("123 Test");a.setWard("Ward");a.setCity("City");a.setDefault(true);
        return new Buyer(id,new AddressService(tx).addAddress(id,a));
    }
    private static SKU sku(TransactionManager tx,int onHand){
        long category=new CategoryService(tx).save(null,"Category "+unique(),true);
        var products=new ProductService(tx);
        long product=products.saveProduct(null,category,"Checkout "+unique(),"Fixture",true);
        String code="SKU-"+unique();
        long variant=products.saveVariant(null,product,code,"Blue L","L","Blue",PRICE,true);
        new InventoryService(new InventoryItemDAO(),tx).adjust(variant,onHand);
        return new SKU(product,variant,code);
    }
    private static Coupon coupon(TransactionManager tx,int limit){
        OffsetDateTime now=OffsetDateTime.now();
        Coupon draft=new Coupon(0,"SAVE-"+unique().toUpperCase(Locale.ROOT),CouponType.PERCENTAGE,new BigDecimal("10.00"),
            BigDecimal.ZERO,null,now.minusHours(1),now.plusDays(1),limit,true);
        long id=new CouponService(tx).save(draft);
        return new Coupon(id,draft.code(),draft.type(),draft.value(),draft.minOrderAmount(),null,draft.startsAt(),draft.endsAt(),limit,true);
    }
    private static CheckoutRequest request(Buyer buyer,String coupon){
        return new CheckoutRequest(buyer.address(),"Test Buyer","0901234567",coupon,UUID.randomUUID(),null);
    }
    private static CheckoutRequest ready(CheckoutService service,Buyer buyer,CheckoutRequest request){
        var review=service.preview(buyer.id(),request);
        return new CheckoutRequest(request.addressId(),request.recipientName(),request.recipientPhone(),request.couponCode(),request.requestKey(),review.hash());
    }
    private static long count(TransactionManager tx,String sql,long id){
        return tx.inTransaction(c->{try(var s=c.prepareStatement(sql)){
            s.setLong(1,id);try(var r=s.executeQuery()){r.next();return r.getLong(1);}
        }});
    }
    static void commitReplayAndCancel(TransactionManager tx,long admin)throws Exception{
        Buyer buyer=buyer(tx),other=buyer(tx);
        SKU sku=sku(tx,4);Coupon coupon=coupon(tx,2);
        CartService cart=new CartService(tx,new CatalogService(tx));
        CheckoutService service=new CheckoutService(tx);
        cart.addItem(buyer.id(),sku.variant(),2);
        assertThrows(NotFoundException.class,()->service.preview(buyer.id(),request(other,coupon.code())));
        var request=ready(service,buyer,request(buyer,coupon.code()));
        assertEquals(0,count(tx,"SELECT count(*) FROM order_coupons WHERE coupon_id=?",coupon.id()));
        assertEquals(0,count(tx,"SELECT reserved FROM inventory_items WHERE variant_id=?",sku.variant()));
        ExecutorService workers=Executors.newFixedThreadPool(2);
        long order;
        try{
            CountDownLatch go=new CountDownLatch(1);
            Callable<Long> submit=()->{go.await();return service.place(buyer.id(),request);};
            var a=workers.submit(submit);var b=workers.submit(submit);go.countDown();
            order=a.get(20,TimeUnit.SECONDS);assertEquals(order,b.get(20,TimeUnit.SECONDS).longValue());
        }finally{workers.shutdownNow();}
        assertEquals(1,count(tx,"SELECT count(*) FROM orders WHERE customer_id=?",buyer.id()));
        var receipt=service.receipt(buyer.id(),order);
        assertEquals(new BigDecimal("180000.00"),receipt.order().total());
        assertEquals(new BigDecimal("180000.00"),receipt.payment().amount());
        assertEquals(PaymentStatus.PENDING,receipt.payment().status());
        assertEquals(2,receipt.items().get(0).quantity());
        assertEquals(PRICE,receipt.items().get(0).unitPrice());
        assertEquals(1,count(tx,"SELECT count(*) FROM order_status_history WHERE order_id=?",order));
        assertEquals(1,count(tx,"SELECT count(*) FROM order_payments WHERE order_id=?",order));
        assertEquals(1,count(tx,"SELECT count(*) FROM order_coupons WHERE order_id=?",order));
        assertEquals(2,count(tx,"SELECT reserved FROM inventory_items WHERE variant_id=?",sku.variant()));
        assertTrue(cart.getCart(buyer.id()).getItems().isEmpty());
        assertEquals(order,service.place(buyer.id(),request)); // empty cart replay
        var changed=new CheckoutRequest(request.addressId(),request.recipientName(),request.recipientPhone(),request.couponCode(),request.requestKey(),"0".repeat(64));
        assertThrows(ConflictException.class,()->service.place(buyer.id(),changed));
        cart.addItem(buyer.id(),sku.variant(),1);
        assertEquals(order,service.place(buyer.id(),request)); // old replay never clears a new cart
        assertEquals(1,cart.getCart(buyer.id()).getItems().size());
        assertThrows(NotFoundException.class,()->service.receipt(other.id(),order));
        var paymentService=new PaymentService(tx);
        assertThrows(ConflictException.class,()->paymentService.recordCodCollected(order,admin));
        new OrderService(new OrderDAO(),new OrderItemDAO(),new OrderStatusHistoryDAO(),new ShipmentDAO(),
            new InventoryService(new InventoryItemDAO(),tx),tx).transition(order,OrderStatus.CANCELLED,admin,"Test cancel");
        assertEquals(PaymentStatus.CANCELLED,paymentService.get(order).status());
        assertEquals(0,count(tx,"SELECT reserved FROM inventory_items WHERE variant_id=?",sku.variant()));
        assertEquals(1,count(tx,"SELECT count(*) FROM order_coupons WHERE coupon_id=?",coupon.id())); // no restoration
    }
    static void staleReviewAndRollback(TransactionManager tx){
        Buyer buyer=buyer(tx);SKU sku=sku(tx,3);Coupon coupon=coupon(tx,3);
        CartService cart=new CartService(tx,new CatalogService(tx));CheckoutService service=new CheckoutService(tx);
        cart.addItem(buyer.id(),sku.variant(),1);
        var stale=ready(service,buyer,request(buyer,coupon.code()));
        cart.updateQuantity(buyer.id(),sku.variant(),2);
        assertThrows(ConflictException.class,()->service.place(buyer.id(),stale));
        var priceReview=ready(service,buyer,request(buyer,coupon.code()));
        new ProductService(tx).saveVariant(sku.variant(),sku.product(),sku.code(),"Blue L","L","Blue",new BigDecimal("110000.00"),true);
        assertThrows(ConflictException.class,()->service.place(buyer.id(),priceReview));
        var request=ready(service,buyer,request(buyer,coupon.code()));
        // Force a failure at the last checkout write, after order, item, payment, coupon and cart clear.
        // Only used inside guarded ephemeral IT schema; no production migration includes this trigger.
        tx.inTransaction(c->{try(var s=c.createStatement()){
            s.execute("CREATE FUNCTION it_reject_checkout() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'forced rollback'; END; $$");
            s.execute("CREATE TRIGGER it_reject_checkout BEFORE INSERT ON checkout_requests FOR EACH ROW EXECUTE FUNCTION it_reject_checkout()");
        }return null;});
        long paymentCount=count(tx,"SELECT count(*) FROM payments WHERE id>?",0);
        try{assertThrows(DataAccessException.class,()->service.place(buyer.id(),request));}
        finally{tx.inTransaction(c->{try(var s=c.createStatement()){s.execute("DROP TRIGGER it_reject_checkout ON checkout_requests");s.execute("DROP FUNCTION it_reject_checkout()");}return null;});}
        assertEquals(0,count(tx,"SELECT count(*) FROM orders WHERE customer_id=?",buyer.id()));
        assertEquals(paymentCount,count(tx,"SELECT count(*) FROM payments WHERE id>?",0));
        assertEquals(0,count(tx,"SELECT reserved FROM inventory_items WHERE variant_id=?",sku.variant()));
        assertEquals(0,count(tx,"SELECT count(*) FROM order_coupons WHERE coupon_id=?",coupon.id()));
        assertEquals(2,cart.getCart(buyer.id()).getItems().get(0).getQuantity());
        assertTrue(service.place(buyer.id(),request)>0);
    }
    static void competingBuyers(TransactionManager tx,boolean stockLimited)throws Exception{
        Buyer one=buyer(tx),two=buyer(tx);SKU sku=sku(tx,stockLimited?1:2);Coupon coupon=coupon(tx,stockLimited?2:1);
        CartService cart=new CartService(tx,new CatalogService(tx));CheckoutService service=new CheckoutService(tx);
        cart.addItem(one.id(),sku.variant(),1);cart.addItem(two.id(),sku.variant(),1);
        var first=ready(service,one,request(one,coupon.code()));var second=ready(service,two,request(two,coupon.code()));
        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch go=new CountDownLatch(1);
        try{
            var a=pool.submit(()->attempt(service,one,first,go));var b=pool.submit(()->attempt(service,two,second,go));
            go.countDown();boolean aSuccess=a.get(20,TimeUnit.SECONDS),bSuccess=b.get(20,TimeUnit.SECONDS);
            assertNotEquals(aSuccess,bSuccess);
            assertEquals(1,count(tx,"SELECT reserved FROM inventory_items WHERE variant_id=?",sku.variant()));
            assertEquals(1,count(tx,"SELECT count(*) FROM order_coupons WHERE coupon_id=?",coupon.id()));
            assertEquals(1,cart.getCart(aSuccess?two.id():one.id()).getItems().size());
        }finally{pool.shutdownNow();}
    }
    private static boolean attempt(CheckoutService service,Buyer buyer,CheckoutRequest request,CountDownLatch latch)throws Exception{
        latch.await();try{service.place(buyer.id(),request);return true;}catch(ConflictException e){return false;}
    }
    static void collectCod(TransactionManager tx,long admin){
        Buyer buyer=buyer(tx);SKU sku=sku(tx,1);
        CartService cart=new CartService(tx,new CatalogService(tx));CheckoutService checkout=new CheckoutService(tx);
        cart.addItem(buyer.id(),sku.variant(),1);
        long order=checkout.place(buyer.id(),ready(checkout,buyer,request(buyer,"")));
        var inventory=new InventoryService(new InventoryItemDAO(),tx);
        var orders=new OrderService(new OrderDAO(),new OrderItemDAO(),new OrderStatusHistoryDAO(),new ShipmentDAO(),inventory,tx);
        var shipments=new ShipmentService(new ShipmentDAO(),new OrderDAO(),new OrderItemDAO(),new OrderStatusHistoryDAO(),inventory,tx);
        orders.transition(order,OrderStatus.CONFIRMED,admin,"Confirmed");orders.transition(order,OrderStatus.PROCESSING,admin,"Processing");
        var shipment=shipments.create(order,"Test carrier","TRACK-"+unique());
        shipments.transition(shipment.id(),ShipmentStatus.SHIPPED,admin,"Sent");
        shipments.transition(shipment.id(),ShipmentStatus.IN_TRANSIT,admin,"Transit");
        shipments.transition(shipment.id(),ShipmentStatus.DELIVERED,admin,"Delivered");
        var payment=new PaymentService(tx);
        var paid=payment.recordCodCollected(order,admin);
        assertEquals(PaymentStatus.PAID,paid.status());
        assertEquals(admin,paid.collectedByStaffId().longValue());
        assertEquals(paid.collectedAt(),payment.recordCodCollected(order,admin).collectedAt());
    }
}
