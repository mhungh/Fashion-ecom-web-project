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
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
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
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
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
                    throw new IllegalArgumentException("Invalid action");
                }
            }

            ServletSupport.text(response, 200, "Cart operation successful");
        } catch (NumberFormatException e) {
            ServletSupport.text(response, 400, "Invalid quantity");
        } catch (IllegalArgumentException e) {
            ServletSupport.text(response, 400, e.getMessage());
        }
    }
}

