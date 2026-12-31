package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record BrokerCommissionData(String basis, BigDecimal rate, BigDecimal calculationBase,
                                    BigDecimal amount, String status) {}
