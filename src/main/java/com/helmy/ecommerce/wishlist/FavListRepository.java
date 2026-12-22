package com.helmy.ecommerce.wishlist;

import com.helmy.ecommerce.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavListRepository extends JpaRepository<FavList,Long> {
    FavList findByUser(User user);
}
