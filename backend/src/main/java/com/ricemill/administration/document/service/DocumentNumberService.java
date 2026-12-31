package com.ricemill.administration.document.service;

import com.ricemill.administration.document.repository.DocumentNumberRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentNumberService {
    private final DocumentNumberRepository repository;
    private final ZoneId businessZone;
    private final int financialYearStartMonth;

    public DocumentNumberService(
        DocumentNumberRepository repository,
        @Value("${ricemill.timezone:Asia/Kolkata}") String businessTimezone,
        @Value("${ricemill.financial-year-start-month:4}") int financialYearStartMonth
    ) {
        this.repository = repository;
        this.businessZone = ZoneId.of(businessTimezone);
        if (financialYearStartMonth < 1 || financialYearStartMonth > 12) {
            throw new IllegalArgumentException("Financial-year start month must be between 1 and 12.");
        }
        this.financialYearStartMonth = financialYearStartMonth;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String nextNumber(long millId, String documentType, LocalDate businessDate) {
        if (millId <= 0 || businessDate == null || documentType == null || !documentType.matches("[A-Z]{2,8}")) {
            throw new IllegalArgumentException("A valid mill ID, business date, and uppercase document type are required.");
        }
        LocalDate localDate = businessDate.atStartOfDay(businessZone).toLocalDate();
        int startYear = localDate.getMonthValue() >= financialYearStartMonth
            ? localDate.getYear() : localDate.getYear() - 1;
        int nextYear = startYear + 1;
        String financialYear = "%d-%02d".formatted(startYear, nextYear % 100);
        long currentNumber = repository.nextSequence(millId, documentType, financialYear);
        return "%s/%s/%04d".formatted(documentType, financialYear, currentNumber);
    }
}
