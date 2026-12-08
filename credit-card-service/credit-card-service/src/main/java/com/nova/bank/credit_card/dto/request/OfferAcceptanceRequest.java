package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.AssertTrue;

public record OfferAcceptanceRequest(
        @AssertTrue(message = "You must accept the credit card offer terms")
        boolean accepted
) {
}
