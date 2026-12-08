package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.*;

public record CreditCardDisputeRequest(
        @NotNull
        Long transactionId,
        @NotBlank @Size(max=100)
        String reason,
        @NotBlank @Size(max=2000)
        String description
) {

}

