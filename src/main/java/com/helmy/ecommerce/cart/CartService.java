package com.helmy.ecommerce.cart;

import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.catalog.ProductService;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    @Transactional
    public Cart getOrCreateCart(User user) {
        Cart cart = carts.findByUser(user);
        if (cart == null) {
            cart = new Cart();
            cart.setCartItemList(new ArrayList<>());
            cart.setUser(user);
            return carts.save(cart);
        }
        return cart;
    }

    @Transactional
    public CartResponse get() {
        return CartResponse.from(getOrCreateCart(users.getCurrentUser()));
    }

    @Transactional
    public CartResponse add(Long productId, int quantity) {
        Cart cart = getOrCreateCart(users.getCurrentUser());
        Product product = products.getProductById(productId);
        cart.addItem(product, quantity);
        return CartResponse.from(carts.saveAndFlush(cart));
    }

    @Transactional
    public CartResponse remove(Long productId) {
        Cart cart = getOrCreateCart(users.getCurrentUser());
        cart.removeItem(products.getProductById(productId));
        return CartResponse.from(carts.saveAndFlush(cart));
    }

    @Transactional
    public CartResponse update(Long productId, int quantity) {
        Cart cart = getOrCreateCart(users.getCurrentUser());
        cart.updateQuantity(products.getProductById(productId), quantity);
        return CartResponse.from(carts.saveAndFlush(cart));
    }

    @Transactional
    public Cart deleteAllProducts(User user) {
        Cart cart = getOrCreateCart(user);
        cart.deleteAll();
        return carts.save(cart);
    }

    @Transactional
    public CartResponse clear() {
        return CartResponse.from(deleteAllProducts(users.getCurrentUser()));
    }
}
