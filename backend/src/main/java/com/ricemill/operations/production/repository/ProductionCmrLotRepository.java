package com.ricemill.operations.production.repository;

import com.ricemill.procurement.cmr.entity.CmrPaddyLotEntity;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductionCmrLotRepository extends JpaRepository<CmrPaddyLotEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select lot from CmrPaddyLotEntity lot
        where lot.id = :lotId and lot.millId = :millId and lot.status = 'AVAILABLE'
        """)
    List<CmrPaddyLotEntity> findLockedActiveLot(@Param("lotId") long lotId, @Param("millId") long millId);
}
