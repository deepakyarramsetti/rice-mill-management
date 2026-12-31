package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record GstReport(LocalDate fromDate, LocalDate toDate, long lineCount, BigDecimal taxableAmount,
                        BigDecimal cgstAmount, BigDecimal sgstAmount, BigDecimal igstAmount,
                        BigDecimal totalAmount, List<GstReportLine> lines) {}
