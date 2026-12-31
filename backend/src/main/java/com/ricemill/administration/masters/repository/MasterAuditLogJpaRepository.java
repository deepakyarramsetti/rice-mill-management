package com.ricemill.administration.masters.repository;

import com.ricemill.administration.masters.entity.MasterAuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MasterAuditLogJpaRepository extends JpaRepository<MasterAuditLogEntity, Long> {
    @Modifying
    @Query(value = """
        INSERT INTO audit_logs
          (mill_id, actor_user_id, action, entity_type, entity_id, previous_values, new_values)
        VALUES (:millId, :actorId, :action, :entityType, :entityId,
          CAST(:previousValues AS JSON), CAST(:newValues AS JSON))
        """, nativeQuery = true)
    int insertMasterAudit(@Param("millId") long millId, @Param("actorId") long actorId,
                          @Param("action") String action, @Param("entityType") String entityType,
                          @Param("entityId") String entityId, @Param("previousValues") String previousValues,
                          @Param("newValues") String newValues);

    @Modifying
    @Query(value = """
        INSERT INTO audit_logs (mill_id, actor_user_id, action, entity_type, entity_id, new_values)
        VALUES (:millId, :actorId, 'OPENING_BALANCES_IMPORTED', 'opening_balance_import', :entityId,
          JSON_OBJECT('rows', :rowCount))
        """, nativeQuery = true)
    int insertOpeningBalanceImportAudit(@Param("millId") long millId, @Param("actorId") long actorId,
                                        @Param("entityId") String entityId, @Param("rowCount") int rowCount);
}
