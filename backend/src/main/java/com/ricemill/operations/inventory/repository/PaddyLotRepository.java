package com.ricemill.operations.inventory.repository;

import com.ricemill.operations.inventory.entity.PaddyLotCost;
import com.ricemill.operations.inventory.entity.PaddyLotEntity;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaddyLotRepository extends JpaRepository<PaddyLotEntity, Long> {
    @Query("""
        select new com.ricemill.operations.inventory.entity.PaddyLotCost(
            l.id, l.varietyId, l.status,
            case when pi.finalWeightKg is null or pi.finalWeightKg = 0 or pi.baseAmount is null then 0
                 else pi.baseAmount / pi.finalWeightKg end)
        from PaddyLotEntity l join l.purchaseItem pi
        where l.id = :lotId and l.millId = :millId
        """)
    List<PaddyLotCost> findLotCost(@Param("lotId") long lotId, @Param("millId") long millId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select l from PaddyLotEntity l join fetch l.purchaseItem
        where l.id = :lotId and l.millId = :millId
        """)
    List<PaddyLotEntity> findLockedLotCost(@Param("lotId") long lotId, @Param("millId") long millId);
}
