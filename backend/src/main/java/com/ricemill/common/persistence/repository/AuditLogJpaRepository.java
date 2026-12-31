package com.ricemill.common.persistence.repository;

import com.ricemill.common.persistence.entity.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogJpaRepository extends JpaRepository<AuditLogEntity, Long> {
    @Modifying
    @Query(value = """
        INSERT INTO audit_logs (mill_id, actor_user_id, action, entity_type, entity_id, new_values, reason)
        VALUES (:millId, :actorId, 'PERIOD_LOCK_CREATED', 'period_lock', :entityId,
            JSON_OBJECT('startsOn', :startsOn, 'endsOn', :endsOn), :reason)
        """, nativeQuery = true)
    int insertPeriodLockCreated(@Param("millId") long millId, @Param("actorId") Long actorId,
                                @Param("entityId") String entityId, @Param("startsOn") String startsOn,
                                @Param("endsOn") String endsOn, @Param("reason") String reason);

    @Modifying
    @Query(value = """
        INSERT INTO audit_logs (mill_id, actor_user_id, action, entity_type, entity_id, new_values, reason)
        VALUES (:millId, :actorId, 'PERIOD_LOCK_OVERRIDE', 'business_date', :businessDate,
            JSON_OBJECT('businessDate', :businessDate), :reason)
        """, nativeQuery = true)
    int insertPeriodLockOverride(@Param("millId") long millId, @Param("actorId") Long actorId,
                                 @Param("businessDate") String businessDate, @Param("reason") String reason);

    @Modifying
    @Query(value = """
        INSERT INTO audit_logs (mill_id, actor_user_id, action, entity_type, entity_id, previous_values, new_values)
        VALUES (:millId, :actorId, 'ROLE_PERMISSIONS_CHANGED', 'role', :roleCode,
            JSON_OBJECT('permissions', CAST(:previousPermissions AS JSON)),
            JSON_OBJECT('permissions', CAST(:newPermissions AS JSON)))
        """, nativeQuery = true)
    int insertRolePermissionsChanged(@Param("millId") long millId, @Param("actorId") Long actorId,
                                     @Param("roleCode") String roleCode,
                                     @Param("previousPermissions") String previousPermissions,
                                     @Param("newPermissions") String newPermissions);
}
