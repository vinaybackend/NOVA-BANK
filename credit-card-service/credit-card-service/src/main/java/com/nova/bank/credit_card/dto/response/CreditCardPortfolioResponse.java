package com.nova.bank.credit_card.dto.response;

import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreditCardPortfolioResponse(
        Long applicationId,
        String applicationReference,
        String customerIdentifier,
        String customerName,
        String maskedCardNumber,
        String productName,
        CreditCardApplicationStatus status,
        BigDecimal creditLimit,
        BigDecimal outstandingAmount,
        BigDecimal availableCredit,
        BigDecimal annualInterestRate,
        BigDecimal nextEmiAmount,
        Integer installmentsRemaining,
        LocalDate nextDueDate
) {
}
