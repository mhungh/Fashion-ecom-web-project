
package com.fashionstore.model;

import com.fashionstore.enums.StaffRole;

public class Staff extends User {

    private StaffRole role;

    public Staff() {
    }

    public StaffRole getRole() {
        return role;
    }

    public void setRole(StaffRole role) {
        this.role = role;
    }
}

