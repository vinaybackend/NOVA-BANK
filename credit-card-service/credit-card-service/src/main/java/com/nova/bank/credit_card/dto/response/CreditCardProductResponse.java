package com.nova.bank.credit_card.dto.response;

import com.nova.bank.credit_card.enums.ProductTier;

import java.math.BigDecimal;

public record CreditCardProductResponse(

        Long id,

        String productCode,

        String productName,

        String description,

        ProductTier productTier,

        BigDecimal minMonthlyIncome,

        BigDecimal minCreditLimit,

        BigDecimal maxCreditLimit,

        BigDecimal annualInterestRate,

        BigDecimal joiningFee,

        BigDecimal annualFee,

        Integer minAge,

        Integer maxAge,

        boolean active

) {
}