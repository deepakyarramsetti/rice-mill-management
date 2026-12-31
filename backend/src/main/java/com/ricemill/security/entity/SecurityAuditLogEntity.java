package com.ricemill.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "audit_logs")
public class SecurityAuditLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;

    @Column(name = "entity_id", nullable = false, length = 100)
    private String entityId;

    @Column(name = "previous_values", columnDefinition = "json")
    private String previousValues;

    @Column(name = "new_values", columnDefinition = "json")
    private String newValues;

    @Column(length = 500)
    private String reason;

    protected SecurityAuditLogEntity() {}

    public SecurityAuditLogEntity(long millId, Long actorUserId, String action, String entityType, String entityId,
                                  String previousValues, String newValues, String reason) {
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
