package com.ricemill.administration.period.repository;

import com.ricemill.administration.period.entity.PeriodLockEntity;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PeriodLockJpaRepository extends JpaRepository<PeriodLockEntity, Long> {
    boolean existsByMillIdAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(
        long millId, LocalDate latestStart, LocalDate earliestEnd);
}
