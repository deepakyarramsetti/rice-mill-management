package com.ricemill.commercial.finance.service;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.commercial.finance.repository.FinanceRepository;
import com.ricemill.commercial.finance.repository.FinanceSqlCatalog;
import com.ricemill.commercial.persistence.CommercialRowMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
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
class GstReportTest {
    @Mock private FinanceRepository repository;
    private FinanceService service;

    @BeforeEach
    void setUp() {
        service = new FinanceService(repository, org.mockito.Mockito.mock(DocumentNumberService.class),
            org.mockito.Mockito.mock(PeriodLockService.class), 7, "Asia/Kolkata");
    }

    @Test
    void gstReportSeparatesPeriodInvoicesAndCreditNotesAndReturnsNetTotals() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        com.ricemill.commercial.finance.entity.GstTotals totals = new com.ricemill.commercial.finance.entity.GstTotals(2, new BigDecimal("900.0000"),
            new BigDecimal("45.0000"), new BigDecimal("45.0000"), BigDecimal.ZERO, new BigDecimal("990.0000"));
        com.ricemill.commercial.finance.dto.GstReportLine invoice = new com.ricemill.commercial.finance.dto.GstReportLine("INVOICE", "INV-1", null,
            from, "Customer", "29ABCDE1234F1Z5", "B2B", "29", "100630", new BigDecimal("100"),
            new BigDecimal("10"), new BigDecimal("1000"), new BigDecimal("50"), new BigDecimal("50"),
            BigDecimal.ZERO, new BigDecimal("1100"));
        when(repository.queryForObject(anyString(), any(CommercialRowMapper.class), any(Object[].class))).thenReturn(totals);
        when(repository.query(anyString(), any(CommercialRowMapper.class), any(Object[].class))).thenReturn(List.of(invoice));

        com.ricemill.commercial.finance.dto.GstReport report = service.gstReport(from, to, 5000);

        assertEquals(2, report.lineCount());
        assertEquals(new BigDecimal("900.0000"), report.taxableAmount());
        assertEquals(new BigDecimal("45.0000"), report.cgstAmount());
        assertEquals(new BigDecimal("45.0000"), report.sgstAmount());
        assertEquals(1, report.lines().size());
        ArgumentCaptor<String> queryKey = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> arguments = ArgumentCaptor.forClass(Object[].class);
        verify(repository).queryForObject(queryKey.capture(), any(CommercialRowMapper.class), arguments.capture());
        String totalsSql = FinanceSqlCatalog.sql(queryKey.getValue());
        assertTrue(totalsSql.contains("i.invoice_date >= ? AND i.invoice_date <= ?"));
        assertTrue(totalsSql.contains("r.return_date >= ? AND r.return_date <= ?"));
        assertTrue(totalsSql.contains("THEN 'B2C' ELSE 'B2B' END AS supply_type"));
        assertTrue(totalsSql.contains("-rl.taxable_amount"));
        assertTrue(totalsSql.contains("-rl.cgst_amount"));
        assertEquals(Arrays.asList(7L, from, to, 7L, from, to), Arrays.asList(arguments.getValue()));

        ArgumentCaptor<Object[]> lineArguments = ArgumentCaptor.forClass(Object[].class);
        verify(repository).query(anyString(), any(CommercialRowMapper.class), lineArguments.capture());
        assertEquals(Arrays.asList(7L, from, to, 7L, from, to, 5000), Arrays.asList(lineArguments.getValue()));
    }

    @Test
    void gstReportRequiresAValidDateRangeBeforeQuerying() {
        LocalDate from = LocalDate.of(2026, 11, 30);
        LocalDate to = LocalDate.of(2026, 11, 1);

        assertThrows(ResponseStatusException.class, () -> service.gstReport(from, to, 5000));
        assertThrows(ResponseStatusException.class, () -> service.gstReport(null, to, 5000));
    }
}
