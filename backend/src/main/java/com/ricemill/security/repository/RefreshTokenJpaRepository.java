package com.ricemill.security.repository;

import com.ricemill.security.entity.RefreshTokenEntity;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT token FROM RefreshTokenEntity token WHERE token.tokenHash = :tokenHash")
    Optional<RefreshTokenEntity> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("""
        UPDATE RefreshTokenEntity token
        SET token.revokedAt = :revokedAt
        WHERE token.tokenHash = :tokenHash AND token.revokedAt IS NULL
        """)
    int revokeByTokenHash(@Param("tokenHash") String tokenHash, @Param("revokedAt") Instant revokedAt);

    @Modifying
    @Query("""
        UPDATE RefreshTokenEntity token
        SET token.revokedAt = :revokedAt
        WHERE token.user.id = :userId AND token.revokedAt IS NULL
        """)
    int revokeAllByUserId(@Param("userId") long userId, @Param("revokedAt") Instant revokedAt);
}
