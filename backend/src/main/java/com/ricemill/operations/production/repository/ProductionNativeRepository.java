package com.ricemill.operations.production.repository;

import com.ricemill.operations.production.entity.ProductionBatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductionNativeRepository extends JpaRepository<ProductionBatchEntity, Long>,
    ProductionNativeRepositoryCustom {
    @Query("select b.cmrAgreementId from ProductionBatchEntity b where b.id = :batchId and b.millId = :millId")
    Long findCmrAgreementId(@Param("batchId") long batchId, @Param("millId") long millId);
}
