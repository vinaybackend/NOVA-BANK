package com.nova.bank.credit_card.dto.response;

import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CreditCardApplicationResponse(

        Long id,

        String applicationReference,

        Long productId,

        String productCode,

        String productName,

        BigDecimal productMinCreditLimit,
        BigDecimal productMaxCreditLimit,
        BigDecimal joiningFee,
        BigDecimal annualFee,
        BigDecimal annualInterestRate,

        CreditCardApplicationStatus status,

        LocalDateTime createdAt,

        String cardReference,

        String maskedCardNumber,

        BigDecimal systemCalculatedCreditLimit,
        java.math.BigDecimal creditLimit,

        java.math.BigDecimal outstandingAmount,

        java.math.BigDecimal availableCredit,

        boolean cardActive,
        boolean cardPinConfigured,

        LocalDate expiryDate,

        String customerIdentifier,
        String customerName,
        String customerEmail,
        String customerMobile,
        LocalDate dateOfBirth,
        String employmentType,
        String employerOrBusinessName,
        String jobTitle,
        String department,
        String officeOrBusinessAddress,
        Integer workExperienceYears,
        String businessType,
        BigDecimal annualBusinessTurnover,
        BigDecimal annualBusinessIncome,
        BigDecimal monthlyNetIncome,
        BigDecimal existingMonthlyEmi,
        BigDecimal monthlyCreditCardObligation,
        Integer existingCreditCardCount,
        BigDecimal existingCreditCardOutstanding,
        BigDecimal otherMonthlyObligations,
        String currentAddress,
        String permanentAddress,
        String city,
        String state,
        String pinCode,
        String residenceType,
        Integer yearsAtCurrentResidence,
        boolean termsAccepted,
        boolean creditBureauConsent,
        boolean verificationConsent,
        boolean kycVerified,
        boolean incomeVerified,
        Integer creditScore,
        String bureauProvider,
        String bureauSummary,
        String riskCategory,
        String reviewNotes,
        String rejectionReason,
        LocalDateTime offerAcceptedAt,
        String cardAccountReference,
        String deliveryCarrier,
        String deliveryTrackingReference,
        LocalDateTime dispatchedAt,
        LocalDateTime deliveredAt

) {
}
