package com.fashionstore.service;

import com.fashionstore.exception.ValidationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;

public final class CatalogValidation {
    private CatalogValidation(){}
    public static long id(long id) { if(id<=0) throw new ValidationException("ID must be positive"); return id; }
    public static String required(String value,int max,String field) {
        String clean=value==null?"":value.strip();
        if(clean.isEmpty()||clean.length()>max||clean.indexOf('\0')>=0) throw new ValidationException("Invalid "+field);
        return clean;
    }
    public static String optional(String value,int max,String field) {
        String clean=value==null?"":value.strip();
        if(clean.length()>max||clean.indexOf('\0')>=0) throw new ValidationException("Invalid "+field);
        return clean;
    }
    public static BigDecimal price(BigDecimal value) {
        if(value==null||value.signum()<0) throw new ValidationException("Invalid price");
        if(value.signum()==0) return BigDecimal.ZERO.setScale(2);
        try {
            // Test significant digits before scaling, preventing huge exponent allocations.
            if(value.signum()!=0 && ((long)value.precision()-value.scale()>17L || value.stripTrailingZeros().scale()>2))
                throw new ArithmeticException();
            BigDecimal normalized=value.setScale(2,RoundingMode.UNNECESSARY);
            if(normalized.precision()>19)throw new ArithmeticException();
            return normalized;
        } catch(ArithmeticException e){throw new ValidationException("Price must fit NUMERIC(19,2)");}
    }
    public static String sku(String value) {
        String clean=required(value,100,"SKU");
        if(!clean.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,99}")) throw new ValidationException("Invalid SKU format");
        return clean;
    }
    public static String imageUrl(String raw) {
        String value=required(raw,2048,"image URL");
        try {
            URI uri=URI.create(value);
            if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null
                || uri.getUserInfo()!=null || uri.getFragment()!=null || uri.getPort()==0 || uri.getPort()>65535)
                throw new IllegalArgumentException();
            String ascii=uri.toASCIIString();
            if(ascii.length()>2048)throw new IllegalArgumentException();
            return ascii;
        } catch(IllegalArgumentException e){throw new ValidationException("Use a valid HTTPS image URL without credentials");}
    }
    public static int sort(int sort) { if(sort<0)throw new ValidationException("sortOrder must be nonnegative");return sort; }
    public static int offset(int page,int size) {
        if(page<1||page>10000||size<1||size>100)throw new ValidationException("Invalid pagination");
        return (page-1)*size;
    }
}
