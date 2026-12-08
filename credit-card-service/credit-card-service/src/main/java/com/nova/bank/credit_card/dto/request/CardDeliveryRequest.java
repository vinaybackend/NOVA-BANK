package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CardDeliveryRequest(
        @NotBlank @Size(max = 100)
        String carrier,
        @NotBlank @Size(max = 100)
        String trackingReference
) {
}
