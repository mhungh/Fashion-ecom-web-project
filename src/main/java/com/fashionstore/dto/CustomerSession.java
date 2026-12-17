package com.fashionstore.dto;
import java.io.Serializable;

public record CustomerSession(long customerId,String email,String fullName,long authVersion) implements Serializable {
    public static final String SESSION_KEY="customerSession";
    public CustomerSession {
        if(customerId<=0||email==null||fullName==null||authVersion<0)throw new IllegalArgumentException("Invalid customer session");
    }
    public CustomerSession(long customerId,String email,String fullName){this(customerId,email,fullName,0);}
}
