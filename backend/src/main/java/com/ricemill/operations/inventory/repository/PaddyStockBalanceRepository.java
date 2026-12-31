package com.ricemill.operations.inventory.repository;

import com.ricemill.operations.inventory.entity.PaddyStockBalanceEntity;
import com.ricemill.operations.inventory.entity.PaddyStockBalanceId;
import com.ricemill.operations.inventory.entity.PaddyStockView;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface PaddyStockBalanceRepository extends JpaRepository<PaddyStockBalanceEntity, PaddyStockBalanceId> {
    @Query("""
        select new com.ricemill.operations.inventory.entity.PaddyStockView(
            l.id, l.lotNumber, l.millId, l.varietyId, v.code, v.name,
            b.warehouseId, w.name, b.quantityKg, l.status, l.purchaseId, l.receivedAt,
            case when pi.finalWeightKg is null or pi.finalWeightKg = 0 or pi.baseAmount is null then 0
                 else pi.baseAmount / pi.finalWeightKg end)
        from PaddyStockBalanceEntity b
        join b.lot l
        join l.variety v
        join b.warehouse w
        join l.purchaseItem pi
        where b.millId = :millId and l.status <> 'CANCELLED'
        order by l.lotNumber, w.name, l.id
        """)
    List<PaddyStockView> findPaddyStock(@Param("millId") long millId);

    @Query("""
        select new com.ricemill.operations.inventory.entity.PaddyStockView(
            l.id, l.lotNumber, l.millId, l.varietyId, v.code, v.name,
            b.warehouseId, w.name, b.quantityKg, l.status, l.purchaseId, l.receivedAt,
            case when pi.finalWeightKg is null or pi.finalWeightKg = 0 or pi.baseAmount is null then 0
                 else pi.baseAmount / pi.finalWeightKg end)
        from PaddyStockBalanceEntity b join b.lot l join l.variety v
        join b.warehouse w join l.purchaseItem pi
        where b.millId = :millId and (:warehouseId is null or b.warehouseId = :warehouseId)
          and (:pattern = '%%' or lower(concat(v.code, ' ', v.name, ' ', l.lotNumber, ' ', w.name)) like :pattern)
        order by l.lotNumber, w.name
        """)
    List<PaddyStockView> findPaddyStockRows(@Param("millId") long millId, @Param("warehouseId") Long warehouseId,
                                            @Param("pattern") String pattern);

    @Query("""
        select new com.ricemill.operations.inventory.entity.PaddyStockView(
            l.id, l.lotNumber, l.millId, l.varietyId, v.code, v.name,
            b.warehouseId, w.name, b.quantityKg, l.status, l.purchaseId, l.receivedAt,
            case when pi.finalWeightKg is null or pi.finalWeightKg = 0 or pi.baseAmount is null then 0
                 else pi.baseAmount / pi.finalWeightKg end)
        from PaddyStockBalanceEntity b
        join b.lot l
        join l.variety v
        join b.warehouse w
        join l.purchaseItem pi
        where b.millId = :millId and l.status = 'AVAILABLE' and b.quantityKg > 0
        order by l.receivedAt, l.id
        """)
    List<PaddyStockView> findAvailablePaddyStock(@Param("millId") long millId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from PaddyStockBalanceEntity b join fetch b.lot l "
        + "where b.millId = :millId and b.lotId = :lotId and b.warehouseId = :warehouseId "
        + "and l.status <> 'CANCELLED'")
    List<PaddyStockBalanceEntity> findLockedPaddyStock(@Param("millId") long millId, @Param("lotId") long lotId,
                                                       @Param("warehouseId") long warehouseId);
}
