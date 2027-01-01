package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceDetail(long id, String invoiceNumber, LocalDate invoiceDate, String customerName,
                            String customerGstin, String customerStateCode, String millStateCode,
                            BigDecimal subtotalAmount, BigDecimal discountAmount, BigDecimal taxableAmount,
                            BigDecimal cgstAmount, BigDecimal sgstAmount, BigDecimal igstAmount,
                            BigDecimal roundOffAmount, BigDecimal totalAmount, long dispatchId, String dispatchNumber,
                            String vehicleNumber, String ewayBillNumber, String status, String remarks,
                            List<InvoiceDetailLine> lines, InvoicePrintDetails printDetails, String amountInWords) {
    public InvoiceDetail withLines(List<InvoiceDetailLine> values) {
        return new InvoiceDetail(id, invoiceNumber, invoiceDate, customerName, customerGstin, customerStateCode,
            millStateCode, subtotalAmount, discountAmount, taxableAmount, cgstAmount, sgstAmount, igstAmount,
            roundOffAmount, totalAmount, dispatchId, dispatchNumber, vehicleNumber, ewayBillNumber,
            status, remarks, values, printDetails, amountInWords);
    }
}
