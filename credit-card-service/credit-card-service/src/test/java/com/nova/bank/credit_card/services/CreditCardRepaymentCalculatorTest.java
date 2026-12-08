package com.nova.bank.credit_card.services;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreditCardRepaymentCalculatorTest {
    @Test
    void calculatesMonthlyInstallmentUsingAnnualRate() {
        BigDecimal installment = CreditCardRepaymentCalculator.monthlyInstallment(
                new BigDecimal("1200.00"), new BigDecimal("12.00"), 12);

        assertEquals(new BigDecimal("106.62"), installment);
        assertEquals(new BigDecimal("1279.44"), CreditCardRepaymentCalculator.totalPayable(
                new BigDecimal("1200.00"), new BigDecimal("12.00"), installment, 12));
    }

    @Test
    void zeroInterestPlanKeepsPrincipalAndRoundsFinalInstallmentUp() {
        BigDecimal principal = new BigDecimal("100.00");
        BigDecimal installment = CreditCardRepaymentCalculator.monthlyInstallment(
                principal, BigDecimal.ZERO, 3);

        assertEquals(new BigDecimal("33.33"), installment);
        assertEquals(principal, CreditCardRepaymentCalculator.totalPayable(
                principal, BigDecimal.ZERO, installment, 3));
        assertEquals(new BigDecimal("33.34"),
                principal.subtract(installment.multiply(new BigDecimal("2"))));
    }
}
