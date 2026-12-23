package com.helmy.ecommerce.catalog;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.List;

public interface ImageCleanupRepository extends JpaRepository<ImageCleanup, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ImageCleanup c where c.id=:id")
    Optional<ImageCleanup> lock(Long id);

    @Query("select c.id from ImageCleanup c order by c.id")
    List<Long> pending(Pageable pageable);
}
