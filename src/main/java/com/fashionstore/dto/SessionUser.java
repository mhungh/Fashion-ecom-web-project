package com.fashionstore.dto;

import com.fashionstore.enums.StaffRole;
import java.io.Serializable;

public record SessionUser(long userId,long staffId,StaffRole role,long authVersion) implements Serializable {
    public static final String SESSION_KEY="sessionUser";
    public static final String CSRF_KEY="csrfToken";
    public SessionUser {
        if(userId<=0||staffId<=0||role==null||authVersion<0)throw new IllegalArgumentException("Invalid authenticated staff identity");
    }
    // Existing tests/legacy callers compile; version zero never matches an account migrated to V006.
    public SessionUser(long userId,long staffId,StaffRole role){this(userId,staffId,role,0);}
}
