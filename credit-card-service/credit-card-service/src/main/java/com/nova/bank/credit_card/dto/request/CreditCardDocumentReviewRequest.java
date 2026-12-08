package com.nova.bank.credit_card.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreditCardDocumentReviewRequest(
        @NotNull Boolean verified,
        @Size(max = 1000) String reviewNotes
) {
}
