package com.helmy.ecommerce.user;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ShippingAddressRepository extends JpaRepository<ShippingAddress, Long> {
    List<ShippingAddress> findByUserIdOrderById(Long userId);
    Optional<ShippingAddress> findByIdAndUserId(Long id, Long userId);
}
