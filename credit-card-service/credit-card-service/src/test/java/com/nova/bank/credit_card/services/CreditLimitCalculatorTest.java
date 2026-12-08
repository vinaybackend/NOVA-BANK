package com.nova.bank.credit_card.services;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreditLimitCalculatorTest {

    @Test
    void calculatesThreeTimesDisposableMonthlyIncome() {
        BigDecimal limit = CreditLimitCalculator.calculate(
                new BigDecimal("80000.00"),
                new BigDecimal("20000.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("500000.00"));

        assertEquals(new BigDecimal("180000.00"), limit);
    }

    @Test
    void capsCalculatedLimitAtProductMaximum() {
        BigDecimal limit = CreditLimitCalculator.calculate(
                new BigDecimal("200000.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("250000.00"));

        assertEquals(new BigDecimal("250000.00"), limit);
    }

    @Test
    void rejectsIncomeThatCannotSupportProductMinimum() {
        assertThrows(IllegalArgumentException.class, () -> CreditLimitCalculator.calculate(
                new BigDecimal("20000.00"),
                new BigDecimal("18000.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("250000.00")));
    }
}
