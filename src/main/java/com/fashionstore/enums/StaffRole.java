// Gói enums giới hạn giá trị trạng thái và vai trò.
package com.fashionstore.enums;

// Nhóm quyền nhân viên được AuthorizationFilter kiểm tra theo đường dẫn.
public enum StaffRole {
    // Lần lượt là quản trị viên, nhân viên bán hàng và nhân viên kho.
    ADMIN, SALES_STAFF, INVENTORY_STAFF
}
