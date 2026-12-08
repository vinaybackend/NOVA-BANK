package com.nova.bank.credit_card.dto.request;

import com.nova.bank.credit_card.enums.CreditCardPaymentMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreditCardPaymentRequest(
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9-]{36}") String operationId,
        @NotBlank
        @Pattern(regexp = "[0-9 ]{16,19}") String cardNumber,
        @NotBlank
        @Size(min = 8, max = 20) String sourceAccountNumber,
        @NotNull CreditCardPaymentMode mode,
        Integer emiMonths
) {
}
