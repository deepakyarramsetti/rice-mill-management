package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SourceType;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "audit_logs")
public class PurchaseAuditLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mill_id", nullable = false)
    private Long millId;
    @Column(name = "actor_user_id")
    private Long actorUserId;
    @Column(nullable = false)
    private String action;
    @Column(name = "entity_type", nullable = false)
    private String entityType;
    @Column(name = "entity_id", nullable = false)
    private String entityId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "previous_values", columnDefinition = "json")
    private Map<String, Object> previousValues;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_values", columnDefinition = "json")
    private Map<String, Object> newValues;
    private String reason;
    @Column(name = "occurred_at", nullable = false)
    @CreationTimestamp(source = SourceType.DB)
    private Instant occurredAt;

    protected PurchaseAuditLogEntity() {}

    public PurchaseAuditLogEntity(long millId, long actorUserId, String action, String entityType, String entityId,
                                  Map<String, Object> previousValues, Map<String, Object> newValues, String reason) {
        this.millId = millId;
        this.actorUserId = actorUserId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.previousValues = previousValues;
        this.newValues = newValues;
        this.reason = reason;
    }
}
