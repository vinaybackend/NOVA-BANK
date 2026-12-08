package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CardDeliveryUpdateRequest(
        @NotBlank @Size(max = 100)
        String deliveryReference
) {
}
