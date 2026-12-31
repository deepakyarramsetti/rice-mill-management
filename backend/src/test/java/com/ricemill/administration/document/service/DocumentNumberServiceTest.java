package com.ricemill.administration.document.service;

import com.ricemill.administration.document.repository.DocumentNumberRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class DocumentNumberServiceTest {
    @Test
    void issuesFinancialYearNumbersInSequence() {
        DocumentNumberRepository repository = org.mockito.Mockito.mock(DocumentNumberRepository.class);
        when(repository.nextSequence(1L, "PUR", "2026-27")).thenReturn(1L, 2L);
        DocumentNumberService service = new DocumentNumberService(repository, "Asia/Kolkata", 4);

        assertEquals("PUR/2026-27/0001", service.nextNumber(1L, "PUR", LocalDate.of(2026, 4, 1)));
        assertEquals("PUR/2026-27/0002", service.nextNumber(1L, "PUR", LocalDate.of(2027, 3, 31)));
    }

    @Test
    void assignsMarchToPreviousFinancialYear() {
        DocumentNumberRepository repository = org.mockito.Mockito.mock(DocumentNumberRepository.class);
        when(repository.nextSequence(1L, "PUR", "2025-26")).thenReturn(17L);
        DocumentNumberService service = new DocumentNumberService(repository, "Asia/Kolkata", 4);

        assertEquals("PUR/2025-26/0017", service.nextNumber(1L, "PUR", LocalDate.of(2026, 3, 31)));
    }
}
