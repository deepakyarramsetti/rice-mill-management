package com.ricemill.operations.production.repository;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface ProductionMasterRecordRepository extends JpaRepository<MasterRecordEntity, Long> {
    boolean existsByIdAndMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNull(long id, long millId, String recordType);

    List<MasterRecordEntity> findByMillIdAndRecordTypeAndActiveTrueAndDeletedAtIsNullOrderByNameAscIdAsc(
        long millId, String recordType);

    @Query("select r from MasterRecordEntity r where r.millId = :millId and r.recordType = :recordType "
        + "and r.active = true and r.deletedAt is null order by r.id desc")
    List<MasterRecordEntity> findActiveByTypeNewestFirst(@Param("millId") long millId,
                                                         @Param("recordType") String recordType);
}
