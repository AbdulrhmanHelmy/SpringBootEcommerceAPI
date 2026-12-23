package com.helmy.ecommerce.cart;

import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.catalog.ProductService;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.util.ArrayList;

@Service
public class CartService {
    private final CartRepository carts;
    private final ProductService products;
    private final UserService users;

    public CartService(CartRepository carts, ProductService products, UserService users) {
        this.carts = carts;
        this.products = products;
        this.users = users;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Cart getOrCreateCart(User user) {
        User locked = users.lockUser(user.getId());
        Cart cart = carts.findByUser(locked);
        if (cart == null) {
            cart = new Cart();
            cart.setCartItemList(new ArrayList<>());
            cart.setUser(locked);
            return carts.save(cart);
        }
        return cart;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CartResponse get() {
        return CartResponse.from(getOrCreateCart(users.getCurrentUser()));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CartResponse add(Long productId, int quantity) {
        Cart cart = getOrCreateCart(users.getCurrentUser());
        Product product = products.lockProduct(productId);
        cart.addItem(product, quantity);
        return CartResponse.from(carts.saveAndFlush(cart));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CartResponse remove(Long productId) {
        Cart cart = getOrCreateCart(users.getCurrentUser());
        cart.removeItem(products.lockProduct(productId));
        return CartResponse.from(carts.saveAndFlush(cart));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CartResponse update(Long productId, int quantity) {
        Cart cart = getOrCreateCart(users.getCurrentUser());
        cart.updateQuantity(products.lockProduct(productId), quantity);
        return CartResponse.from(carts.saveAndFlush(cart));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Cart deleteAllProducts(User user) {
        Cart cart = getOrCreateCart(user);
        cart.deleteAll();
        return carts.save(cart);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CartResponse clear() {
        return CartResponse.from(deleteAllProducts(users.getCurrentUser()));
    }
}
