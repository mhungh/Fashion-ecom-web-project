package com.fashionstore.service;
import com.fashionstore.dto.*;
import com.fashionstore.model.*;

public final class SessionSecurity {
    private SessionSecurity(){}
    public static boolean current(CustomerSession session,Customer db) {
        return session!=null&&db!=null&&db.isActive()&&session.customerId()==db.getId()
                &&session.authVersion()>0&&session.authVersion()==db.getAuthVersion();
    }
    public static boolean current(SessionUser session,Staff db) {
        return session!=null&&db!=null&&db.isActive()&&session.userId()==db.getId()&&session.staffId()==db.getId()
                &&session.role()==db.getRole()&&session.authVersion()>0&&session.authVersion()==db.getAuthVersion();
    }
}
