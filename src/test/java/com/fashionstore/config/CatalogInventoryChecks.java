package com.fashionstore.config;

import com.fashionstore.dao.InventoryItemDAO;
import com.fashionstore.exception.*;
import com.fashionstore.service.*;
import com.fashionstore.util.TransactionManager;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Real DB fixtures called by DatabaseFoundationIT; reuse its guarded isolated schema and pool. */
final class CatalogInventoryChecks {
    private static String unique(){return UUID.randomUUID().toString();}
    private static final BigDecimal PRICE=new BigDecimal("199000.00");
    private record Fixture(long category,long product,long variant,String sku){}
    private static Fixture fixture(TransactionManager tx) {
        String suffix=unique();
        long category=new CategoryService(tx).save(null,"Category "+suffix,true);
        var products=new ProductService(tx);
        long product=products.saveProduct(null,category,"Fashion "+suffix,"Test catalog",true);
        String sku="SKU-"+suffix;
        long variant=products.saveVariant(null,product,sku,"Black M","M","Black",PRICE,true);
        return new Fixture(category,product,variant,sku);
    }

    static void catalogAndCart(TransactionManager tx) {
        Fixture f=fixture(tx);
        var products=new ProductService(tx);
        var categories=new CategoryService(tx);
        var catalog=new CatalogService(tx);
        var inventory=new InventoryService(new InventoryItemDAO(),tx);
        assertEquals(0,catalog.detail(f.product()).variants().get(0).available());
        assertEquals(PRICE,catalog.detail(f.product()).variants().get(0).variant().getPrice());
        assertThrows(ConflictException.class,()->products.saveVariant(null,f.product(),f.sku(),"Other","L","Blue",PRICE,true));
        assertThrows(ConflictException.class,()->products.saveVariant(null,f.product(),"NEW-"+unique(),"Duplicate","m","BLACK",PRICE,true));
        assertEquals(1,products.variants(f.product()).size());
        var orphan=assertThrows(DataAccessException.class,()->tx.inTransaction(c->{
            new InventoryItemDAO().create(c,Long.MAX_VALUE,"ORPHAN-"+unique());return null;
        }));
        assertEquals("23503",((java.sql.SQLException)orphan.getCause()).getSQLState());
        assertThrows(ValidationException.class,()->products.saveVariant(f.variant(),f.product(),"wrong","Other","M","Black",PRICE,true));

        long img1=products.saveImage(null,f.product(),"https://example.invalid/one.jpg",true,1);
        long img2=products.saveImage(null,f.product(),"https://example.invalid/two.jpg",true,0);
        var images=products.images(f.product());
        assertEquals(img2,images.get(0).getId());
        assertEquals(1,images.stream().filter(i->i.isPrimary()).count());
        assertThrows(NotFoundException.class,()->products.saveImage(Long.MAX_VALUE,f.product(),"https://example.invalid/three.jpg",true,0));
        assertEquals(img2,products.images(f.product()).get(0).getId()); // rollback restored primary
        products.deleteImage(f.product(),img1);
        assertEquals(1,products.images(f.product()).size());

        var page=catalog.page(" Fashion ",f.category(),1,10);
        assertEquals(1,page.items().size()); assertEquals(f.product(),page.items().get(0).id());
        assertEquals(PRICE,page.items().get(0).price()); assertFalse(page.hasNext());
        assertTrue(catalog.page("no matching text",f.category(),1,10).items().isEmpty());
        categories.save(f.category(),"Hidden "+unique(),false);
        assertTrue(catalog.page("",null,1,100).categories().stream().noneMatch(c->c.getId()==f.category()));
        assertEquals(1,catalog.page("",f.category(),1,10).items().size()); // category only hides menu

        inventory.adjust(UUID.randomUUID(), f.variant(),2, null, null);
        long buyer=new AuthService(tx).register("catalog-"+unique()+"@example.invalid","synthetic-password-for-IT-only","Catalog Buyer",null);
        var cart=new CartService(tx,catalog);
        cart.addItem(buyer,f.variant(),1);
        var storedCart=cart.getCart(buyer);
        assertEquals(PRICE,storedCart.calculateSubtotal());
        var invalidCart=assertThrows(DataAccessException.class,()->tx.inTransaction(c->{
            try(var sql=c.prepareStatement("INSERT INTO cart_items(cart_id,variant_id,quantity) VALUES (?,?,1)")){
                sql.setLong(1,storedCart.getId());sql.setLong(2,Long.MAX_VALUE);sql.executeUpdate();
            }
            return null;
        }));
        assertEquals("23503",((java.sql.SQLException)invalidCart.getCause()).getSQLState());
        assertThrows(IllegalArgumentException.class,()->cart.addItem(buyer,f.variant(),2));
        assertEquals(2,catalog.detail(f.product()).variants().get(0).available()); // cart doesn't reserve
        products.saveProduct(f.product(),f.category(),"Hidden product","",false);
        assertThrows(NotFoundException.class,()->catalog.detail(f.product()));
        assertTrue(catalog.page("",f.category(),1,10).items().isEmpty());
        assertThrows(IllegalArgumentException.class,()->cart.addItem(buyer,f.variant(),1));
        assertFalse(cart.getCart(buyer).getItems().get(0).getProduct().isActive());
        cart.removeItem(buyer,f.variant());
        assertTrue(cart.getCart(buyer).getItems().isEmpty());
    }

    static void concurrentReservations(TransactionManager tx) throws Exception {
        Fixture f=fixture(tx);
        var dao=new InventoryItemDAO();
        var inventory=new InventoryService(dao,tx);
        inventory.adjust(UUID.randomUUID(), f.variant(),1, null, null);
        CountDownLatch ready=new CountDownLatch(2);
        ExecutorService workers=Executors.newFixedThreadPool(2);
        Callable<Boolean> reserve=()->{
            try {
                return tx.inTransaction(c->{
                    ready.countDown();
                    if(!ready.await(10,TimeUnit.SECONDS))throw new IllegalStateException("second transaction did not start");
                    inventory.reserve(c,f.variant(),1);
                    return true;
                });
            } catch(ConflictException e){return false;}
        };
        try {
            Future<Boolean> first=workers.submit(reserve), second=workers.submit(reserve);
            // Exactly one independent connection/transaction can reserve the final item.
            int success=(first.get(20,TimeUnit.SECONDS)?1:0)+(second.get(20,TimeUnit.SECONDS)?1:0);
            assertEquals(1,success);
        } finally {workers.shutdownNow();}
        var stock=tx.inTransaction(c->dao.findByVariant(c,f.variant()));
        assertEquals(1,stock.onHand()); assertEquals(1,stock.reserved()); assertEquals(0,stock.available());
        assertThrows(ConflictException.class,()->inventory.adjust(UUID.randomUUID(), f.variant(),-1, null, null));
        tx.inTransaction(c->{inventory.release(c,f.variant(),1);return null;});
        assertEquals(1,tx.inTransaction(c->dao.findByVariant(c,f.variant())).available());
        tx.inTransaction(c->{inventory.reserve(c,f.variant(),1);return null;});
        new ProductService(tx).saveVariant(f.variant(),f.product(),f.sku(),"Disabled","M","Black",PRICE,false);
        assertThrows(ConflictException.class,()->tx.inTransaction(c->{inventory.reserve(c,f.variant(),1);return null;}));
        tx.inTransaction(c->{inventory.deduct(c,f.variant(),1);return null;}); // historical reserved item may dispatch
        var after=tx.inTransaction(c->dao.findByVariant(c,f.variant()));
        assertEquals(0,after.onHand()); assertEquals(0,after.reserved());
        inventory.adjust(UUID.randomUUID(), f.variant(),1, null, null);
        // Disabled variant must reject even when physical stock is available.
        assertThrows(ConflictException.class,()->tx.inTransaction(c->{inventory.reserve(c,f.variant(),1);return null;}));
        new ProductService(tx).saveVariant(f.variant(),f.product(),f.sku(),"Enabled","M","Black",PRICE,true);
        new ProductService(tx).saveProduct(f.product(),f.category(),"Disabled product","",false);
        assertThrows(ConflictException.class,()->tx.inTransaction(c->{inventory.reserve(c,f.variant(),1);return null;}));
        inventory.adjust(UUID.randomUUID(), f.variant(),Integer.MAX_VALUE-1, null, null);
        assertThrows(ConflictException.class,()->inventory.adjust(UUID.randomUUID(), f.variant(),1, null, null));
        assertEquals(Integer.MAX_VALUE,tx.inTransaction(c->dao.findByVariant(c,f.variant())).onHand());
    }
    static void inventoryAdjustmentRetry(TransactionManager tx) {
        Fixture f = fixture(tx);
        var dao = new InventoryItemDAO();
        var inventory = new InventoryService(dao, tx);

        inventory.adjust(UUID.randomUUID(), f.variant(), 10, null, null);
        UUID requestA = UUID.randomUUID();
        // A đã commit nhưng trình duyệt không nhận được phản hồi.
        inventory.adjust(requestA, f.variant(), 5, null, null);
        // B điều chỉnh độc lập, tồn quay về đúng 10 nên so sánh số tồn không phát hiện được lần gửi lại.
        inventory.adjust(UUID.randomUUID(), f.variant(), -5, null, null);
        // A gửi lại yêu cầu cũ.
        assertEquals(10, inventory.adjust(requestA, f.variant(), 5, null, null).onHand());
        // Dùng lại mã cho nội dung khác bị từ chối.
        assertThrows(ConflictException.class, () -> inventory.adjust(requestA, f.variant(), 6, null, null));
        // Yêu cầu bị từ chối không được giữ mã, lần sau vẫn xử lý được.
        UUID rejected = UUID.randomUUID();
        assertThrows(ConflictException.class, () -> inventory.adjust(rejected, f.variant(), -11, null, null));
        inventory.adjust(UUID.randomUUID(), f.variant(), 1, null, null);
        assertEquals(0, inventory.adjust(rejected, f.variant(), -11, null, null).onHand());
    }
}
