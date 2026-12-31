package com.ricemill.operations.inventory.repository;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryMasterRecordRepository extends JpaRepository<MasterRecordEntity, Long> {
    boolean existsByIdAndMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNull(long id, long millId, String recordType);

    List<MasterRecordEntity> findByMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNullOrderByNameAscIdAsc(
        long millId, String recordType);
}
