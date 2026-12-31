package com.ricemill.commercial.finance.service;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.commercial.finance.repository.FinanceRepository;
import com.ricemill.commercial.finance.repository.FinanceSqlCatalog;
import com.ricemill.commercial.persistence.CommercialRowMapper;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceReportQueryTest {
    @Mock private FinanceRepository repository;
    private FinanceService service;

    @BeforeEach
    void setUp() {
        service = new FinanceService(repository, org.mockito.Mockito.mock(DocumentNumberService.class),
            org.mockito.Mockito.mock(PeriodLockService.class), 1, "Asia/Kolkata");
    }

    @Test
    void supplierPaymentReportPassesDateBoundsToTheQuery() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 5);
        when(repository.query(anyString(), org.mockito.ArgumentMatchers.<CommercialRowMapper<com.ricemill.commercial.finance.dto.PaymentSummary>>any(),
            any(Object[].class))).thenReturn(List.of());

        service.supplierPayments(from, to, 1000);

        ArgumentCaptor<String> queryKey = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(repository).query(queryKey.capture(), org.mockito.ArgumentMatchers.<CommercialRowMapper<com.ricemill.commercial.finance.dto.PaymentSummary>>any(),
            arguments.capture());
        assertTrue(FinanceSqlCatalog.sql(queryKey.getValue()).contains("p.payment_date >= ?"));
        assertTrue(FinanceSqlCatalog.sql(queryKey.getValue()).contains("p.payment_date <= ?"));
        assertEquals(List.of(1L, from, from, to, to, 1000), List.of(arguments.getValue()));
    }

    @Test
    void brokerPaymentReportRejectsReversedDateBounds() {
        LocalDate from = LocalDate.of(2026, 11, 5);
        LocalDate to = LocalDate.of(2026, 11, 1);

        assertThrows(ResponseStatusException.class, () -> service.brokerPayments(from, to, 1000));
    }

    @Test
    void customerReceiptReportPassesDateBoundsToTheQuery() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 5);
        when(repository.query(anyString(), org.mockito.ArgumentMatchers.<CommercialRowMapper<com.ricemill.commercial.finance.dto.PaymentSummary>>any(),
            any(Object[].class))).thenReturn(List.of());

        service.customerReceipts(from, to, 1000);

        ArgumentCaptor<String> queryKey = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(repository).query(queryKey.capture(), org.mockito.ArgumentMatchers.<CommercialRowMapper<com.ricemill.commercial.finance.dto.PaymentSummary>>any(),
            arguments.capture());
        assertTrue(FinanceSqlCatalog.sql(queryKey.getValue()).contains("r.receipt_date >= ?"));
        assertTrue(FinanceSqlCatalog.sql(queryKey.getValue()).contains("r.receipt_date <= ?"));
        assertEquals(List.of(1L, from, from, to, to, 1000), List.of(arguments.getValue()));
    }

    @Test
    void cashBookIncludesCustomMillingChargeReceipts() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 5);
        when(repository.query(anyString(), org.mockito.ArgumentMatchers.<CommercialRowMapper<com.ricemill.commercial.finance.dto.CashBookEntry>>any(),
            any(Object[].class))).thenReturn(List.of());

        service.cashBook(from, to, 1000);

        ArgumentCaptor<String> queryKey = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(repository).query(queryKey.capture(), org.mockito.ArgumentMatchers.<CommercialRowMapper<com.ricemill.commercial.finance.dto.CashBookEntry>>any(),
            arguments.capture());
        assertTrue(FinanceSqlCatalog.sql(queryKey.getValue()).contains("'CMR_CHARGE_RECEIPT'"));
        assertTrue(FinanceSqlCatalog.sql(queryKey.getValue()).contains("FROM cmr_charge_receipts"));
        assertEquals(List.of(1L, 1L, 1L, 1L, 1L, from, to, 1000), List.of(arguments.getValue()));
    }
}
