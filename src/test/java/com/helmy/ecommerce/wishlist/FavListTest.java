package com.helmy.ecommerce.wishlist;

import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.common.ConflictException;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class FavListTest {
    @Test
    void independentListsCanContainTheSameProductAndRemoveSafely() {
        Product first = new Product();
        Product second = new Product();
        FavList customer = new FavList();
        FavList other = new FavList();
        customer.addItem(first);
        other.addItem(first);
        customer.addItem(second);
        assertThatThrownBy(() -> customer.addItem(first)).isInstanceOf(ConflictException.class);
        customer.removeItem(first);
        assertThat(customer.getProducts()).containsExactly(second);
        assertThat(other.getProducts()).containsExactly(first);
        customer.deleteAll();
        assertThat(customer.getProducts()).isEmpty();
    }
}
