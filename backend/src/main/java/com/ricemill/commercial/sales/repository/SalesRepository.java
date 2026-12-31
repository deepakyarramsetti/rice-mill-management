package com.ricemill.commercial.sales.repository;

import com.ricemill.commercial.sales.entity.SalesRepositoryEntity;
import com.ricemill.commercial.sales.entity.SalesMillStateEntity;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface SalesRepository extends JpaRepository<SalesRepositoryEntity, Long>, SalesNativeQueries {
    @Query("select m from MasterRecordEntity m where m.millId = :millId and m.recordType = :type "
        + "and m.active = true and m.deletedAt is null order by m.name")
    List<MasterRecordEntity> findActiveMasters(@Param("millId") long millId, @Param("type") String type);

    @Query("select m from MasterRecordEntity m where m.id = :id and m.millId = :millId "
        + "and m.recordType = :type and m.active = true and m.deletedAt is null")
    Optional<MasterRecordEntity> findActiveMaster(@Param("id") long id, @Param("millId") long millId,
                                                   @Param("type") String type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MasterRecordEntity m where m.id = :id and m.millId = :millId "
        + "and m.recordType = :type and m.active = true and m.deletedAt is null")
    Optional<MasterRecordEntity> findActiveMasterForUpdate(@Param("id") long id, @Param("millId") long millId,
                                                            @Param("type") String type);

    @Query("select count(m) from MasterRecordEntity m where m.id = :id and m.millId = :millId "
        + "and m.recordType = :type and m.active = true and m.deletedAt is null")
    long countActiveMasters(@Param("id") long id, @Param("millId") long millId, @Param("type") String type);

    @Query("select m.stateCode from SalesMillStateEntity m where m.id = :millId")
    Optional<String> findMillStateCode(@Param("millId") long millId);

    @Modifying
    @Query("update SalesMillStateEntity m set m.stateCode = :stateCode where m.id = :millId")
    int updateMillStateCode(@Param("stateCode") String stateCode, @Param("millId") long millId);

    @Query("select u.id from UserEntity u where u.username = :username")
    Optional<Long> findUserIdByUsername(@Param("username") String username);
}
