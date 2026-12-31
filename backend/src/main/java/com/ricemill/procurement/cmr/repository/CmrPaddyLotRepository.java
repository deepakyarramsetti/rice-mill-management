package com.ricemill.procurement.cmr.repository;

import com.ricemill.procurement.cmr.entity.CmrPaddyLotEntity;
import com.ricemill.procurement.cmr.entity.CmrAgreementEntity;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CmrPaddyLotRepository extends JpaRepository<CmrPaddyLotEntity, Long>,
    CmrPaddyLotRepositoryCustom {
    @Query("""
        select l.id as id, l.agreementId as agreementId, a.agreementNumber as agreementNumber,
               a.ownerName as ownerName, l.lotNumber as lotNumber, v.id as varietyId,
               v.name as varietyName, w.id as warehouseId, w.name as warehouseName,
               l.receivedQuantityKg as receivedQuantityKg, l.availableQuantityKg as availableQuantityKg,
               l.consumedQuantityKg as consumedQuantityKg, l.status as status
        from CmrPaddyLotEntity l, CmrAgreementEntity a, MasterRecordEntity v, MasterRecordEntity w
        where l.agreementId = a.id and l.varietyId = v.id and l.warehouseId = w.id
          and l.millId = :millId and (:agreementId is null or l.agreementId = :agreementId)
        order by l.receivedAt desc, l.id desc
        """)
    List<PaddyStockProjection> findStock(@Param("millId") long millId,
                                         @Param("agreementId") Long agreementId);

    @Query("""
        select l.id as id, l.agreementId as agreementId, a.agreementNumber as agreementNumber,
               a.ownerName as ownerName, l.lotNumber as lotNumber, v.id as varietyId,
               v.name as varietyName, w.id as warehouseId, w.name as warehouseName,
               l.receivedQuantityKg as receivedQuantityKg, l.availableQuantityKg as availableQuantityKg,
               l.consumedQuantityKg as consumedQuantityKg, l.status as status
        from CmrPaddyLotEntity l, CmrAgreementEntity a, MasterRecordEntity v, MasterRecordEntity w
        where l.agreementId = a.id and l.varietyId = v.id and l.warehouseId = w.id
          and l.id = :id and l.millId = :millId
        """)
    Optional<PaddyStockProjection> findPaddyLot(@Param("id") long id, @Param("millId") long millId);

    interface PaddyStockProjection {
        long getId();
        long getAgreementId();
        String getAgreementNumber();
        String getOwnerName();
        String getLotNumber();
        long getVarietyId();
        String getVarietyName();
        long getWarehouseId();
        String getWarehouseName();
        BigDecimal getReceivedQuantityKg();
        BigDecimal getAvailableQuantityKg();
        BigDecimal getConsumedQuantityKg();
        String getStatus();
    }
}
