package com.nova.bank.credit_card.dto.request;
import com.nova.bank.credit_card.enums.ProductTier;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreditCardProductCreateRequest(

        @NotBlank
        @Size(max = 100)
        String productName,

        @Size(max = 500)
        String description,

        @NotNull
        ProductTier productTier,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal minMonthlyIncome,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal minCreditLimit,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal maxCreditLimit,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("100.00")
        BigDecimal annualInterestRate,

        @NotNull
        @DecimalMin("0.00")
        BigDecimal joiningFee,

        @NotNull
        @DecimalMin("0.00")
        BigDecimal annualFee,

        @NotNull
        @Min(18)
        @Max(100)
        Integer minAge,

        @NotNull
        @Min(18)
        @Max(100)
        Integer maxAge

) {
}
