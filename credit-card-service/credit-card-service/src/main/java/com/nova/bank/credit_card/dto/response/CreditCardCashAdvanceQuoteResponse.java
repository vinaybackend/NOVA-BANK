package com.nova.bank.credit_card.dto.response;

import java.math.BigDecimal;

public record CreditCardCashAdvanceQuoteResponse(
        BigDecimal principal,
        BigDecimal fee,
        BigDecimal totalCreditUsed,
        BigDecimal availableCreditAfterAdvance,
        BigDecimal feeRate,
        BigDecimal minimumFee
) {
}
