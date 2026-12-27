package com.fashionstore.controller.customer;

import com.fashionstore.controller.ServletSupport;
import com.fashionstore.controller.auth.AuthServletSupport;
import com.fashionstore.model.Cart;
import com.fashionstore.model.CartItem;
import com.fashionstore.service.CartService;
import com.fashionstore.util.TransactionManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/customer/cart")
public class CartServlet extends HttpServlet {

    public static final String CATALOG_ACCESS_KEY = "catalogAccess";
    private TransactionManager transactionManager;

    @Override
    public void init() throws ServletException {
        transactionManager = ServletSupport.transactionManager(getServletContext());
    }

    private CartService getCartService() {
        Object value = getServletContext().getAttribute(CATALOG_ACCESS_KEY);

        if (value instanceof CartService.CatalogAccess catalogAccess) {
            return new CartService(transactionManager, catalogAccess);
        }

        return null;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        response.setHeader("Cache-Control", "no-store");
        long customerId = AuthServletSupport.getCustomerId(request);

        if (customerId == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        CartService cartService = getCartService();

        if (cartService == null) {
            ServletSupport.text(response, 503, "Catalog integration is not available");
            return;
        }

        try {
            Cart cart = cartService.getCart(customerId);
            if (!AuthServletSupport.textMode(request)) {
                render(request,response,cart,200,null);
                return;
            }
            StringBuilder result = new StringBuilder();

            for (CartItem item : cart.getItems()) {
                result.append(item.getProduct().getVariantName())
                        .append(item.getProduct().isActive() ? "" : " [Unavailable]")
                        .append(" | Quantity: ").append(item.getQuantity())
                        .append(" | Total: ").append(item.getLineTotal())
                        .append("\n");
            }

            result.append("Subtotal: ").append(cart.calculateSubtotal());
            ServletSupport.text(response, 200, result.toString());
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        long customerId = AuthServletSupport.getCustomerId(request);

        if (customerId == 0) {
            ServletSupport.text(response, 401, "Authentication required");
            return;
        }

        if (!AuthServletSupport.validCsrf(request)) {
            ServletSupport.text(response, 403, "Invalid CSRF token");
            return;
        }

        CartService cartService = getCartService();

        if (cartService == null) {
            ServletSupport.text(response, 503, "Catalog integration is not available");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("clear".equals(action)) {
                cartService.clearCart(customerId);
            } else {
                long variantId = ServletSupport.positiveLong(request, "variantId");

                if ("add".equals(action)) {
                    int quantity = Integer.parseInt(request.getParameter("quantity"));
                    cartService.addItem(customerId, variantId, quantity);
                } else if ("update".equals(action)) {
                    int quantity = Integer.parseInt(request.getParameter("quantity"));
                    cartService.updateQuantity(customerId, variantId, quantity);
                } else if ("remove".equals(action)) {
                    cartService.removeItem(customerId, variantId);
                } else {
                    throw new IllegalArgumentException("Thao tác không hợp lệ");
                }
            }

            if (AuthServletSupport.htmlForm(request)) ServletSupport.redirect(request,response,"/customer/cart?saved=1");
            else ServletSupport.text(response, 200, "Cart operation successful");
        } catch (NumberFormatException e) {
            if (AuthServletSupport.htmlForm(request)) render(request,response,cartService.getCart(customerId),400,"Số lượng không hợp lệ");
            else ServletSupport.text(response, 400, "Số lượng không hợp lệ");
        } catch (IllegalArgumentException e) {
            if (AuthServletSupport.htmlForm(request)) render(request,response,cartService.getCart(customerId),400,e.getMessage());
            else ServletSupport.text(response, 400, e.getMessage());
        }
    }

    private void render(HttpServletRequest request,HttpServletResponse response,Cart cart,int status,String error)
            throws IOException,ServletException {
        response.setStatus(status);
        request.setAttribute("cart",cart);
        request.setAttribute("subtotal",cart.calculateSubtotal());
        request.setAttribute("csrfToken",AuthServletSupport.getCsrfToken(request));
        request.setAttribute("error",error);
        request.setAttribute("canCheckout",!cart.getItems().isEmpty() && cart.getItems().stream()
            .allMatch(i->i.getProduct().isActive()&&i.getAvailableQuantity()>=i.getQuantity()));
        if ("1".equals(request.getParameter("saved"))) request.setAttribute("notice","Đã cập nhật giỏ hàng.");
        request.getRequestDispatcher("/WEB-INF/views/customer/cart.jsp").forward(request,response);
    }
}

