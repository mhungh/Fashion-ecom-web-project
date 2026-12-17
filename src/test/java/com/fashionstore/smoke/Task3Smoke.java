package com.fashionstore.smoke;

import com.fashionstore.exception.ValidationException;
import com.fashionstore.service.CatalogValidation;
import java.math.BigDecimal;

public final class Task3Smoke {
    public static void main(String[] args){run();System.out.println("PASS: catalog validation (price, SKU, image URL, text, pagination)");}
    public static void run(){
        check(CatalogValidation.price(new BigDecimal("199000")).equals(new BigDecimal("199000.00")));
        check(CatalogValidation.price(new BigDecimal("0E+100000")).equals(new BigDecimal("0.00")));
        invalid(()->CatalogValidation.price(new BigDecimal("-1")));
        invalid(()->CatalogValidation.price(new BigDecimal("1.001")));
        invalid(()->CatalogValidation.price(new BigDecimal("1E+100000")));
        invalid(()->CatalogValidation.price(new BigDecimal("100000000000000000.00")));
        check(CatalogValidation.sku(" SKU-1.abc ").equals("SKU-1.abc"));
        invalid(()->CatalogValidation.sku(" "));
        invalid(()->CatalogValidation.sku("SKU/1"));
        check(CatalogValidation.imageUrl("https://example.invalid/image.jpg").startsWith("https://"));
        for(String url:new String[]{"javascript:alert(1)","http://example.invalid/a","https://alice:secret@example.invalid/a","//example.invalid/a","https://example.invalid/a#fragment","data:image/svg+xml,test"}){
            invalid(()->CatalogValidation.imageUrl(url));
        }
        check(CatalogValidation.offset(3,12)==24);
        invalid(()->CatalogValidation.offset(0,12));invalid(()->CatalogValidation.offset(10001,12));
        invalid(()->CatalogValidation.offset(1,101));
        invalid(()->CatalogValidation.id(0));invalid(()->CatalogValidation.sort(-1));
        invalid(()->CatalogValidation.required("   ",150,"category"));
        invalid(()->CatalogValidation.optional("too long",2,"description"));
    }
    private static void check(boolean passed){if(!passed)throw new AssertionError("Failed catalog validation smoke");}
    private static void invalid(Runnable test){try{test.run();}catch(ValidationException expected){return;}throw new AssertionError("Expected validation error");}
}
