package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreditCardInterestRateUpdateRequest(
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal annualInterestRate
) {
}
