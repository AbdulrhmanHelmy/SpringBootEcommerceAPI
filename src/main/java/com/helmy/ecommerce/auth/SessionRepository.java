package com.helmy.ecommerce.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {
    @Query("select s.user.id from Session s where s.refreshTokenHash = :token and s.familyId is not null")
    Optional<Long> findUserIdByToken(@Param("token") String token);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Session> findByRefreshTokenHashAndFamilyIdIsNotNull(String token);

    @Query("""
            select s from Session s join fetch s.user u
            where s.id = :sessionId and u.id = :userId
              and s.familyId is not null and s.revokedAt is null and s.endTime > :now
            """)
    Optional<Session> findActiveSession(@Param("sessionId") Long sessionId,
                                       @Param("userId") Long userId,
                                       @Param("now") LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Session> findByIdAndUserIdAndFamilyIdIsNotNull(Long id, Long userId);

    @Modifying
    @Query("update Session s set s.revokedAt = :now, s.updatedAt = :now where s.familyId = :familyId and s.revokedAt is null")
    void revokeFamily(@Param("familyId") String familyId, @Param("now") LocalDateTime now);

    @Modifying
    @Query("update Session s set s.revokedAt = :now, s.updatedAt = :now where s.user.id = :userId and s.revokedAt is null")
    void revokeAll(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    @Modifying
    @Query("delete from Session s where s.endTime < :now")
    void deleteExpired(@Param("now") LocalDateTime now);
}
