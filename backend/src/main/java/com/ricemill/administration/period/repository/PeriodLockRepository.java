package com.ricemill.administration.period.repository;

import com.ricemill.administration.period.entity.PeriodLockEntity;
import com.ricemill.common.persistence.repository.AuditLogJpaRepository;
import com.ricemill.common.persistence.repository.MillJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import org.springframework.dao.EmptyResultDataAccessException;
import java.time.LocalDate;
import org.springframework.stereotype.Repository;

@Repository
public class PeriodLockRepository {
    private final MillJpaRepository mills;
    private final UserJpaRepository users;
    private final PeriodLockJpaRepository periodLocks;
    private final AuditLogJpaRepository auditLogs;

    public PeriodLockRepository(MillJpaRepository mills, UserJpaRepository users,
                                PeriodLockJpaRepository periodLocks, AuditLogJpaRepository auditLogs) {
        this.mills = mills;
        this.users = users;
        this.periodLocks = periodLocks;
        this.auditLogs = auditLogs;
    }

    public long lockMillRow(long millId) {
        return mills.findForUpdate(millId).orElseThrow(() -> new EmptyResultDataAccessException(1)).getId();
    }

    public boolean hasOverlappingLock(long millId, LocalDate startsOn, LocalDate endsOn) {
        return periodLocks.existsByMillIdAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(
            millId, endsOn, startsOn);
    }

    public boolean isLocked(long millId, LocalDate businessDate) {
        return periodLocks.existsByMillIdAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(
            millId, businessDate, businessDate);
    }

    public Long userId(String username) {
        return users.findIdByUsername(username).orElseThrow(() -> new EmptyResultDataAccessException(1));
    }

    public long insertLock(long millId, LocalDate startsOn, LocalDate endsOn, String reason, Long userId) {
        return periodLocks.save(new PeriodLockEntity(millId, startsOn, endsOn, reason, userId)).getId();
    }

    public void auditLockCreated(long millId, Long userId, long lockId, LocalDate startsOn, LocalDate endsOn, String reason) {
        auditLogs.insertPeriodLockCreated(millId, userId, Long.toString(lockId),
            startsOn.toString(), endsOn.toString(), reason);
    }

    public void auditLockOverride(long millId, Long userId, LocalDate businessDate, String reason) {
        auditLogs.insertPeriodLockOverride(millId, userId, businessDate.toString(), reason);
    }
}
