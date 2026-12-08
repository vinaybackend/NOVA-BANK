package com.nova.bank.credit_card.clients;

import java.math.BigDecimal;

public record AccountCardPaymentResponse(
        String accountNumber,
        String customerId,
        String currency,
        BigDecimal balance
) {
}
