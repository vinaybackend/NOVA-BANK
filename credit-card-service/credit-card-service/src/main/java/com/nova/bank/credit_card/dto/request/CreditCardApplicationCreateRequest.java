package com.nova.bank.credit_card.dto.request;
import com.nova.bank.credit_card.enums.EmploymentType;
import com.nova.bank.credit_card.enums.ResidenceType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreditCardApplicationCreateRequest(

        @NotNull
        long productId,

        @Past
        LocalDate dateOfBirth,

        @NotNull
        EmploymentType employmentType,

        @NotBlank
        @Size(max = 150)
        String employerOrBusinessName,

        @Size(max = 100)
        String jobTitle,

        @DecimalMin("0.01")
        @DecimalMax("9999999999999.99")
        @Digits(integer = 13, fraction = 2)
        BigDecimal monthlyNetIncome,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("9999999999999.99")
        @Digits(integer = 13, fraction = 2)
        BigDecimal existingMonthlyEmi,

        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("9999999999999.99")
        @Digits(integer = 13, fraction = 2)
        BigDecimal monthlyCreditCardObligation,

        @Size(max = 200)
        String currentAddress,
        @Size(max = 200)

        String permanentAddress,
        @Size(max = 100)
        String city,
        @Size(max = 100)
        String state,
        @Pattern(regexp = "^[0-9]{4,10}$")
        String pinCode,
        @NotNull
        ResidenceType residenceType,
        @NotNull
        @Min(0)
        @Max(80)
        Integer yearsAtCurrentResidence,

        @Size(max = 100)
        String department,
        @Size(max = 200)
        String officeOrBusinessAddress,
        @Min(0) @Max(80)
        Integer workExperienceYears,
        @Size(max = 100)
        String businessType,
        @DecimalMin("0.01")
        @DecimalMax("9999999999999.99")
        @Digits(integer = 13, fraction = 2)
        BigDecimal annualBusinessTurnover,
        @DecimalMin("0.01")
        @DecimalMax("9999999999999.99")
        @Digits(integer = 13, fraction = 2)
        BigDecimal annualBusinessIncome,

        @NotNull
        @Min(0)
        @Max(50)
        Integer existingCreditCardCount,
        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("9999999999999.99")
        @Digits(integer = 13, fraction = 2)
        BigDecimal existingCreditCardOutstanding,
        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("9999999999999.99")
        @Digits(integer = 13, fraction = 2)
        BigDecimal otherMonthlyObligations,

        @AssertTrue(message = "Terms and conditions must be accepted")
        boolean termsAccepted,
        @AssertTrue(message = "Credit bureau consent is required")
        boolean creditBureauConsent,
        @AssertTrue(message = "Verification consent is required")
        boolean verificationConsent
) {
    @AssertTrue(message = "Salaried applicants need positive monthly income; self-employed applicants need positive annual turnover and annual income")
    public boolean hasIncomeForEmploymentType() {
        if (employmentType == EmploymentType.SALARIED) {
            return monthlyNetIncome != null && monthlyNetIncome.signum() > 0;
        }
        return annualBusinessTurnover != null && annualBusinessTurnover.signum() > 0
                && annualBusinessIncome != null && annualBusinessIncome.signum() > 0;
    }

    @AssertTrue(message = "Business type is required for self-employed applicants")
    public boolean hasBusinessTypeForEmploymentType() {
        return employmentType != EmploymentType.SELF_EMPLOYED
                || businessType != null && !businessType.isBlank();
    }
}
