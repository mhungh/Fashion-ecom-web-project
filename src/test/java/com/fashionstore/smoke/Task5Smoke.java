package com.fashionstore.smoke;
import com.fashionstore.enums.CouponType;
import com.fashionstore.exception.*;
import com.fashionstore.model.Coupon;
import com.fashionstore.service.CouponService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
public final class Task5Smoke {
    private static final OffsetDateTime NOW=OffsetDateTime.parse("2026-12-17T00:00:00Z");
    private static BigDecimal n(String value){return new BigDecimal(value);}
    private static Coupon coupon(CouponType type,String value,String minimum,String max,Integer limit,boolean active){
        return new Coupon(1,"XMAS",type,n(value),n(minimum),max==null?null:n(max),NOW.minusDays(1),NOW.plusDays(1),limit,active);
    }
    private static void check(String expected,BigDecimal actual){if(!n(expected).equals(actual))throw new AssertionError(expected+" != "+actual);}
    private static void expect(Class<? extends RuntimeException> type,Runnable run){
        try{run.run();}catch(RuntimeException e){if(type.isInstance(e))return;throw e;}
        throw new AssertionError("Expected "+type.getName());
    }
    public static void run(){
        Coupon percent=coupon(CouponType.PERCENTAGE,"15.00","100.00","25.00",2,true);
        check("15.00",CouponService.discount(percent,n("100.00"),0,NOW));
        check("25.00",CouponService.discount(percent,n("500.00"),1,NOW));
        expect(ConflictException.class,()->CouponService.discount(percent,n("100.00"),2,NOW));
        expect(ValidationException.class,()->CouponService.discount(percent,n("99.99"),0,NOW));
        expect(ValidationException.class,()->CouponService.discount(percent,n("100.00"),0,NOW.plusDays(1)));
        expect(ValidationException.class,()->CouponService.discount(percent,n("100.00"),0,NOW.minusDays(2)));
        expect(ValidationException.class,()->CouponService.discount(coupon(CouponType.PERCENTAGE,"5","0",null,null,false),n("100"),0,NOW));
        check("10.00",CouponService.discount(coupon(CouponType.FIXED_AMOUNT,"50","0",null,null,true),n("10.00"),0,NOW));
        check("0.34",CouponService.discount(coupon(CouponType.PERCENTAGE,"33.50","0",null,null,true),n("1.00"),0,NOW));
        if(!"XMAS-10".equals(CouponService.normalize(" xmas-10 ")))throw new AssertionError("Normalization");
        expect(ValidationException.class,()->CouponService.normalize("bad code"));
        expect(ValidationException.class,()->CouponService.normalize("A".repeat(51)));
    }
    public static void main(String[] args){run();System.out.println("Task5 smoke OK: coupon normalization, discount precision, validity, min/max and usage limit");}
}
