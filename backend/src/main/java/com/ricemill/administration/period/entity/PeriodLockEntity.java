package com.ricemill.administration.period.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "period_locks")
public class PeriodLockEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "locked_by", nullable = false)
    private Long lockedBy;

    protected PeriodLockEntity() {}

    public PeriodLockEntity(long millId, LocalDate startsOn, LocalDate endsOn, String reason, long lockedBy) {
        this.millId = millId;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.reason = reason;
        this.lockedBy = lockedBy;
    }

    public Long getId() {
        return id;
    }
}
