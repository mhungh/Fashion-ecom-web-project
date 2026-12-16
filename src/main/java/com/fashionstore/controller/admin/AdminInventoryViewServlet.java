package com.fashionstore.controller.admin;

import com.fashionstore.service.InventoryService;
import com.fashionstore.util.TransactionManager;
import com.fashionstore.dao.InventoryItemDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/admin/inventory/view")
public final class AdminInventoryViewServlet extends HttpServlet {
    private InventoryService inventory;

    @Override
    public void init() throws ServletException {
        inventory = new InventoryService(new InventoryItemDAO(),
                new TransactionManager(AdminApiSupport.dataSource(getServletContext())));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("staffRole", AdminApiSupport.actor(request).role());
        request.setAttribute("stock", inventory.list());
        response.setHeader("Cache-Control", "no-store");
        request.getRequestDispatcher("/WEB-INF/views/admin/inventory.jsp").forward(request, response);
    }
}
