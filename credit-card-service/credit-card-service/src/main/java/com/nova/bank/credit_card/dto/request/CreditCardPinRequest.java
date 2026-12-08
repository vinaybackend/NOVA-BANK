package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreditCardPinRequest(
        @Pattern(regexp = "[0-9]{4}", message = "Card PIN must be exactly 4 digits")
        String currentPin,
        @NotBlank
        @Pattern(regexp = "[0-9]{4}", message = "Card PIN must be exactly 4 digits")
        String newPin
) {
}
