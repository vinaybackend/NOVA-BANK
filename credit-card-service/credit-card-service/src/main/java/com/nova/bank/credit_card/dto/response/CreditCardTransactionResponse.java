package com.nova.bank.credit_card.dto.response;

import com.nova.bank.credit_card.enums.CreditCardTransactionStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreditCardTransactionResponse(
        Long id,
        String transactionReference,
        Long applicationId,
        CreditCardTransactionType transactionType,
        CreditCardTransactionStatus status,
        BigDecimal amount,
        String merchantName,
        String merchantCategory,
        Integer emiMonths,
        boolean convertedToEmi,
        int rewardPoints,
        boolean unauthorized,
        LocalDateTime transactionAt,
        BigDecimal cashAdvancePrincipal,
        BigDecimal cashAdvanceFee,
        String destinationAccountLast4
) {}
