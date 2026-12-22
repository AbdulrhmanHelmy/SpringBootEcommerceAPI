package com.helmy.ecommerce.wishlist;

import com.helmy.ecommerce.catalog.Product;
import com.helmy.ecommerce.user.User;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import com.helmy.ecommerce.common.ConflictException;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Setter
@Entity
@Getter
public class FavList {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @OneToOne
    @JsonIgnore
    private User user;

    @OneToMany(fetch = FetchType.EAGER)
    private  List<Product> products;

    public void addItem(Product product) {
        if(products==null){
            products=new ArrayList<>();
        }
        if(products.contains(product)){
            throw new ConflictException("Product already in wishlist");
        }
        products.add(product);
    }

    public void removeItem(Product product) {
        products.remove(product);
    }

    public void deleteAll() {
        if (products != null) {
            products.clear();
        }
    }

}
