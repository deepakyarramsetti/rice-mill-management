package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DeliveryView(
    long id, String deliveryNumber, LocalDate deliveryDate, long agreementId,
    String agreementNumber, String ownerName, String receiptReference, String remarks, BigDecimal quantityKg
) {}
