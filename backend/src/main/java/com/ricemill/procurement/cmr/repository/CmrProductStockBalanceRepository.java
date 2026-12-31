package com.ricemill.procurement.cmr.repository;

import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceEntity;
import com.ricemill.procurement.cmr.entity.CmrProductStockBalanceId;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CmrProductStockBalanceRepository
    extends JpaRepository<CmrProductStockBalanceEntity, CmrProductStockBalanceId> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select b from CmrProductStockBalanceEntity b
        where b.millId = :millId and b.agreementId = :agreementId
          and b.warehouseId = :warehouseId and b.productId = :productId
        """)
    Optional<CmrProductStockBalanceEntity> findForUpdate(
        @Param("millId") long millId, @Param("agreementId") long agreementId,
        @Param("warehouseId") long warehouseId, @Param("productId") long productId);
}
