// Gói dto truyền dữ liệu giữa các thành phần.
package com.fashionstore.dto;

// Sử dụng các lớp nội bộ của cửa hàng.
import com.fashionstore.enums.StaffRole;
import java.io.Serializable;

// Lưu ID tài khoản, ID nhân viên, vai trò và phiên bản đăng nhập trong phiên HTTP.
public record SessionUser(long userId,long staffId,StaffRole role,long authVersion) implements Serializable {
    // Tên khóa để filter và servlet cùng lấy đúng danh tính nhân viên.
    public static final String SESSION_KEY="sessionUser";
    // Khóa lưu mã xác minh yêu cầu thay đổi dữ liệu.
    public static final String CSRF_KEY="csrfToken";
    // Constructor rút gọn của record kiểm tra dữ liệu trước khi gán trường.
    public SessionUser {
        // Hai ID phải dương, phải có vai trò và phiên bản không âm.
        if(userId<=0||staffId<=0||role==null||authVersion<0)throw new IllegalArgumentException("Invalid authenticated staff identity");
    }
    // Existing tests/legacy callers compile; version zero never matches an account migrated to V006.
    // Hỗ trợ lời gọi cũ bằng phiên bản 0. Tài khoản đã nâng cấp cần đăng nhập lại.
    public SessionUser(long userId,long staffId,StaffRole role){this(userId,staffId,role,0);}
}
