package com.ricemill.administration.masters.entity;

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
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "master_records")
public class MasterRecordEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "record_type", nullable = false, length = 32)
    private String recordType;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private Map<String, Object> details;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private int version;

    @Column(name = "created_by", nullable = false)
    private long createdBy;

    @Column(name = "updated_by", nullable = false)
    private long updatedBy;

    @Column(name = "created_at", nullable = false)
    @CreationTimestamp(source = SourceType.DB)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @UpdateTimestamp(source = SourceType.DB)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected MasterRecordEntity() {}

    public MasterRecordEntity(long millId, String recordType, String code, String name, Map<String, Object> details,
                              boolean active, long actorId) {
        this.millId = millId;
        this.recordType = recordType;
        this.code = code;
        this.name = name;
        this.details = details;
        this.active = active;
        this.version = 0;
        this.createdBy = actorId;
        this.updatedBy = actorId;
    }

    public Long getId() { return id; }
    public long getMillId() { return millId; }
    public String getRecordType() { return recordType; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public Map<String, Object> getDetails() { return details; }
    public boolean isActive() { return active; }
    public int getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
