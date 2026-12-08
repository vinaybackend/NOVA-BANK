package com.nova.bank.credit_card.clients;

import java.math.BigDecimal;

public record AccountCardPaymentRequest(
        String operationId,
        String customerId,
        String accountNumber,
        BigDecimal amount
) {
}
