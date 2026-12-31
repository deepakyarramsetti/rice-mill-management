package com.ricemill.common.persistence.repository;

import com.ricemill.common.persistence.entity.MillEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MillJpaRepository extends JpaRepository<MillEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT mill FROM MillEntity mill WHERE mill.id = :millId")
    Optional<MillEntity> findForUpdate(@Param("millId") long millId);
}
