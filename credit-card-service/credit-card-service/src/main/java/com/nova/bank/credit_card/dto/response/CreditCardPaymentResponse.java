package com.nova.bank.credit_card.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreditCardPaymentResponse(
        String transactionReference,
        Long applicationId,
        BigDecimal amountPaid,
        BigDecimal outstandingAmount,
        String maskedCardNumber,
        Integer emiMonths,
        BigDecimal monthlyInstallment,
        Integer installmentsRemaining,
        LocalDate nextDueDate
) {
}
