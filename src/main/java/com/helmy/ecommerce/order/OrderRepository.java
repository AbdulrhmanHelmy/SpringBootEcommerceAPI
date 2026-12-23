package com.helmy.ecommerce.order;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = {"user", "coupon"})
    Page<Order> findAll(Pageable pageable);

    Page<Order> findByUserId(Long userId, Pageable pageable);
    Optional<Order> findByUserIdAndCheckoutKey(Long userId, String checkoutKey);

    @Query("select o.user.id from Order o where o.id = :id")
    Optional<Long> findOwnerId(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);
}
