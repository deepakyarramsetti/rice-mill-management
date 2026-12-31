package com.ricemill.security.repository;

import com.ricemill.security.entity.UserEntity;
import java.util.Optional;
import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByUsername(String username);

    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserEntity u WHERE u.id = :id")
    Optional<UserEntity> findByIdForUpdate(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserEntity u WHERE u.username = :username")
    Optional<UserEntity> findByUsernameForUpdate(@Param("username") String username);

    @Query("SELECT u.id FROM UserEntity u WHERE u.username = :username")
    Optional<Long> findIdByUsername(@Param("username") String username);

    @Modifying
    @Transactional
    @Query("""
        UPDATE UserEntity u
        SET u.lockedUntil = CASE WHEN u.failedLoginAttempts >= :lockThreshold THEN :lockedUntil ELSE u.lockedUntil END,
            u.failedLoginAttempts = u.failedLoginAttempts + 1
        WHERE u.id = :userId
        """)
    int recordFailedLogin(@Param("userId") long userId, @Param("lockThreshold") int lockThreshold,
                          @Param("lockedUntil") Instant lockedUntil);

    @Modifying
    @Transactional
    @Query("UPDATE UserEntity u SET u.failedLoginAttempts = 0, u.lockedUntil = NULL WHERE u.id = :userId")
    int clearFailedLogins(@Param("userId") long userId);
}
