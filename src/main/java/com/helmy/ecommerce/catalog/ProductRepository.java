package com.helmy.ecommerce.catalog;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Product> findByCategory_Name(String categoryName, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Product> findByCategory_Id(Long categoryId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    boolean existsByCategory_Id(Long categoryId);

    @Query("select count(i)>0 from OrderItem i where i.product.id=:id")
    boolean hasOrderHistory(@Param("id") Long id);

    @Query("select count(i)>0 from CartItem i where i.product.id=:id")
    boolean hasCartReferences(@Param("id") Long id);

    @Query("select count(l)>0 from FavList l join l.products p where p.id=:id")
    boolean hasWishlistReferences(@Param("id") Long id);
}
