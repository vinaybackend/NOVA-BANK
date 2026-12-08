package com.nova.bank.credit_card.dto.response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
public record CreditCardStatementResponse(Long id,Long applicationId,LocalDate periodStart,LocalDate periodEnd,BigDecimal openingBalance,BigDecimal totalPurchases,BigDecimal totalPayments,BigDecimal closingBalance,BigDecimal minimumDue,LocalDate paymentDueDate,LocalDateTime generatedAt) {}

