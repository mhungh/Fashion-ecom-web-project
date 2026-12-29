package com.fashionstore.controller.admin;
import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.exception.ForbiddenException;
import com.fashionstore.service.CustomerService;
import com.fashionstore.service.StaffService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

@WebServlet("/api/admin/accounts/view")
public final class AdminAccountsViewServlet extends HttpServlet {
    private static final int PAGE_SIZE = 20;
    private StaffService staffService;
    private CustomerService customerService;

    @Override public void init() throws ServletException {
        var tx = ServletSupport.transactionManager(getServletContext());
        staffService = new StaffService(tx);
        customerService = new CustomerService(tx);
    }

    // Controller lấy dữ liệu rồi forward sang JSP để hiển thị (mô hình MVC).
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse w)throws IOException,ServletException{
        var actor=AdminApiSupport.actor(r);
        int staffPage=page(r,"staffPage"), customerPage=page(r,"customerPage");
        try {
            // Lấy dư một dòng để biết còn trang sau hay không.
            show(r,"staff",staffService.list(actor.userId(),PAGE_SIZE+1,(staffPage-1)*PAGE_SIZE),staffPage);
            show(r,"customer",customerService.list(actor.userId(),PAGE_SIZE+1,(customerPage-1)*PAGE_SIZE),customerPage);
        } catch (SecurityException e) {
            throw new ForbiddenException("Cần quyền quản trị viên");
        }
        r.setAttribute("adminId",actor.userId());r.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(r));
        w.setHeader("Cache-Control","no-store");
        r.getRequestDispatcher("/WEB-INF/views/admin/accounts.jsp").forward(r,w);
    }

    private static void show(HttpServletRequest r,String name,List<?> rows,int page){
        r.setAttribute(name+"List",rows.subList(0,Math.min(rows.size(),PAGE_SIZE)));
        r.setAttribute(name+"Page",page);
        r.setAttribute(name+"HasNext",rows.size()>PAGE_SIZE);
    }

    private static int page(HttpServletRequest r,String name){
        String value=r.getParameter(name);
        // Giá trị thiếu hoặc sai thì về trang đầu.
        return value!=null&&value.matches("[1-9][0-9]{0,4}")?Integer.parseInt(value):1;
    }
}
