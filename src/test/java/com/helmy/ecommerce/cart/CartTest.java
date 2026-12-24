package com.helmy.ecommerce.cart;

import com.helmy.ecommerce.catalog.Category;
import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.common.ConflictException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.ArrayList;
import static org.assertj.core.api.Assertions.*;

class CartTest {
    @Test
    void addsUpdatesAndRemovesWithoutExceedingStockOrCreatingDuplicates() {
        Cart cart = cart();
        Product product = product(1L, 5, true, "EGP", "1.25");
        cart.addItem(product, 2);
        cart.addItem(product, 3);
        assertThat(cart.getCartItemList()).singleElement().satisfies(item -> {
            assertThat(item.getCart()).isSameAs(cart);
            assertThat(item.getQuantity()).isEqualTo(5);
        });
        assertThatThrownBy(() -> cart.addItem(product, 1)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> cart.updateQuantity(product, 6)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> cart.updateQuantity(product, -1)).isInstanceOf(ConflictException.class);
        cart.updateQuantity(product, 4);
        assertThat(cart.getCartItemList().getFirst().getQuantity()).isEqualTo(4);
        product.setIsAvailable(false);
        assertThatThrownBy(() -> cart.updateQuantity(product, 1)).isInstanceOf(ConflictException.class);
        cart.updateQuantity(product, 0);
        assertThat(cart.getCartItemList()).isEmpty();
        cart.updateQuantity(product, 0);
        cart.removeItem(product);
        assertThat(cart.getCartItemList()).isEmpty();
    }

    @Test
    void protectsAgainstUnavailableZeroAndOverflowQuantities() {
        Cart cart = cart();
        Product unavailable = product(1L, 10, false, "EGP", "1.00");
        Product fullStock = product(2L, Integer.MAX_VALUE, true, "EGP", "0.01");
        assertThatThrownBy(() -> cart.addItem(unavailable, 1)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> cart.addItem(fullStock, 0)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> cart.addItem(fullStock, -1)).isInstanceOf(ConflictException.class);
        cart.addItem(fullStock, Integer.MAX_VALUE);
        assertThatThrownBy(() -> cart.addItem(fullStock, 1)).isInstanceOf(ConflictException.class);
        assertThat(cart.getCartItemList().getFirst().getQuantity()).isEqualTo(Integer.MAX_VALUE);
        cart.deleteAll();
        assertThat(cart.getCartItemList()).isEmpty();
    }

    @Test
    void totalsAreCalculatedFromCurrentPricesAndSeparatedByCurrency() {
        Cart cart = cart();
        Product first = product(1L, 5, true, "EGP", "0.10");
        Product second = product(2L, 5, true, "USD", "12.34");
        cart.addItem(first, 3);
        cart.addItem(second, 2);
        assertThat(CartResponse.from(cart).totals()).containsEntry("EGP", new BigDecimal("0.30"))
                .containsEntry("USD", new BigDecimal("24.68"));
        first.setPrice(new BigDecimal("0.20"));
        assertThat(CartResponse.from(cart).totals()).containsEntry("EGP", new BigDecimal("0.60"));
        cart.removeItem(first);
        assertThat(CartResponse.from(cart).totals()).containsOnlyKeys("USD");
    }

    private Cart cart() {
        Cart cart = new Cart();
        cart.setCartItemList(new ArrayList<>());
        return cart;
    }

    private Product product(long id, int stock, boolean available, String currency, String price) {
        Product product = new Product();
        product.setId(id);
        product.setStock(stock);
        product.setIsAvailable(available);
        product.setCurrency(currency);
        product.setPrice(new BigDecimal(price));
        Category category = new Category();
        category.setId(1L);
        category.setName("Fixture");
        product.setCategory(category);
        return product;
    }
}
