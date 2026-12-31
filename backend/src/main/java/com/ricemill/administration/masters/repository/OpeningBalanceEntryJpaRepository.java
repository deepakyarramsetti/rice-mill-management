package com.ricemill.administration.masters.repository;

import com.ricemill.administration.masters.entity.OpeningBalanceEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OpeningBalanceEntryJpaRepository extends JpaRepository<OpeningBalanceEntryEntity, Long> {
    @Query(value = """
        SELECT COUNT(*) FROM opening_balance_entries
        WHERE mill_id = :millId AND balance_type = :balanceType AND master_record_id = :masterRecordId
          AND warehouse_key = IFNULL(:warehouseId, 0)
        """, nativeQuery = true)
    long countExisting(@Param("millId") long millId, @Param("balanceType") String balanceType,
                       @Param("masterRecordId") long masterRecordId, @Param("warehouseId") Long warehouseId);
}
