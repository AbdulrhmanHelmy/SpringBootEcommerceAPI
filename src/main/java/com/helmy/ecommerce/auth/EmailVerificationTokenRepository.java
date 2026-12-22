package com.helmy.ecommerce.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {
    @Query("select t.user.id from EmailVerificationToken t where t.tokenHash = :token and t.purpose = :purpose")
    Optional<Long> findUserIdByTokenAndPurpose(@Param("token") String token,
                                               @Param("purpose") EmailVerificationToken.Purpose purpose);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmailVerificationToken> findByUserId(Long userId);

    @Modifying
    @Query("delete from EmailVerificationToken t where t.expiryDate < :now")
    void deleteByExpiryDateBefore(@Param("now") LocalDateTime now);
}
