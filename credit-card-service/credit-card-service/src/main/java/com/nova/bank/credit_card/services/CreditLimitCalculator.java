package com.nova.bank.credit_card.services;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CreditLimitCalculator {
    private static final BigDecimal MONTHLY_INCOME_MULTIPLIER = new BigDecimal("3");
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private CreditLimitCalculator() {
    }

    public static BigDecimal calculate(BigDecimal monthlyIncome, BigDecimal monthlyObligations, BigDecimal productMinimum, BigDecimal productMaximum) {
        if (monthlyIncome == null || monthlyIncome.signum() <= 0 || monthlyObligations == null || monthlyObligations.signum() < 0 || productMinimum == null || productMinimum.signum() <= 0 || productMaximum == null || productMaximum.compareTo(productMinimum) < 0) {
            throw new IllegalArgumentException("Income, obligations, and product limits must be valid");
        }

        BigDecimal disposableIncome = monthlyIncome.subtract(monthlyObligations).max(ZERO);
        BigDecimal calculatedLimit = disposableIncome.multiply(MONTHLY_INCOME_MULTIPLIER).min(productMaximum).setScale(2, RoundingMode.HALF_UP);
        if (calculatedLimit.compareTo(productMinimum) < 0) {
            throw new IllegalArgumentException("Monthly income after obligations is too low to qualify for this card's minimum credit limit");
        }
        return calculatedLimit;
    }
}
