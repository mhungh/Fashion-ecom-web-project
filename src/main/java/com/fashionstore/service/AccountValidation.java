package com.fashionstore.service;

public final class AccountValidation {
    private AccountValidation(){}
    public static String required(String input,int max,String field){
        String clean=optional(input,max,field);
        if(clean==null)throw new IllegalArgumentException(field+" không hợp lệ");
        return clean;
    }
    public static String optional(String input,int max,String field){
        if(input==null)return null;
        String clean=input.strip();
        if(clean.length()>max || clean.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException(field+" không hợp lệ");
        return clean.isBlank()?null:clean;
    }
    public static String phone(String input){
        String clean=optional(input,30,"Số điện thoại");
        if(clean==null)return null;
        if(!clean.matches("\\+?[0-9][0-9 ().-]*"))throw new IllegalArgumentException("Số điện thoại không hợp lệ");
        long digits=clean.chars().filter(ch->ch>='0'&&ch<='9').count();
        if(digits<7||digits>15)throw new IllegalArgumentException("Số điện thoại không hợp lệ");
        return clean;
    }
}
