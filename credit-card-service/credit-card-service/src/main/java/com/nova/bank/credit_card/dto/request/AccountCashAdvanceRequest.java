package com.nova.bank.credit_card.dto.request;

import java.math.BigDecimal;

public record AccountCashAdvanceRequest(
        String operationId,
        String customerId,
        String accountNumber,
        BigDecimal amount,
        BigDecimal fee
) {
}
