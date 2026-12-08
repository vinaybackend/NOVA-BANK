package com.nova.bank.credit_card.dto.response;

import java.math.BigDecimal;

public record AccountCashAdvanceResponse(
        String accountNumber,
        String customerId,
        String currency,
        BigDecimal balance
) {
}
