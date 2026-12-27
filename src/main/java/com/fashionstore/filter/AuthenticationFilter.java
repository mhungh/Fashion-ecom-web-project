// Gói filter kiểm tra yêu cầu trước khi gọi servlet.
package com.fashionstore.filter;

// Sử dụng các lớp nội bộ của cửa hàng, API Servlet của Tomcat.
import com.fashionstore.dto.*;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.dao.*;
import com.fashionstore.service.SessionSecurity;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

// Xác minh phiên còn hiệu lực trước khi yêu cầu tới servlet.
public final class AuthenticationFilter implements Filter {
    // Dùng giao dịch để kiểm tra tài khoản hiện tại trong DB.
    private TransactionManager transactions;
    // Đọc tài khoản nhân viên.
    private final StaffDAO staffDAO=new StaffDAO();
    // Đọc tài khoản khách hàng.
    private final CustomerDAO customerDAO=new CustomerDAO();

    // Tomcat khởi tạo filter trước khi xử lý yêu cầu.
    @Override public void init(FilterConfig config)throws ServletException{
        // Lấy đối tượng đã được AppContextListener đăng ký.
        transactions=ServletSupport.transactionManager(config.getServletContext());
    }

    // Mỗi yêu cầu khớp đường dẫn trong web.xml sẽ đi qua đây.
    @Override public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain)throws IOException,ServletException{
        // Ép kiểu để đọc phiên, phương thức và đường dẫn HTTP.
        HttpServletRequest r=(HttpServletRequest)request;
        // Dùng kiểu HTTP để đặt header và mã phản hồi.
        HttpServletResponse w=(HttpServletResponse)response;
        // Tránh lưu trang chứa dữ liệu cá nhân trong bộ nhớ đệm.
        w.setHeader("Cache-Control","no-store");
        // Đọc đường dẫn servlet, không gồm tên ứng dụng.
        String path=r.getServletPath();
        // Xác định khu vực yêu cầu tài khoản nhân viên hay khách.
        boolean admin=path.startsWith("/api/admin/"), customerPath=path.startsWith("/customer/");
        // Đọc thông tin khách trong phiên nếu có.
        CustomerSession customer=AuthServletSupport.customer(r);
        // Đọc thông tin nhân viên trong phiên nếu có.
        SessionUser staff=AuthServletSupport.staff(r);

        // Biến này cho biết phiên còn khớp với tài khoản trong DB hay không.
        boolean current;
        // Ưu tiên kiểm tra phiên nhân viên khi có.
        if(staff!=null){
            // So danh tính và phiên bản đăng nhập với dữ liệu nhân viên mới nhất.
            current=transactions.inTransaction(c->SessionSecurity.current(staff,staffDAO.findById(c,staff.userId())));
        // Nếu không có nhân viên thì kiểm tra khách hàng.
        }else if(customer!=null){
            // Tra khách theo ID và kiểm tra hiệu lực phiên.
            current=transactions.inTransaction(c->SessionSecurity.current(customer,customerDAO.findById(c,customer.customerId())));
        // Không có danh tính nào thì coi như chưa đăng nhập.
        }else current=false;
        // Xử lý cả phiên hết hạn và tài khoản bị thu hồi quyền.
        if(!current){
            // false tránh tạo phiên mới chỉ để hủy.
            HttpSession session=r.getSession(false);
            // Vô hiệu hóa phiên cũ nếu còn tồn tại.
            if(session!=null)session.invalidate();
            // Chỉ cân nhắc chuyển hướng cho GET không yêu cầu văn bản thuần.
            boolean view="GET".equals(r.getMethod()) && !AuthServletSupport.textMode(r)
                // Phân biệt các trang HTML với những API trả JSON.
                && (customerPath || path.equals("/auth/change-password") || path.endsWith("/view") || path.equals("/api/admin/home") || path.equals("/api/admin/coupons") || path.equals("/api/admin/payments"));
            // Cho trình duyệt quay lại trang đăng nhập và dừng xử lý.
            if(view){ServletSupport.redirect(r,w,"/auth/login");return;}
            // Các trường hợp còn lại trả HTTP 401.
            reject(w,401,"Authentication required");return;
        }
        // Đã đăng nhập nhưng dùng sai loại tài khoản cho khu vực này.
        if((admin&&staff==null)||(customerPath&&customer==null)){
            // Trả 403 và chặn truy cập servlet.
            reject(w,403,"Insufficient permission");return;
        }
        // Đưa nhân viên đã xác minh vào request cho bước phân quyền.
        if(staff!=null)r.setAttribute(SessionUser.SESSION_KEY,staff);
        // Đưa khách đã xác minh vào request cho các chức năng cá nhân.
        if(customer!=null)r.setAttribute(CustomerSession.SESSION_KEY,customer);
        // Cung cấp thông tin cần thiết để JSP dựng thanh điều hướng.
        AuthServletSupport.navigation(r);
        // Chỉ chuyển tiếp sau khi xác thực thành công.
        chain.doFilter(request,response);
    }
    // Dùng chung cách trả lỗi xác thực cho API.
    private void reject(HttpServletResponse out,int status,String message)throws IOException{
        // Đặt mã lỗi và kiểu JSON dùng UTF-8.
        out.setStatus(status);out.setContentType("application/json;charset=UTF-8");
        // Ghi thông báo cố định do các nhánh trên cung cấp.
        out.getWriter().write("{\"error\":\""+message+"\"}");
    }
}
