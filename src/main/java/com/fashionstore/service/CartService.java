
package com.fashionstore.service;

import com.fashionstore.dao.CartDAO;
import com.fashionstore.dao.CartItemDAO;
import com.fashionstore.dao.CustomerDAO;
import com.fashionstore.model.Cart;
import com.fashionstore.model.CartItem;
import com.fashionstore.model.ProductVariant;
import com.fashionstore.util.TransactionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CartService {

    public interface CatalogAccess {
        ProductVariant findById(Connection c, long variantId) throws SQLException;
        int availableQuantity(Connection c, long variantId) throws SQLException;
    }

    private final TransactionManager transactionManager;
    private final CatalogAccess catalogAccess;
    private final CartDAO cartDAO = new CartDAO();
    private final CartItemDAO cartItemDAO = new CartItemDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();

    public CartService(TransactionManager transactionManager, CatalogAccess catalogAccess) {
        this.transactionManager = transactionManager;
        this.catalogAccess = catalogAccess;
    }

    public Cart getCart(long customerId) {
        return transactionManager.inTransaction(c -> {
            Cart cart = getOrCreateCart(c, customerId);
            Map<Long, Integer> quantities = cartItemDAO.findByCartId(c, cart.getId());

            List<CartItem> items = new ArrayList<>();

            for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
                ProductVariant product = catalogAccess.findById(c, entry.getKey());

                if (product == null) {
                    throw new IllegalStateException("Giỏ có sản phẩm không còn bán");
                }

                CartItem item = new CartItem();
                item.setProduct(product);
                item.setQuantity(entry.getValue());
                item.setAvailableQuantity(catalogAccess.availableQuantity(c,entry.getKey()));
                items.add(item);
            }

            cart.setItems(items);
            return cart;
        });
    }

    public void addItem(long customerId, long variantId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng không hợp lệ");
        }

        transactionManager.inTransaction(c -> {
            Cart cart = getOrCreateCart(c, customerId);
            int currentQuantity = cartItemDAO.findQuantity(c, cart.getId(), variantId);
            long totalQuantity = (long) currentQuantity + quantity;

            validateProduct(c, variantId, totalQuantity);

            cartItemDAO.addItem(c, cart.getId(), variantId, quantity);
            touchCart(c, cart.getId());

            return null;
        });
    }

    public void updateQuantity(long customerId, long variantId, int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Số lượng không hợp lệ");
        }

        if (quantity == 0) {
            removeItem(customerId, variantId);
            return;
        }

        transactionManager.inTransaction(c -> {
            Cart cart = getOrCreateCart(c, customerId);
            validateProduct(c, variantId, quantity);

            if (!cartItemDAO.updateQuantity(c, cart.getId(), variantId, quantity)) {
                throw new IllegalArgumentException("Không tìm thấy sản phẩm trong giỏ");
            }

            touchCart(c, cart.getId());
            return null;
        });
    }

    public void removeItem(long customerId, long variantId) {
        transactionManager.inTransaction(c -> {
            Cart cart = getOrCreateCart(c, customerId);

            if (cartItemDAO.delete(c, cart.getId(), variantId)) {
                touchCart(c, cart.getId());
            }

            return null;
        });
    }

    public void clearCart(long customerId) {
        transactionManager.inTransaction(c -> {
            Cart cart = getOrCreateCart(c, customerId);

            cartItemDAO.clearCart(c, cart.getId());
            touchCart(c, cart.getId());

            return null;
        });
    }

    private Cart getOrCreateCart(Connection c, long customerId) throws SQLException {
        if (!customerDAO.lockActiveCustomer(c, customerId)) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng hoặc tài khoản đã khóa");
        }

        cartDAO.insert(c, customerId);
        Cart cart = cartDAO.findByCustomerIdForUpdate(c, customerId);

        if (cart == null) {
            throw new IllegalStateException("Cannot load cart");
        }

        return cart;
    }

    private void validateProduct(Connection c, long variantId, long quantity) throws SQLException {
        ProductVariant product = catalogAccess.findById(c, variantId);

        if (product == null || !product.isActive()) {
            throw new IllegalArgumentException("Sản phẩm không còn bán");
        }

        int available = catalogAccess.availableQuantity(c, variantId);

        if (quantity <= 0 || quantity > available) {
            throw new IllegalArgumentException("Không đủ hàng");
        }
    }

    private void touchCart(Connection c, long cartId) throws SQLException {
        if (!cartDAO.updateTimestamp(c, cartId)) {
            throw new IllegalStateException("Cannot update cart");
        }
    }
}
