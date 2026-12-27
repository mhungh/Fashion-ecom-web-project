package com.fashionstore.controller;

import com.fashionstore.exception.ValidationException;
import jakarta.servlet.http.HttpServletRequest;

public final class CatalogHttp {
    private CatalogHttp(){}
    public static Long optionalId(HttpServletRequest r,String key){
        String raw=r.getParameter(key);
        if(raw==null||raw.isBlank())return null;
        return ServletSupport.positiveLong(r,key);
    }
    public static int integer(HttpServletRequest r,String key,int fallback){
        String raw=r.getParameter(key);
        if(raw==null||raw.isBlank())return fallback;
        try{return Integer.parseInt(raw);}catch(NumberFormatException e){throw new ValidationException(key+" không hợp lệ");}
    }
    public static boolean required(Boolean value,String name){
        if(value==null)throw new ValidationException(name+" là bắt buộc");
        return value;
    }
    public static <T> T body(T body){
        if(body==null)throw new ValidationException("Thiếu dữ liệu gửi lên");
        return body;
    }
}
