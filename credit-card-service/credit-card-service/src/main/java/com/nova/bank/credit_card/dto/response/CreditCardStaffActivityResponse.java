package com.nova.bank.credit_card.dto.response;

import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CreditCardStaffActivityResponse(
        Long transactionId,
        String transactionReference,
        Long applicationId,
        String applicationReference,
        String customerIdentifier,
        String cardReference,
        String maskedCardNumber,
        String productName,
        CreditCardApplicationStatus cardStatus,
        BigDecimal creditLimit,
        BigDecimal outstandingAmount,
        BigDecimal availableCredit,
        LocalDate expiryDate,
        CreditCardTransactionType transactionType,
        CreditCardTransactionStatus transactionStatus,
        BigDecimal amount,
        BigDecimal cashAdvancePrincipal,
        BigDecimal cashAdvanceFee,
        String destinationAccountLast4,
        String merchantName,
        String merchantCategory,
        LocalDateTime transactionAt
) {
}
