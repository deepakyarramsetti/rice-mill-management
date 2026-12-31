package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentSummary(long id, long partyId, String paymentNumber, String partyName, LocalDate paymentDate,
                             BigDecimal amount, String paymentMode, String referenceNumber,
                             BigDecimal allocatedAmount, BigDecimal unallocatedAmount) {}
