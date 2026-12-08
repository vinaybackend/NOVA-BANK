package com.nova.bank.credit_card.services;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

final class CreditCardRepaymentCalculator {
    private static final BigDecimal MONTHS_PER_YEAR = new BigDecimal("1200");

    private CreditCardRepaymentCalculator() {
    }

    static BigDecimal monthlyInstallment(BigDecimal principal, BigDecimal annualRate, int months) {
        BigDecimal monthlyRate = annualRate.divide(MONTHS_PER_YEAR, 16, RoundingMode.HALF_UP);
        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        MathContext context = MathContext.DECIMAL128;
        BigDecimal factor = BigDecimal.ONE.add(monthlyRate).pow(months, context);
        return principal.multiply(monthlyRate, context).multiply(factor, context)
                .divide(factor.subtract(BigDecimal.ONE, context), 2, RoundingMode.HALF_UP);
    }

    static BigDecimal totalPayable(BigDecimal principal, BigDecimal annualRate,
                                   BigDecimal monthlyInstallment, int months) {
        return annualRate.signum() == 0
                ? principal
                : monthlyInstallment.multiply(BigDecimal.valueOf(months)).setScale(2, RoundingMode.HALF_UP);
    }
}
