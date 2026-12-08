package com.nova.bank.credit_card.entities;

import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.enums.EmploymentType;
import com.nova.bank.credit_card.enums.ResidenceType;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_card_applications", uniqueConstraints = {@UniqueConstraint(name = "uk_application_reference", columnNames = "application_reference")})
public class CreditCardApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_reference", nullable = false, unique = true)
    private String applicationReference;

    @Column(name = "customer_identifier", nullable = false)
    private String customerIdentifier;

    @Column(name = "customer_name", length = 150)
    private String customerName;

    @Column(name = "customer_email", length = 150)
    private String customerEmail;

    @Column(name = "customer_mobile", length = 20)
    private String customerMobile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private CreditCardProduct creditCardProduct;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmploymentType employmentType;

    @Column(nullable = false)
    private String employerOrBusinessName;

    private String jobTitle;

    @Column(precision = 15, scale = 2)
    private BigDecimal monthlyNetIncome;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal existingMonthlyEmi;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyCreditCardObligation;

    @Column(name = "requested_credit_limit", precision = 15, scale = 2)
    private BigDecimal systemCalculatedCreditLimit;

    @Column(name = "card_pin_hash", length = 100)
    private String cardPinHash;

    @Column(name = "card_pin_failed_attempts")
    private Integer cardPinFailedAttempts = 0;

    @Column(name = "card_pin_locked_until")
    private LocalDateTime cardPinLockedUntil;

    @Column(name = "current_address", length = 200)
    private String currentAddress;

    @Column(name = "permanent_address", length = 200)
    private String permanentAddress;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(name = "pin_code", length = 10)
    private String pinCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "residence_type", length = 30)
    private ResidenceType residenceType;

    @Column(name = "years_at_current_residence")
    private Integer yearsAtCurrentResidence;

    @Column(length = 100)
    private String department;

    @Column(name = "office_or_business_address", length = 200)
    private String officeOrBusinessAddress;

    @Column(name = "work_experience_years")
    private Integer workExperienceYears;

    @Column(name = "business_type", length = 100)
    private String businessType;

    @Column(name = "annual_business_turnover", precision = 15, scale = 2)
    private BigDecimal annualBusinessTurnover;

    @Column(name = "annual_business_income", precision = 15, scale = 2)
    private BigDecimal annualBusinessIncome;

    @Column(name = "existing_credit_card_count")
    private Integer existingCreditCardCount;

    @Column(name = "existing_credit_card_outstanding", precision = 15, scale = 2)
    private BigDecimal existingCreditCardOutstanding;

    @Column(name = "other_monthly_obligations", precision = 15, scale = 2)
    private BigDecimal otherMonthlyObligations;

    @Column(name = "terms_accepted")
    private Boolean termsAccepted = false;

    @Column(name = "credit_bureau_consent")
    private Boolean creditBureauConsent = false;

    @Column(name = "verification_consent")
    private Boolean verificationConsent = false;

    @Column(name = "kyc_verified")
    private Boolean kycVerified = false;

    @Column(name = "income_verified")
    private Boolean incomeVerified = false;

    @Column(name = "credit_score")
    private Integer creditScore;

    @Column(name = "bureau_provider", length = 100)
    private String bureauProvider;

    @Column(name = "bureau_summary", length = 2000)
    private String bureauSummary;

    @Column(name = "risk_category", length = 30)
    private String riskCategory;

    @Column(name = "review_notes", length = 2000)
    private String reviewNotes;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditCardApplicationStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(name = "card_reference", length = 40)
    private String cardReference;

    @Column(name = "masked_card_number", length = 19)
    private String maskedCardNumber;

    @Column(name = "encrypted_card_number", length = 128)
    private String encryptedCardNumber;

    @Column(name = "card_number_fingerprint", length = 64, unique = true)
    private String cardNumberFingerprint;

    @Column(name = "demo_card_number", length = 19)
    private String demoCardNumber;

    @Column(name = "credit_limit", precision = 15, scale = 2)
    private BigDecimal creditLimit;

    @Column(name = "outstanding_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal outstandingAmount = BigDecimal.ZERO;

    @Column(name = "available_credit", precision = 15, scale = 2)
    private BigDecimal availableCredit;

    @Column(name = "pin_set", nullable = false)
    private Boolean pinSet = false;

    @Column(name = "card_active", nullable = false)
    private Boolean cardActive = false;

    @Column(name = "issued_at")
    private LocalDateTime issuedAt;

    @Column(name = "expiry_date")
    private java.time.LocalDate expiryDate;

    @Column(name = "offer_accepted_at")
    private LocalDateTime offerAcceptedAt;

    @Column(name = "card_account_reference", length = 40)
    private String cardAccountReference;

    @Column(name = "delivery_carrier", length = 100)
    private String deliveryCarrier;

    @Column(name = "delivery_tracking_reference", length = 100)
    private String deliveryTrackingReference;

    @Column(name = "dispatched_at")
    private LocalDateTime dispatchedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @PrePersist
    public void onCreate() {

        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

        if (applicationReference == null) {
            applicationReference = "NOVA-CC-APP-" + java.time.Year.now().getValue() + "-"
                    + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        }

        if (status == null) {
            status = CreditCardApplicationStatus.DRAFT;
        }
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public CreditCardApplication setId(Long id) {
        this.id = id;
        return this;
    }

    public String getApplicationReference() {
        return applicationReference;
    }

    public CreditCardApplication setApplicationReference(String applicationReference) {
        this.applicationReference = applicationReference;
        return this;
    }

    public String getCustomerIdentifier() {
        return customerIdentifier;
    }

    public CreditCardApplication setCustomerIdentifier(String customerIdentifier) {
        this.customerIdentifier = customerIdentifier;
        return this;
    }

    public String getCustomerName() {
        return customerName;
    }
    public CreditCardApplication setCustomerName(String value) {
        customerName = value; return this;
    }
    public String getCustomerEmail() {
        return customerEmail;
    }
    public CreditCardApplication setCustomerEmail(String value) {
        customerEmail = value; return this;
    }
    public String getCustomerMobile() {
        return customerMobile;
    }
    public CreditCardApplication setCustomerMobile(String value) {
        customerMobile = value; return this;
    }

    public CreditCardProduct getCreditCardProduct() {

        return creditCardProduct;
    }

    public CreditCardApplication setCreditCardProduct(CreditCardProduct creditCardProduct) {
        this.creditCardProduct = creditCardProduct;
        return this;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public CreditCardApplication setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
        return this;
    }

    public EmploymentType getEmploymentType() {
        return employmentType;
    }

    public CreditCardApplication setEmploymentType(EmploymentType employmentType) {
        this.employmentType = employmentType;
        return this;
    }

    public String getEmployerOrBusinessName() {
        return employerOrBusinessName;
    }

    public CreditCardApplication setEmployerOrBusinessName(String employerOrBusinessName) {
        this.employerOrBusinessName = employerOrBusinessName;
        return this;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public CreditCardApplication setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
        return this;
    }

    public BigDecimal getMonthlyNetIncome() {
        return monthlyNetIncome;
    }

    public CreditCardApplication setMonthlyNetIncome(BigDecimal monthlyNetIncome) {
        this.monthlyNetIncome = monthlyNetIncome;
        return this;
    }

    public BigDecimal getExistingMonthlyEmi() {
        return existingMonthlyEmi;
    }

    public CreditCardApplication setExistingMonthlyEmi(BigDecimal existingMonthlyEmi) {
        this.existingMonthlyEmi = existingMonthlyEmi;
        return this;
    }

    public BigDecimal getMonthlyCreditCardObligation() {
        return monthlyCreditCardObligation;
    }

    public CreditCardApplication setMonthlyCreditCardObligation(BigDecimal monthlyCreditCardObligation) {
        this.monthlyCreditCardObligation = monthlyCreditCardObligation;
        return this;
    }

    public CreditCardApplicationStatus getStatus() {
        return status;
    }

    public CreditCardApplication setStatus(CreditCardApplicationStatus status) {
        this.status = status;
        return this;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public CreditCardApplication setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
        return this;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public CreditCardApplication setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
        return this;
    }

    public String getCardReference() {
        return cardReference;
    }

    public CreditCardApplication setCardReference(String cardReference) {
        this.cardReference = cardReference;
        return this;
    }

    public String getMaskedCardNumber() {
        return maskedCardNumber;
    }

    public CreditCardApplication setMaskedCardNumber(String maskedCardNumber) {
        this.maskedCardNumber = maskedCardNumber;
        return this;
    }

    public String getEncryptedCardNumber() {
        return encryptedCardNumber;
    }

    public CreditCardApplication setEncryptedCardNumber(String encryptedCardNumber) {
        this.encryptedCardNumber = encryptedCardNumber;
        return this;
    }

    public String getCardNumberFingerprint() {
        return cardNumberFingerprint;
    }

    public CreditCardApplication setCardNumberFingerprint(String cardNumberFingerprint) {
        this.cardNumberFingerprint = cardNumberFingerprint;
        return this;
    }

    public String getDemoCardNumber() {
        return demoCardNumber;
    }

    public CreditCardApplication setDemoCardNumber(String demoCardNumber) {
        this.demoCardNumber = demoCardNumber;
        return this;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public CreditCardApplication setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
        return this;
    }

    public BigDecimal getOutstandingAmount() {
        return outstandingAmount;
    }

    public CreditCardApplication setOutstandingAmount(BigDecimal outstandingAmount) {
        this.outstandingAmount = outstandingAmount;
        return this;
    }

    public BigDecimal getAvailableCredit() {
        return availableCredit;
    }

    public CreditCardApplication setAvailableCredit(BigDecimal availableCredit) {
        this.availableCredit = availableCredit;
        return this;
    }

    public boolean isPinSet() {
        return Boolean.TRUE.equals(pinSet);
    }

    public CreditCardApplication setPinSet(boolean pinSet) {
        this.pinSet = pinSet;
        return this;
    }

    public boolean isCardActive() {
        return Boolean.TRUE.equals(cardActive);
    }

    public CreditCardApplication setCardActive(boolean cardActive) {
        this.cardActive = cardActive;
        return this;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public CreditCardApplication setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
        return this;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public CreditCardApplication setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
        return this;
    }

    public BigDecimal getSystemCalculatedCreditLimit() {
        return systemCalculatedCreditLimit;
    }
    public CreditCardApplication setSystemCalculatedCreditLimit(BigDecimal value) {
        systemCalculatedCreditLimit = value; return this;
    }
    public String getCardPinHash() {
        return cardPinHash;
    }
    public CreditCardApplication setCardPinHash(String value) {
        cardPinHash = value; return this;
    }
    public int getCardPinFailedAttempts() {
        return cardPinFailedAttempts == null ? 0 : cardPinFailedAttempts;
    }
    public CreditCardApplication setCardPinFailedAttempts(int value) {
        cardPinFailedAttempts = value; return this;
    }
    public LocalDateTime getCardPinLockedUntil() {
        return cardPinLockedUntil;
    }
    public CreditCardApplication setCardPinLockedUntil(LocalDateTime value) {
        cardPinLockedUntil = value; return this;
    }
    public String getCurrentAddress() {
        return currentAddress;
    }
    public CreditCardApplication setCurrentAddress(String value) {
        currentAddress = value; return this;
    }
    public String getPermanentAddress() {
        return permanentAddress;
    }
    public CreditCardApplication setPermanentAddress(String value) {
        permanentAddress = value; return this;
    }
    public String getCity() {
        return city;
    }
    public CreditCardApplication setCity(String value) {
        city = value; return this;
    }
    public String getState() { return state;
    }
    public CreditCardApplication setState(String value) {
        state = value; return this;
    }
    public String getPinCode() {
        return pinCode;
    }
    public CreditCardApplication setPinCode(String value) {
        pinCode = value;
        return this;
    }
    public ResidenceType getResidenceType() {
        return residenceType;
    }
    public CreditCardApplication setResidenceType(ResidenceType value) {
        residenceType = value;
        return this;
    }
    public Integer getYearsAtCurrentResidence() {
        return yearsAtCurrentResidence;
    }
    public CreditCardApplication setYearsAtCurrentResidence(Integer value) {
        yearsAtCurrentResidence = value;
        return this;
    }
    public String getDepartment() {
        return department;
    }
    public CreditCardApplication setDepartment(String value) {
        department = value;
        return this;
    }
    public String getOfficeOrBusinessAddress() {
        return officeOrBusinessAddress;
    }
    public CreditCardApplication setOfficeOrBusinessAddress(String value) {
        officeOrBusinessAddress = value;
        return this;
    }
    public Integer getWorkExperienceYears() {
        return workExperienceYears;
    }
    public CreditCardApplication setWorkExperienceYears(Integer value) {
        workExperienceYears = value;
        return this;
    }

    public String getBusinessType() {
        return businessType;
    }

    public CreditCardApplication setBusinessType(String value) {
        businessType = value;
        return this;
    }

    public BigDecimal getAnnualBusinessTurnover() {
        return annualBusinessTurnover;
    }

    public CreditCardApplication setAnnualBusinessTurnover(BigDecimal value) {
        annualBusinessTurnover = value;
        return this;
    }

    public BigDecimal getAnnualBusinessIncome() {
        return annualBusinessIncome;
    }

    public CreditCardApplication setAnnualBusinessIncome(BigDecimal value) {
        annualBusinessIncome = value;
        return this;
    }

    public Integer getExistingCreditCardCount() {
        return existingCreditCardCount;
    }

    public CreditCardApplication setExistingCreditCardCount(Integer value) {
        existingCreditCardCount = value;
        return this;
    }

    public BigDecimal getExistingCreditCardOutstanding() {
        return existingCreditCardOutstanding;
    }

    public CreditCardApplication setExistingCreditCardOutstanding(BigDecimal value) {
        existingCreditCardOutstanding = value;
        return this;
    }

    public BigDecimal getOtherMonthlyObligations() {
        return otherMonthlyObligations;
    }

    public CreditCardApplication setOtherMonthlyObligations(BigDecimal value) {
        otherMonthlyObligations = value;
        return this;
    }

    public boolean isTermsAccepted() {
        return Boolean.TRUE.equals(termsAccepted);
    }

    public CreditCardApplication setTermsAccepted(boolean value) {
        termsAccepted = value;
        return this;
    }

    public boolean isCreditBureauConsent() {
        return Boolean.TRUE.equals(creditBureauConsent);
    }

    public CreditCardApplication setCreditBureauConsent(boolean value) {
        creditBureauConsent = value;
        return this;
    }

    public boolean isVerificationConsent() {
        return Boolean.TRUE.equals(verificationConsent);
    }

    public CreditCardApplication setVerificationConsent(boolean value) {
        verificationConsent = value;
        return this;
    }

    public boolean isKycVerified() {
        return Boolean.TRUE.equals(kycVerified);
    }

    public CreditCardApplication setKycVerified(boolean value) {
        kycVerified = value;
        return this;
    }

    public boolean isIncomeVerified() {
        return Boolean.TRUE.equals(incomeVerified);
    }

    public CreditCardApplication setIncomeVerified(boolean value) {
        incomeVerified = value;
        return this;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public CreditCardApplication setCreditScore(Integer value) {
        creditScore = value;
        return this;
    }

    public String getBureauProvider() {
        return bureauProvider;
    }

    public CreditCardApplication setBureauProvider(String value) {
        bureauProvider = value;
        return this;
    }

    public String getBureauSummary() {
        return bureauSummary;
    }

    public CreditCardApplication setBureauSummary(String value) {
        bureauSummary = value;
        return this;
    }

    public String getRiskCategory() {
        return riskCategory;
    }

    public CreditCardApplication setRiskCategory(String value) {
        riskCategory = value;
        return this;
    }

    public String getReviewNotes() {
        return reviewNotes;
    }

    public CreditCardApplication setReviewNotes(String value) {
        reviewNotes = value;
        return this;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public CreditCardApplication setRejectionReason(String value) {
        rejectionReason = value;
        return this;
    }

    public LocalDateTime getOfferAcceptedAt() {
        return offerAcceptedAt;
    }

    public CreditCardApplication setOfferAcceptedAt(LocalDateTime value) {
        offerAcceptedAt = value;
        return this;
    }

    public String getCardAccountReference() {
        return cardAccountReference;
    }

    public CreditCardApplication setCardAccountReference(String value) {
        cardAccountReference = value;
        return this;
    }

    public String getDeliveryCarrier() {
        return deliveryCarrier;
    }

    public CreditCardApplication setDeliveryCarrier(String value) {
        deliveryCarrier = value;
        return this;
    }

    public String getDeliveryTrackingReference() {
        return deliveryTrackingReference;
    }

    public CreditCardApplication setDeliveryTrackingReference(String value) {
        deliveryTrackingReference = value;
        return this;
    }

    public LocalDateTime getDispatchedAt() {
        return dispatchedAt;
    }

    public CreditCardApplication setDispatchedAt(LocalDateTime value) {
        dispatchedAt = value;
        return this;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }

    public CreditCardApplication setDeliveredAt(LocalDateTime value) {
        deliveredAt = value;
        return this;
    }
}