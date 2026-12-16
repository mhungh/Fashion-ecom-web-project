
package com.fashionstore.dto;

import java.io.Serializable;

public record CustomerSession(long customerId, String email, String fullName) implements Serializable {

    public static final String SESSION_KEY = "customerSession";

    public CustomerSession {
        if (customerId <= 0 || email == null || fullName == null) {
            throw new IllegalArgumentException("Invalid customer session");
        }
    }
}
