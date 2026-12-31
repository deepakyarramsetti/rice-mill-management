package com.ricemill.administration.period.service;

import com.ricemill.administration.period.repository.PeriodLockRepository;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PeriodLockService {
    private final PeriodLockRepository repository;

    public PeriodLockService(PeriodLockRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public long createLock(long millId, LocalDate startsOn, LocalDate endsOn, String reason) {
        if (millId <= 0 || startsOn == null || endsOn == null || startsOn.isAfter(endsOn)
            || reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid dates, mill, and a lock reason are required.");
        }
        lockMillRow(millId);
        if (repository.hasOverlappingLock(millId, startsOn, endsOn)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The requested range overlaps an existing locked period.");
        }
        String username = currentUsername();
        Long userId = repository.userId(username);
        long lockId = repository.insertLock(millId, startsOn, endsOn, reason.trim(), userId);
        repository.auditLockCreated(millId, userId, lockId, startsOn, endsOn, reason.trim());
        return lockId;
    }

    @Transactional
    public void assertWritable(long millId, LocalDate businessDate, String overrideReason) {
        lockMillRow(millId);
        if (!repository.isLocked(millId, businessDate)) return;
        if (overrideReason == null || overrideReason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.LOCKED, "This business date is in a locked period.");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities().stream()
            .noneMatch(authority -> authority.getAuthority().equals("PERIOD_LOCK_OVERRIDE"))) {
            throw new AccessDeniedException("An audited Admin override is required to write to a locked period.");
        }
        String username = currentUsername();
        Long userId = repository.userId(username);
        repository.auditLockOverride(millId, userId, businessDate, overrideReason.trim());
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("An authenticated user is required.");
        }
        return authentication.getName();
    }

    private void lockMillRow(long millId) {
        try {
            repository.lockMillRow(millId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Mill not found.");
        }
    }
}
