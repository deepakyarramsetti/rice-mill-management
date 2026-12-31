package com.ricemill.common.persistence.repository;

import com.ricemill.common.persistence.entity.MillSettingsEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MillSettingsJpaRepository extends JpaRepository<MillSettingsEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT mill FROM MillSettingsEntity mill WHERE mill.id = :millId")
    Optional<MillSettingsEntity> findForUpdate(@Param("millId") long millId);
}
