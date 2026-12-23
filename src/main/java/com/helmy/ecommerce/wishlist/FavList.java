package com.helmy.ecommerce.wishlist;
import org.hibernate.annotations.BatchSize;

import com.helmy.ecommerce.common.AuditedEntity;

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
public class FavList extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JsonIgnore
    private User user;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "fav_list_products", joinColumns = @JoinColumn(name = "fav_list_id"),
            inverseJoinColumns = @JoinColumn(name = "products_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"fav_list_id", "products_id"}))
    @BatchSize(size = 32)
    private List<Product> products;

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
