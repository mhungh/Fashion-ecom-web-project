package com.fashionstore.dto;

import com.fashionstore.enums.StaffRole;
import java.io.Serializable;

/**
 * Contract populated only by the eventual trusted login module. This module
 * never constructs it from request headers or parameters.
 */
public record SessionUser(long userId, long staffId, StaffRole role) implements Serializable {
    public static final String SESSION_KEY = "sessionUser";
    public static final String CSRF_KEY = "csrfToken";

    public SessionUser {
        if (userId <= 0 || staffId <= 0 || role == null) {
            throw new IllegalArgumentException("Invalid authenticated staff identity");
        }
    }
}
