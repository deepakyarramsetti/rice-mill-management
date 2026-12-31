package com.ricemill.operations.production.repository;

import com.ricemill.procurement.cmr.entity.CmrAgreementEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductionCmrAgreementRepository extends JpaRepository<CmrAgreementEntity, Long> {
    @Query("select a.targetOtrPercent from CmrAgreementEntity a "
        + "where a.id = :agreementId and a.millId = :millId and a.active = true")
    Optional<java.math.BigDecimal> findActiveTargetOtr(@Param("agreementId") long agreementId,
                                                       @Param("millId") long millId);
}
