package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreditCardPurchaseRequest(
        @NotNull
        @DecimalMin("0.01")
        @Digits(integer=13, fraction=2)
        BigDecimal amount,
        @NotBlank
        @Size(max=150)
        String merchantName,
        @Size(max=100)
        String merchantCategory,
        @Min(0)
        @Max(60)
        Integer emiMonths,
        @NotBlank
        @Pattern(regexp = "[0-9]{4}", message = "Card PIN must be exactly 4 digits")
        String pin
) {}
