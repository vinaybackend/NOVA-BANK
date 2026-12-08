package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreditCardCashAdvanceRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{36}"
        String operationId,
        @NotBlank @Size(min = 8, max = 20)
        String destinationAccountNumber,
        @NotNull @Positive @Digits(integer = 13, fraction = 2)
        BigDecimal amount,
        @NotNull
        @PositiveOrZero
        @Digits(integer = 13, fraction = 2) BigDecimal quotedFee,
        @NotBlank
        @Pattern(regexp = "[0-9]{4}", message = "Card PIN must be exactly 4 digits")
        String pin
) {
}
