package com.ricemill.reporting.registers.service;

import com.ricemill.reporting.registers.dto.RegisterFilters;
import com.ricemill.reporting.registers.dto.RegisterPage;
import com.ricemill.reporting.registers.dto.RegisterOptions;
import com.ricemill.reporting.registers.dto.RegisterRow;
import com.ricemill.reporting.registers.dto.RegisterTotals;
import com.ricemill.reporting.registers.dto.RegisterType;
import com.ricemill.reporting.registers.repository.RegistersRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistersService {
    private static final int MAX_PAGE_SIZE = 200;
    private static final String[] HEADERS = {
        "Date", "Document", "Party", "Product", "Warehouse", "Quantity", "Unit", "Amount",
        "Status", "Invoice status", "Opening quantity", "Inward quantity", "Outward quantity", "Closing quantity"
    };
    private final RegistersRepository repository;
    private final long millId;

    public RegistersService(RegistersRepository repository,
                            @Value("${ricemill.single-mill-id:1}") long millId) {
        this.repository = repository;
        this.millId = millId;
    }

    @Transactional(readOnly = true)
    public RegisterPage page(RegisterType type, RegisterFilters filters) {
        validateFilters(filters);
        List<RegisterRow> rows = repository.findRows(millId, type, filters, false);
        long total = repository.count(millId, type, filters);
        RegisterTotals totals = repository.totals(millId, type, filters);
        return new RegisterPage(type, rows, filters.page(), filters.size(), total,
            total == 0 ? 0 : (int) Math.ceil((double) total / filters.size()), totals);
    }

    @Transactional(readOnly = true)
    public RegisterOptions options(RegisterType type) {
        return repository.options(millId, type);
    }

    @Transactional(readOnly = true)
    public byte[] export(RegisterType type, RegisterFilters filters) {
        validateFilters(filters);
        List<RegisterRow> rows = repository.findRows(millId, type, filters, true);
        RegisterTotals totals = repository.totals(millId, type, filters);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(type.name().toLowerCase());
            Row header = sheet.createRow(0);
            for (int column = 0; column < HEADERS.length; column++) setText(header.createCell(column), HEADERS[column]);
            for (int index = 0; index < rows.size(); index++) {
                writeRow(sheet.createRow(index + 1), rows.get(index));
            }
            writeTotals(sheet.createRow(rows.size() + 1), totals);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create register export.", exception);
        }
    }

    private void validateFilters(RegisterFilters filters) {
        if (filters.page() < 0 || filters.size() < 1 || filters.size() > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Page must be non-negative and page size must be between 1 and 200.");
        }
        LocalDate from = filters.fromDate();
        LocalDate to = filters.toDate();
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
        }
        if (positiveOrNull(filters.partyId()) == null && filters.partyId() != null
            || positiveOrNull(filters.productId()) == null && filters.productId() != null
            || positiveOrNull(filters.warehouseId()) == null && filters.warehouseId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filter identifiers must be positive.");
        }
    }

    private Long positiveOrNull(Long value) {
        return value == null || value > 0 ? value : null;
    }

    private void writeRow(Row row, RegisterRow value) {
        setText(row.createCell(0), value.date() == null ? null : value.date().toString());
        setText(row.createCell(1), value.documentNumber());
        setText(row.createCell(2), value.partyName());
        setText(row.createCell(3), value.productName());
        setText(row.createCell(4), value.warehouseName());
        setNumber(row.createCell(5), value.quantity());
        setText(row.createCell(6), value.unit());
        setNumber(row.createCell(7), value.amount());
        setText(row.createCell(8), value.status());
        setText(row.createCell(9), value.invoiceStatus());
        setNumber(row.createCell(10), value.openingQuantity());
        setNumber(row.createCell(11), value.inwardQuantity());
        setNumber(row.createCell(12), value.outwardQuantity());
        setNumber(row.createCell(13), value.closingQuantity());
    }

    private void writeTotals(Row row, RegisterTotals totals) {
        setText(row.createCell(0), "Filtered total");
        setNumber(row.createCell(2), BigDecimal.valueOf(totals.records()));
        setNumber(row.createCell(5), totals.quantity());
        setNumber(row.createCell(7), totals.amount());
        setNumber(row.createCell(10), totals.openingQuantity());
        setNumber(row.createCell(11), totals.inwardQuantity());
        setNumber(row.createCell(12), totals.outwardQuantity());
        setNumber(row.createCell(13), totals.closingQuantity());
    }

    private void setText(org.apache.poi.ss.usermodel.Cell cell, String value) {
        if (value == null) return;
        String safe = value.stripLeading();
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) value = "'" + value;
        cell.setCellValue(value);
    }

    private void setNumber(org.apache.poi.ss.usermodel.Cell cell, BigDecimal value) {
        if (value != null) cell.setCellValue(value.doubleValue());
    }
}
