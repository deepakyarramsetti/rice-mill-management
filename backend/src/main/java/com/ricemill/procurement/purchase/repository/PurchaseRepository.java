package com.ricemill.procurement.purchase.repository;

import com.ricemill.procurement.purchase.entity.PurchaseEntity;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseRepository extends JpaRepository<PurchaseEntity, Long>,
    PurchaseRepositoryCustom {
    Optional<PurchaseEntity> findByIdAndMillId(Long id, Long millId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PurchaseEntity p where p.id = :id and p.millId = :millId")
    Optional<PurchaseEntity> findByIdAndMillIdForUpdate(@Param("id") Long id, @Param("millId") Long millId);
}
