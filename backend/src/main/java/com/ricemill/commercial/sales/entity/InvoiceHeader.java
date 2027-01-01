package com.ricemill.commercial.sales.entity;

import java.time.LocalDate;

public record InvoiceHeader(long id, String invoiceNumber, String status, long dispatchId,
                            LocalDate dispatchDate, long customerId, String customerGstin,
                            String customerStateCode, String millStateCode, String remarks) {}
