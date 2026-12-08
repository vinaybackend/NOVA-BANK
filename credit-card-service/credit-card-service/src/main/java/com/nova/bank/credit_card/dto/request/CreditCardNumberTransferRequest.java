package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreditCardNumberTransferRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{36}") String operationId,
        @NotBlank @Pattern(regexp = "[0-9 ]{16,19}") String cardNumber,
        @NotBlank @Size(min = 8, max = 20) String destinationAccountNumber,
        @NotNull
        @Positive
        @Digits(integer = 13, fraction = 2) BigDecimal amount,
        @NotBlank
        @Pattern(regexp = "[0-9]{4}") String pin
) {
}
