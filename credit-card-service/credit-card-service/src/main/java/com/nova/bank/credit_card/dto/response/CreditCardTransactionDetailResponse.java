package com.nova.bank.credit_card.dto.response;

import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CreditCardTransactionDetailResponse(
        Long transactionId,
        String transactionReference,
        CreditCardTransactionType transactionType,
        CreditCardTransactionStatus transactionStatus,
        BigDecimal amount,
        String merchantName,
        String merchantCategory,
        LocalDateTime transactionAt,
        BigDecimal cashAdvancePrincipal,
        BigDecimal cashAdvanceFee,
        String destinationAccountLast4,
        Integer emiMonths,
        BigDecimal emiInterestRate,
        BigDecimal emiPrincipal,
        Long repaymentPlanId,
        boolean convertedToEmi,
        int rewardPoints,
        boolean unauthorized,
        Long applicationId,
        String applicationReference,
        String customerIdentifier,
        String customerName,
        String customerEmail,
        String customerMobile,
        String cardReference,
        String maskedCardNumber,
        String productName,
        CreditCardApplicationStatus cardStatus,
        boolean cardActive,
        LocalDate expiryDate,
        BigDecimal creditLimit,
        BigDecimal outstandingAmount,
        BigDecimal availableCredit,
        BigDecimal productAnnualInterestRate
) {
}
