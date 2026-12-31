package com.ricemill.commercial.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BrokerPayment(String number, long brokerId, LocalDate paymentDate, BigDecimal amount) {}
