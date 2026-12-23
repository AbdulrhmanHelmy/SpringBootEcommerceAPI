package com.helmy.ecommerce.wishlist;

import com.helmy.ecommerce.catalog.ProductService;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;

@Service
public class WishlistService {
    private final FavListRepository lists;
    private final ProductService products;
    private final UserService users;

    public WishlistService(FavListRepository lists, ProductService products, UserService users) {
        this.lists = lists;
        this.products = products;
        this.users = users;
    }

    @Transactional
    public WishlistResponse get() {
        return WishlistResponse.from(getOrCreate(users.getCurrentUser()));
    }

    @Transactional
    public WishlistResponse add(Long productId) {
        FavList list = getOrCreate(users.getCurrentUser());
        list.addItem(products.lockProduct(productId));
        return WishlistResponse.from(lists.save(list));
    }

    @Transactional
    public WishlistResponse remove(Long productId) {
        FavList list = getOrCreate(users.getCurrentUser());
        list.removeItem(products.lockProduct(productId));
        return WishlistResponse.from(lists.save(list));
    }

    @Transactional
    public void clear() {
        getOrCreate(users.getCurrentUser()).deleteAll();
    }

    private FavList getOrCreate(User user) {
        User locked = users.lockUser(user.getId());
        FavList list = lists.findByUser(locked);
        if (list == null) {
            list = new FavList();
            list.setUser(locked);
            list.setProducts(new ArrayList<>());
            return lists.save(list);
        }
        return list;
    }
}
