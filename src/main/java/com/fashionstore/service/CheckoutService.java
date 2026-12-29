package com.fashionstore.service;

import com.fashionstore.dao.*;
import com.fashionstore.dto.*;
import com.fashionstore.exception.*;
import com.fashionstore.model.*;
import com.fashionstore.util.TransactionManager;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.util.*;
import com.fashionstore.enums.PaymentMethod;
import java.util.function.BiConsumer;

public final class CheckoutService {
    private static final BigDecimal SHIPPING_FEE=BigDecimal.ZERO.setScale(2);
    private final TransactionManager tx;
    private final CustomerDAO customers=new CustomerDAO();
    private final AddressDAO addresses=new AddressDAO();
    private final CartDAO carts=new CartDAO();
    private final CartItemDAO items=new CartItemDAO();
    private final CheckoutCatalogDAO catalog=new CheckoutCatalogDAO();
    private final InventoryItemDAO stock=new InventoryItemDAO();
    private final CheckoutRequestDAO requests=new CheckoutRequestDAO();
    private final OrderDAO orders=new OrderDAO();
    private final OrderItemDAO orderItems=new OrderItemDAO();
    private final CouponService coupons;
    private final PaymentService payments;
    private final OrderService orderService;
    public CheckoutService(TransactionManager tx){
        this.tx=tx;
        coupons=new CouponService(tx);payments=new PaymentService(tx);
        orderService=new OrderService(orders,orderItems,new OrderStatusHistoryDAO(),new ShipmentDAO(),new InventoryService(stock,tx),tx);
    }
    public record FormData(String name,String phone,List<Address> addresses){
        public String getName() { return name; }
        public String getPhone() { return phone; }
        public List<Address> getAddresses() { return addresses; }
    }
    public record Review(long addressId,String name,String phone,String shippingAddress,
                         List<OrderService.CanonicalLine> lines,BigDecimal subtotal, CouponResult coupon,
                         BigDecimal shippingFee,BigDecimal total,String hash){
        public long getAddressId() { return addressId; }
        public String getName() { return name; }
        public String getPhone() { return phone; }
        public String getShippingAddress() { return shippingAddress; }
        public List<OrderService.CanonicalLine> getLines() { return lines; }
        public BigDecimal getSubtotal() { return subtotal; }
        public CouponResult getCoupon() { return coupon; }
        public BigDecimal getShippingFee() { return shippingFee; }
        public BigDecimal getTotal() { return total; }
        public String getHash() { return hash; }
    }
    public record Receipt(Order order,List<OrderItem> items,Payment payment){
        public Order getOrder() { return order; }
        public List<OrderItem> getItems() { return items; }
        public Payment getPayment() { return payment; }
    }
    public FormData form(long customerId){return tx.inTransaction(c->{
        Customer user=customers.findById(c,customerId);
        if(user==null||!user.isActive())throw new ForbiddenException("Tài khoản khách hàng đã bị khóa");
        return new FormData(user.getFullName(),user.getPhone(),addresses.findByCustomerId(c,customerId));
    });}
    public Review preview(long customerId,CheckoutRequest request){return tx.inTransaction(c->{
        Cart cart=lockCart(c,customerId);
        return review(c,customerId,cart,request,false);
    });}
    private record Placement(long id, Order order, String email) {}

    public long place(long customerId,CheckoutRequest request){
        return place(customerId,request,(email,order) -> {});
    }

    public long place(long customerId,CheckoutRequest request,BiConsumer<String,Order> afterCommit){
        Placement result = save(customerId,request);
        // Khi gửi lại cùng requestKey, save chỉ trả ID cũ nên không gửi thư lần hai.
        if(result.order()!=null) afterCommit.accept(result.email(),result.order());
        return result.id();
    }

    private Placement save(long customerId,CheckoutRequest request){
        if(request==null||request.requestKey()==null||request.reviewHash()==null||!request.reviewHash().matches("[0-9a-f]{64}"))
            throw new ValidationException("Cần xem lại đơn trước khi đặt");
        return tx.inTransaction(c->{
            Cart cart=lockCart(c,customerId);
            // Same-customer submissions serialize on the customer/cart lock. Check completed key BEFORE reading cart.
            var completed=requests.find(c,customerId,request.requestKey());
            if(completed!=null){
                if(!completed.reviewHash().equals(request.reviewHash()))throw new ConflictException("Yêu cầu đặt hàng này đã dùng cho một đơn khác");
                return new Placement(completed.orderId(),null,null);
            }
            Review review=review(c,customerId,cart,request,true);
            if(!review.hash().equals(request.reviewHash()))throw new ConflictException("Giỏ hàng, địa chỉ, giá hoặc mã giảm giá vừa thay đổi, hãy xem lại");
            var lines=review.lines().stream().map(l->new OrderService.RequestedLine(l.variantId(),l.quantity())).toList();
            long orderId=orderService.createOrder(c,new OrderService.CreateRequest(customerId,review.addressId(),lines),
                (connection,ignored)->new OrderService.ValidatedOrder(customerId,review.name(),review.phone(),review.shippingAddress(),
                    review.coupon().discount(),review.shippingFee(),review.lines()));
            payments.create(c,orderId,request.method());
            coupons.link(c,orderId,review.coupon());
            items.clearCart(c,cart.getId());
            if(!carts.updateTimestamp(c,cart.getId()))throw new SQLException("Không tìm thấy giỏ hàng");
            requests.insert(c,customerId,request.requestKey(),orderId,review.hash());
            return new Placement(orderId,orders.findById(c,orderId),customers.findById(c,customerId).getEmail());
        });
    }
    public Receipt receipt(long customer,long orderId){return tx.inTransaction(c->{
        // Khóa dòng đơn đến khi đọc xong, để việc hủy không chen vào giữa lúc đọc đơn và đọc thanh toán.
        Order order=orders.findByIdForUpdate(c,orderId);
        if(order==null||order.customerId()!=customer)throw new NotFoundException("Không tìm thấy đơn hàng");
        return new Receipt(order,orderItems.findByOrder(c,orderId),new PaymentDAO().findByOrder(c,orderId,false));
    });}
    private Cart lockCart(Connection c,long customerId)throws SQLException{
        if(customerId<=0||!customers.lockActiveCustomer(c,customerId))throw new ForbiddenException("Tài khoản khách hàng đã bị khóa");
        carts.insert(c,customerId);
        Cart cart=carts.findByCustomerIdForUpdate(c,customerId);
        if(cart==null)throw new SQLException("Không tìm thấy giỏ hàng");
        return cart;
    }
    private Review review(Connection c,long customer,Cart cart,CheckoutRequest req,boolean lock)throws SQLException{
        if(req==null||req.addressId()<=0)throw new ValidationException("Hãy chọn địa chỉ giao hàng");
        Address a=addresses.findById(c,req.addressId(),customer);
        if(a==null)throw new NotFoundException("Không tìm thấy địa chỉ giao hàng");
        String name=AccountValidation.required(req.recipientName(),150,"Tên người nhận");
        String phone=AccountValidation.phone(req.recipientPhone());
        if(phone==null)throw new ValidationException("Cần nhập số điện thoại người nhận");
        String address=AccountValidation.required(java.util.stream.Stream.of(a.getStreet(),a.getWard(),a.getDistrict(),a.getCity()).filter(v->v!=null&&!v.isBlank()).collect(java.util.stream.Collectors.joining(", ")),500,"shipping address");
        Map<Long,Integer> quantities=items.findByCartId(c,cart.getId());
        if(quantities.isEmpty())throw new ValidationException("Giỏ hàng đang trống");
        List<OrderService.CanonicalLine> lines=new ArrayList<>();
        BigDecimal subtotal=BigDecimal.ZERO.setScale(2);
        // DAO returns variant_id order; these catalog locks are SHARE, not stock reservations.
        for(var entry:quantities.entrySet()){
            var line=catalog.current(c,entry.getKey(),entry.getValue(),lock);
            InventoryItem inventory=stock.findByVariant(c,line.variantId());
            if(inventory==null||inventory.available()<line.quantity())throw new ConflictException("Không đủ hàng cho "+line.sku());
            subtotal=subtotal.add(line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())));
            lines.add(line);
        }
        CouponService.money(subtotal,true);
        CouponResult coupon=coupons.evaluate(c,req.couponCode(),subtotal,lock);
        BigDecimal total=Order.calculatePayableAmount(subtotal,coupon.discount(),SHIPPING_FEE);
        CouponService.money(total,true);
        List<OrderService.CanonicalLine> snapshot=List.copyOf(lines);
        if(req.method()==null) throw new ValidationException("Cần chọn phương thức thanh toán");
        if(req.method()==PaymentMethod.VNPAY && (total.signum()<=0 || total.precision()-total.scale()>10
                || total.stripTrailingZeros().scale()>0))
            throw new ValidationException("VNPay chỉ nhận số tiền nguyên dương, tối đa 10 chữ số");
        String hash=hash(req.method(),customer,cart.getId(),cart.getUpdatedAt(),req.addressId(),name,phone,address,snapshot,subtotal,coupon,SHIPPING_FEE,total);
        return new Review(req.addressId(),name,phone,address,snapshot,subtotal,coupon,SHIPPING_FEE,total,hash);
    }
    // Length-delimited fields make a stable, unambiguous review fingerprint. This is a stale-review guard,
    // not authorization or a source of price data. All values are re-read and calculated from the DB.
    private static String hash(Object... values){
        try{
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for(Object value:values)add(digest,value);
            return HexFormat.of().formatHex(digest.digest());
        }catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    private static void add(MessageDigest digest,Object value){
        if(value instanceof List<?> list){
            add(digest,list.size());for(Object item:list)add(digest,item);
        }else if(value instanceof OrderService.CanonicalLine l){
            add(digest,l.variantId());add(digest,l.sku());add(digest,l.productName());add(digest,l.color());
            add(digest,l.size());add(digest,l.unitPrice());add(digest,l.quantity());
        }else if(value instanceof CouponResult coupon){
            add(digest,coupon.couponId());add(digest,coupon.code());add(digest,coupon.discount());
        }else if(value==null){digest.update(ByteBuffer.allocate(4).putInt(-1).array());}
        else{
            byte[] bytes=value.toString().getBytes(StandardCharsets.UTF_8);
            digest.update(ByteBuffer.allocate(4).putInt(bytes.length).array());digest.update(bytes);
        }
    }
}
