package com.helmy.ecommerce.cart;
import org.hibernate.annotations.BatchSize;

import com.helmy.ecommerce.common.AuditedEntity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helmy.ecommerce.common.ConflictException;
import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Setter
@Entity
@Getter
public class Cart extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    private User user;
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @BatchSize(size = 32)
    private List<CartItem> cartItemList;

    public boolean exceedsStock(Product p, int q) {
        return p.getStock() < q;
    }

    public void addItem(Product product, int quantity) {
        if (quantity <= 0 || !Boolean.TRUE.equals(product.getIsAvailable()) || exceedsStock(product, quantity)) {
            throw new ConflictException("Insufficient stock");
        }
        CartItem existingItem = cartItemList.stream()
                .filter(item -> item.getProduct().equals(product))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            long total = (long) existingItem.getQuantity() + quantity;
            if (total > product.getStock()) {
                throw new ConflictException("Insufficient stock");
            }
            existingItem.setQuantity((int) total);

        } else {
            CartItem newItem = new CartItem();
            newItem.setProduct(product);
            newItem.setQuantity(quantity);
            newItem.setCart(this);
            cartItemList.add(newItem);
        }
    }

    public void removeItem(Product product) {
        cartItemList.removeIf(item -> item.getProduct().equals(product));
    }

    public void updateQuantity(Product product, int quantity) {
        if (quantity < 0 || (quantity > 0 && (!Boolean.TRUE.equals(product.getIsAvailable()) || exceedsStock(product, quantity)))) {
            throw new ConflictException("Insufficient stock");
        }
        CartItem existingItem = cartItemList.stream()
                .filter(item -> item.getProduct().equals(product))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            if (quantity <= 0) {
                cartItemList.remove(existingItem);
            } else {
                existingItem.setQuantity(quantity);
            }
        }
    }

    public void deleteAll() {
        if (cartItemList != null) {
            cartItemList.clear();
        }
    }

}
