package com.ricemill.administration.period.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.administration.period.dto.CreatedLock;
import com.ricemill.administration.period.dto.CreateLockRequest;
import com.ricemill.administration.period.service.PeriodLockService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/period-locks")
public class PeriodLockController {
    private final PeriodLockService service;

    public PeriodLockController(PeriodLockService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERIOD_LOCK_MANAGE')")
    public ApiResponse<CreatedLock> create(@Valid @RequestBody CreateLockRequest request) {
        return ApiResponse.success(new CreatedLock(service.createLock(request.millId(), request.startsOn(), request.endsOn(), request.reason())));
    }

}
