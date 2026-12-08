package com.nova.bank.credit_card.dto.request;

import com.nova.bank.credit_card.enums.CreditCardReviewDecision;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreditCardReviewRequest(
        @NotNull
        CreditCardReviewDecision decision,
        Boolean kycVerified,
        Boolean incomeVerified,
        @Min(300)
        @Max(900)
        Integer creditScore,
        @Size(max = 100)
        String bureauProvider,
        @Size(max = 2000)
        String bureauSummary,
        @Size(max = 30)

        String riskCategory,
        @Size(max = 2000)
        String notes
) {
}
