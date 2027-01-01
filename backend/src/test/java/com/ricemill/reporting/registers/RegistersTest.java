package com.ricemill.reporting.registers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ricemill.reporting.registers.controller.RegistersController;
import com.ricemill.reporting.registers.dto.RegisterFilters;
import com.ricemill.reporting.registers.dto.RegisterRow;
import com.ricemill.reporting.registers.dto.RegisterStockMath;
import com.ricemill.reporting.registers.dto.RegisterTotals;
import com.ricemill.reporting.registers.dto.RegisterType;
import com.ricemill.reporting.registers.repository.RegistersRepository;
import com.ricemill.reporting.registers.service.RegistersService;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class RegistersTest {
    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void stockClosingEqualsOpeningPlusInwardMinusOutward() {
        BigDecimal opening = new BigDecimal("125.5000");
        BigDecimal inward = new BigDecimal("40.2500");
        BigDecimal outward = new BigDecimal("32.7500");

        assertEquals(new BigDecimal("133.0000"), RegisterStockMath.closing(opening, inward, outward));
    }

    @Test
    void excelExportWritesFormulaLikeMasterDataAsText() throws Exception {
        RegistersRepository repository = mock(RegistersRepository.class);
        RegisterFilters filters = new RegisterFilters(null, null, null, null, null, 0, 1);
        RegisterRow row = new RegisterRow(LocalDate.of(2025, 1, 2), "PUR-1", "=1+1",
            "Paddy", "Main", BigDecimal.ONE, "kg", BigDecimal.TEN, "COMPLETED",
            null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        when(repository.findRows(1, RegisterType.PURCHASES, filters, true)).thenReturn(List.of(row));
        when(repository.totals(1, RegisterType.PURCHASES, filters))
            .thenReturn(new RegisterTotals(1, BigDecimal.ONE, BigDecimal.TEN,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
        RegistersService service = new RegistersService(repository, 1);

        byte[] workbookBytes = service.export(RegisterType.PURCHASES, filters);

        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(workbookBytes))) {
            var partyCell = workbook.getSheetAt(0).getRow(1).getCell(2);
            assertEquals("STRING", partyCell.getCellType().name());
            assertEquals("'=1+1", partyCell.getStringCellValue());
        }
    }

    @Test
    void exportRequiresPermissionForRequestedRegister() {
        RegistersService service = mock(RegistersService.class);
        RegistersController controller = new RegistersController(service);
        var authentication = new UsernamePasswordAuthenticationToken("reader", "n/a",
            List.of(new SimpleGrantedAuthority("SALES_VIEW")));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertThrows(AccessDeniedException.class, () ->
            controller.export("purchases", null, null, null, null, null));
    }

    @Test
    void salesTotalsFilterValueToPostedInvoicesAcrossTheWholeFilteredResult() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        when(jdbc.queryForMap(anyString(), any(MapSqlParameterSource.class))).thenReturn(Map.of(
            "records", 3L,
            "amount", new BigDecimal("425.00"),
            "quantity", new BigDecimal("28.0000"),
            "opening_quantity", BigDecimal.ZERO,
            "inward_quantity", BigDecimal.ZERO,
            "outward_quantity", BigDecimal.ZERO,
            "closing_quantity", BigDecimal.ZERO
        ));
        RegistersRepository repository = new RegistersRepository(jdbc);

        RegisterTotals totals = repository.totals(1, RegisterType.SALES,
            new RegisterFilters(null, null, null, null, null, 0, 50));

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForMap(sql.capture(), any(MapSqlParameterSource.class));
        assertTrue(sql.getValue().contains("CASE WHEN value_eligible = 1"));
        assertTrue(sql.getValue().contains("CASE WHEN i.status = 'POSTED' THEN 1 ELSE 0 END"));
        assertEquals(3, totals.records());
        assertEquals(new BigDecimal("425.00"), totals.amount());
    }

    @Test
    void registerReadEndpointsDeclareBackendPermissions() throws Exception {
        assertEquals("hasAuthority('PURCHASE_VIEW')",
            RegistersController.class.getMethod("purchases", LocalDate.class, LocalDate.class,
                Long.class, Long.class, Long.class, int.class, int.class)
                .getAnnotation(PreAuthorize.class).value());
        assertEquals("hasAuthority('SALES_VIEW')",
            RegistersController.class.getMethod("sales", LocalDate.class, LocalDate.class,
                Long.class, Long.class, Long.class, int.class, int.class)
                .getAnnotation(PreAuthorize.class).value());
        assertTrue(RegistersController.class.getMethod("stock", LocalDate.class, LocalDate.class,
            Long.class, Long.class, int.class, int.class).isAnnotationPresent(PreAuthorize.class));
        assertEquals("hasAuthority('DISPATCH_VIEW')",
            RegistersController.class.getMethod("outward", LocalDate.class, LocalDate.class,
                Long.class, Long.class, Long.class, int.class, int.class)
                .getAnnotation(PreAuthorize.class).value());
        Assertions.assertEquals("hasAnyAuthority('PURCHASE_VIEW', 'STOCK_VIEW')",
            RegistersController.class.getMethod("inward", LocalDate.class, LocalDate.class,
                Long.class, Long.class, Long.class, int.class, int.class)
                .getAnnotation(PreAuthorize.class).value());
    }
}
