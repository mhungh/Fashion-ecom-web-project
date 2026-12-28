package com.fashionstore.service;
import com.fashionstore.dao.CouponDAO;
import com.fashionstore.dto.CouponResult;
import com.fashionstore.enums.CouponType;
import com.fashionstore.exception.*;
import com.fashionstore.model.Coupon;
import com.fashionstore.util.TransactionManager;
import java.math.*;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.*;
public final class CouponService {
    private final CouponDAO dao=new CouponDAO();
    private final TransactionManager tx;
    public CouponService(TransactionManager tx){this.tx=tx;}
    public record Entry(Coupon coupon,long used){
        public Coupon getCoupon() { return coupon; }
        public long getUsed() { return used; }

        public String getStatusLabel() {
            OffsetDateTime now = OffsetDateTime.now();
            if (!coupon.active()) return "Đang tắt";
            if (now.isBefore(coupon.startsAt())) return "Chưa bắt đầu";
            if (!now.isBefore(coupon.endsAt())) return "Hết hạn";
            if (coupon.usageLimit() != null && used >= coupon.usageLimit()) return "Hết lượt";
            return "Đang bật";
        }
    }
    public List<Entry> list(){return tx.inTransaction(c->{
        List<Entry> result=new ArrayList<>();for(Coupon coupon:dao.list(c))result.add(new Entry(coupon,dao.usage(c,coupon.id())));return result;
    });}
    public long save(Coupon input){
        Coupon coupon=validate(input);
        return tx.inTransaction(c->{
            try {
                if(coupon.id()==0)return dao.insert(c,coupon);
                Coupon previous=dao.find(c,coupon.id(),true);
                if(previous==null)throw new NotFoundException("Không tìm thấy mã giảm giá");
                long used=dao.usage(c,coupon.id());
                if(used>0 && !previous.code().equals(coupon.code()))throw new ConflictException("Mã đã được dùng nên không đổi tên được");
                if(coupon.usageLimit()!=null && coupon.usageLimit()<used)throw new ValidationException("Giới hạn lượt thấp hơn số lượt đã dùng");
                dao.update(c,coupon);return coupon.id();
            }catch(SQLException e){if("23505".equals(e.getSQLState()))throw new ConflictException("Mã giảm giá đã tồn tại");throw e;}
        });
    }
    public CouponResult evaluate(Connection c,String code,BigDecimal subtotal,boolean lock)throws SQLException{
        String normalized=normalize(code);
        if(normalized.isEmpty())return new CouponResult(null,"",BigDecimal.ZERO.setScale(2));
        Coupon coupon=dao.findByCode(c,normalized,lock);
        if(coupon==null)throw new ValidationException("Không tìm thấy mã giảm giá");
        return new CouponResult(coupon.id(),coupon.code(),discount(coupon,subtotal,dao.usage(c,coupon.id()),OffsetDateTime.now()));
    }
    public void link(Connection c,long orderId,CouponResult coupon)throws SQLException{
        if(coupon.couponId()!=null)dao.link(c,orderId,coupon.couponId());
    }
    public static BigDecimal discount(Coupon coupon,BigDecimal subtotal,long used,OffsetDateTime now){
        if(!coupon.active() || now.isBefore(coupon.startsAt()) || !now.isBefore(coupon.endsAt()))
            throw new ValidationException("Mã giảm giá đang tắt hoặc ngoài thời gian áp dụng");
        if(coupon.usageLimit()!=null && used>=coupon.usageLimit())throw new ConflictException("Mã giảm giá đã hết lượt dùng");
        if(subtotal.compareTo(coupon.minOrderAmount())<0)throw new ValidationException("Đơn chưa đạt giá trị tối thiểu của mã");
        BigDecimal discount=coupon.type()==CouponType.PERCENTAGE?subtotal.multiply(coupon.value()).movePointLeft(2):coupon.value();
        if(coupon.maxDiscount()!=null)discount=discount.min(coupon.maxDiscount());
        return discount.min(subtotal).setScale(2,RoundingMode.HALF_UP);
    }
    public static String normalize(String input){
        String code=input==null?"":input.strip().toUpperCase(Locale.ROOT);
        if(!code.isEmpty()&&!code.matches("[A-Z0-9][A-Z0-9_-]{0,49}"))throw new ValidationException("Mã giảm giá không hợp lệ");
        return code;
    }
    private static Coupon validate(Coupon x){
        if(x==null||x.id()<0||x.type()==null||normalize(x.code()).isEmpty())throw new ValidationException("Thông tin mã giảm giá không hợp lệ");
        money(x.value(),false);money(x.minOrderAmount(),true);if(x.maxDiscount()!=null)money(x.maxDiscount(),false);
        if(x.type()==CouponType.PERCENTAGE&&x.value().compareTo(BigDecimal.valueOf(100))>0)throw new ValidationException("Mức giảm phần trăm không được quá 100");
        if(x.startsAt()==null||x.endsAt()==null||!x.endsAt().isAfter(x.startsAt())||x.usageLimit()!=null&&x.usageLimit()<=0)
            throw new ValidationException("Thời gian kết thúc phải sau lúc bắt đầu, giới hạn lượt phải lớn hơn 0");
        return new Coupon(x.id(),normalize(x.code()),x.type(),x.value(),x.minOrderAmount(),x.maxDiscount(),x.startsAt(),x.endsAt(),x.usageLimit(),x.active());
    }
    static void money(BigDecimal n,boolean zeroAllowed){
        if(n==null||n.signum()<0||!zeroAllowed&&n.signum()==0||n.scale()>2||n.precision()-n.scale()>17)
            throw new ValidationException("Số tiền không hợp lệ");
    }
}
