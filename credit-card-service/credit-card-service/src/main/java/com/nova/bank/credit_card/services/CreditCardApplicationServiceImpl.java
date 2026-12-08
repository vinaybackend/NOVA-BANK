package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.dto.request.CreditCardApplicationCreateRequest;
import com.nova.bank.credit_card.dto.request.CreditCardReviewRequest;
import com.nova.bank.credit_card.dto.request.OfferAcceptanceRequest;
import com.nova.bank.credit_card.dto.request.CardDeliveryRequest;
import com.nova.bank.credit_card.clients.CustomerClient;
import com.nova.bank.credit_card.clients.CustomerProfileResponse;
import com.nova.bank.credit_card.dto.response.CreditCardApplicationResponse;
import com.nova.bank.credit_card.dto.response.CreditCardAuditResponse;
import com.nova.bank.credit_card.dto.response.PageResponse;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.entities.CreditCardAudit;
import com.nova.bank.credit_card.entities.CreditCardProduct;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import com.nova.bank.credit_card.repositories.CreditCardAuditRepository;
import com.nova.bank.credit_card.repositories.CreditCardProductRepository;
import com.nova.bank.credit_card.repositories.CreditCardTransactionRepository;
import com.nova.bank.credit_card.repositories.CreditCardDocumentRepository;
import com.nova.bank.credit_card.entities.CreditCardTransaction;
import com.nova.bank.credit_card.enums.CreditCardTransactionStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionType;
import com.nova.bank.credit_card.enums.CreditCardReviewDecision;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class  CreditCardApplicationServiceImpl implements CreditCardApplicationService{
    private final CreditCardApplicationRepository applicationRepository;

    private final CreditCardProductRepository productRepository;

    private final CreditCardAuditRepository auditRepository;

    private final CreditCardTransactionRepository transactionRepository;
    private final CreditCardDocumentRepository documentRepository;
    private final CustomerClient customerClient;
    private final CardNumberService cardNumberService;

    public CreditCardApplicationServiceImpl(CreditCardApplicationRepository applicationRepository, CreditCardProductRepository productRepository, CreditCardAuditRepository auditRepository, CreditCardTransactionRepository transactionRepository, CreditCardDocumentRepository documentRepository, CustomerClient customerClient, CardNumberService cardNumberService) {
        this.applicationRepository = applicationRepository;
        this.productRepository = productRepository;
        this.auditRepository = auditRepository;
        this.transactionRepository = transactionRepository;
        this.documentRepository = documentRepository;
        this.customerClient = customerClient;
        this.cardNumberService = cardNumberService;
    }

    @Transactional
    public CreditCardApplicationResponse createDraft(CreditCardApplicationCreateRequest request, String customerIdentifier) {
        CustomerProfileResponse profile = requireProfile(customerClient.getCurrentProfile());
        return createDraftInternal(request, profile, customerIdentifier);
    }

    @Transactional
    public CreditCardApplicationResponse createForCustomer(CreditCardApplicationCreateRequest request, String customerIdentifier, String reviewerIdentifier) {
        CustomerProfileResponse profile = requireProfile(customerClient.getCustomer(customerIdentifier));
        CreditCardApplicationResponse response = createDraftInternal(request, profile, reviewerIdentifier);
        CreditCardApplication application = applicationRepository.findById(response.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        saveAudit(application, "APPLICATION_CREATED_BY_BRANCH_MANAGER", reviewerIdentifier,
                "DRAFT", "DRAFT", "Branch manager created the credit-card application for customer " + customerIdentifier);
        return response;
    }

    private CreditCardApplicationResponse createDraftInternal(CreditCardApplicationCreateRequest request,
            CustomerProfileResponse profile, String createdBy) {

        CreditCardProduct product = productRepository.findById(request.productId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card product not found"));

        if (!product.isActive()) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected credit card product is inactive");
        }
        LocalDate dateOfBirth = profile.dateOfBirth() == null ? request.dateOfBirth() : profile.dateOfBirth();
        if (dateOfBirth == null || !dateOfBirth.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid date of birth is required in the customer profile");
        }
        int age = java.time.Period.between(dateOfBirth, LocalDate.now()).getYears();
        if (age < product.getMinAge() || age > product.getMaxAge()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Applicant does not meet the age requirements for this card");
        }
        BigDecimal assessedMonthlyIncome;
        if (request.employmentType() == com.nova.bank.credit_card.enums.EmploymentType.SELF_EMPLOYED) {
            if (request.annualBusinessIncome() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Annual business income is required for self-employed applicants");
            }
            assessedMonthlyIncome = request.annualBusinessIncome().divide(new BigDecimal("12"), 2, RoundingMode.HALF_UP);
        } else {
            assessedMonthlyIncome = request.monthlyNetIncome();
        }
        if (assessedMonthlyIncome == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Monthly income is required for the selected employment type");
        }
        String currentAddress = firstNonBlank(request.currentAddress(), profile.communicationAddress(), profile.permanentAddress());
        String permanentAddress = firstNonBlank(profile.permanentAddress(), request.permanentAddress());
        String city = firstNonBlank(profile.permanentCity(), request.city());
        String state = firstNonBlank(profile.permanentState(), request.state());
        String pinCode = firstNonBlank(profile.permanentPinCode(), request.pinCode());
        if (currentAddress == null || permanentAddress == null || city == null || state == null || pinCode == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer address details must be completed before applying");
        }

        CreditCardApplication application = new CreditCardApplication();

        application.setCustomerIdentifier(profile.customerId());
        application.setCustomerName(profile.name());
        application.setCustomerEmail(profile.email());
        application.setCustomerMobile(profile.mobileNumber());

        application.setCreditCardProduct(product);

        application.setDateOfBirth(dateOfBirth);

        application.setEmploymentType(request.employmentType());

        application.setEmployerOrBusinessName(request.employerOrBusinessName());

        application.setJobTitle(request.jobTitle());

        application.setMonthlyNetIncome(request.monthlyNetIncome());

        application.setExistingMonthlyEmi(request.existingMonthlyEmi());

        application.setMonthlyCreditCardObligation(request.monthlyCreditCardObligation());
        application.setCurrentAddress(currentAddress);
        application.setPermanentAddress(permanentAddress);
        application.setCity(city);
        application.setState(state);
        application.setPinCode(pinCode);
        application.setResidenceType(request.residenceType());
        application.setYearsAtCurrentResidence(request.yearsAtCurrentResidence());
        application.setDepartment(request.department());
        application.setOfficeOrBusinessAddress(request.officeOrBusinessAddress());
        application.setWorkExperienceYears(request.workExperienceYears());
        application.setBusinessType(request.businessType());
        application.setAnnualBusinessTurnover(request.annualBusinessTurnover());
        application.setAnnualBusinessIncome(request.annualBusinessIncome());
        application.setExistingCreditCardCount(request.existingCreditCardCount());
        application.setExistingCreditCardOutstanding(request.existingCreditCardOutstanding());
        application.setOtherMonthlyObligations(request.otherMonthlyObligations());
        application.setTermsAccepted(request.termsAccepted());
        application.setCreditBureauConsent(request.creditBureauConsent());
        application.setVerificationConsent(request.verificationConsent());

        application.setStatus(CreditCardApplicationStatus.DRAFT);

        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "APPLICATION_DRAFT_CREATED", createdBy, null, "DRAFT", "Credit-card application draft created");
        return toResponse(saved);
    }

    private CustomerProfileResponse requireProfile(CustomerProfileResponse profile) {
        if (profile == null || profile.customerId() == null || profile.customerId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A customer profile is required before applying");
        }
        return profile;
    }

    private String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) return candidate.trim();
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<CreditCardApplicationResponse> getMyApplications(String customerIdentifier) {
        String customerId = requireProfile(customerClient.getCurrentProfile()).customerId();
        return applicationRepository.findAllByCustomerIdentifierOrderByCreatedAtDesc(customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CreditCardApplicationResponse getApplication(Long applicationId, String customerIdentifier) {
        CreditCardApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        String customerId = customerIdentifier == null ? null : requireProfile(customerClient.getCurrentProfile()).customerId();
        if (customerId != null && !application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This application belongs to another customer");
        }
        return toResponse(application);
    }

    @Transactional
    public CreditCardApplicationResponse submitApplication(Long applicationId, String customerIdentifier) {
        CreditCardApplication application = getOwnedApplication(applicationId, customerIdentifier);
        if (application.getStatus() != CreditCardApplicationStatus.DRAFT
                && application.getStatus() != CreditCardApplicationStatus.ADDITIONAL_INFORMATION_REQUIRED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only draft or information-requested applications can be submitted");
        }
        String previous = application.getStatus().name();
        application.setStatus(CreditCardApplicationStatus.SUBMITTED);
        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "APPLICATION_SUBMITTED", customerIdentifier, previous, "SUBMITTED", "Customer submitted the credit-card application");
        return toResponse(saved);
    }

    @Transactional
    public CreditCardApplicationResponse reviewApplication(Long applicationId, CreditCardReviewRequest request, String reviewerIdentifier) {
        CreditCardApplication application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        String previous = application.getStatus().name();

        if (request.kycVerified() != null) application.setKycVerified(request.kycVerified());
        if (request.incomeVerified() != null) application.setIncomeVerified(request.incomeVerified());
        if (request.notes() != null && !request.notes().isBlank()) application.setReviewNotes(request.notes().trim());

        if (request.creditScore() != null || request.bureauProvider() != null || request.bureauSummary() != null) {
            if (!application.isCreditBureauConsent()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Credit bureau information cannot be recorded without applicant consent");
            }
            if (request.creditScore() != null && (request.bureauProvider() == null || request.bureauProvider().isBlank())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bureau provider is required when a score is recorded");
            }
            application.setCreditScore(request.creditScore());
            application.setBureauProvider(request.bureauProvider());
            application.setBureauSummary(request.bureauSummary());
        }
        if (request.riskCategory() != null) application.setRiskCategory(request.riskCategory().trim());

        switch (request.decision()) {
            case START_VERIFICATION -> {
                requireStatus(application, CreditCardApplicationStatus.SUBMITTED);
                application.setStatus(CreditCardApplicationStatus.VERIFICATION_IN_PROGRESS);
            }
            case START_ASSESSMENT -> {
                requireStatus(application, CreditCardApplicationStatus.VERIFICATION_IN_PROGRESS);
                if (!application.isKycVerified()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "KYC must be verified before credit assessment");
                }
                BigDecimal monthlyIncome = getAssessedMonthlyIncome(application);
                CreditCardProduct product = application.getCreditCardProduct();
                if (product.getMinMonthlyIncome() != null
                        && monthlyIncome.compareTo(product.getMinMonthlyIncome()) < 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Applicant does not meet the minimum monthly income requirement for this card");
                }
                BigDecimal monthlyObligations = application.getExistingMonthlyEmi()
                        .add(application.getMonthlyCreditCardObligation())
                        .add(application.getOtherMonthlyObligations());
                BigDecimal minimumLimit = product.getMinCreditLimit() == null
                        ? new BigDecimal("0.01") : product.getMinCreditLimit();
                try {
                    application.setSystemCalculatedCreditLimit(CreditLimitCalculator.calculate(
                            monthlyIncome, monthlyObligations, minimumLimit, product.getMaxCreditLimit()));
                } catch (IllegalArgumentException exception) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
                }
                application.setStatus(CreditCardApplicationStatus.UNDER_REVIEW);
            }
            case REQUEST_INFORMATION -> {
                requireReviewable(application);
                requireNotes(request, "A reason is required when requesting more information");
                application.setStatus(CreditCardApplicationStatus.ADDITIONAL_INFORMATION_REQUIRED);
            }
            case HOLD -> {
                requireReviewable(application);
                requireNotes(request, "A reason is required when putting an application on hold");
                application.setStatus(CreditCardApplicationStatus.ON_HOLD);
            }
            case APPROVE -> {
                requireStatus(application, CreditCardApplicationStatus.UNDER_REVIEW);
                if (!application.isKycVerified() || !application.isIncomeVerified()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "KYC and income must be verified before approval");
                }
                if (documentRepository.findAllByApplicationOrderByUploadedAtDesc(application).isEmpty()
                        || documentRepository.findAllByApplicationOrderByUploadedAtDesc(application).stream().anyMatch(document -> !document.isVerified())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "All supporting documents must be uploaded and verified before approval");
                }
                CreditCardProduct product = application.getCreditCardProduct();
                BigDecimal minimumLimit = product.getMinCreditLimit() == null ? new BigDecimal("0.01") : product.getMinCreditLimit();
                BigDecimal approvedLimit = application.getSystemCalculatedCreditLimit();
                if (approvedLimit == null
                        || approvedLimit.compareTo(minimumLimit) < 0
                        || approvedLimit.compareTo(product.getMaxCreditLimit()) > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "A valid system-calculated credit limit is required before approval");
                }
                application.setCreditLimit(approvedLimit.setScale(2, RoundingMode.HALF_UP));
                application.setAvailableCredit(application.getCreditLimit());
                application.setStatus(CreditCardApplicationStatus.CUSTOMER_ACCEPTANCE_PENDING);
            }
            case REJECT -> {
                requireReviewable(application);
                requireNotes(request, "A rejection reason is required");
                application.setRejectionReason(request.notes().trim());
                application.setStatus(CreditCardApplicationStatus.REJECTED);
            }
        }

        CreditCardApplication saved = applicationRepository.save(application);
        String auditDetails = request.notes() == null ? request.decision().name() : request.notes();
        if (request.decision() == CreditCardReviewDecision.START_ASSESSMENT) {
            auditDetails += ". System-calculated credit limit: " + saved.getSystemCalculatedCreditLimit();
        }
        saveAudit(saved, "APPLICATION_REVIEWED_" + request.decision(), reviewerIdentifier, previous,
                saved.getStatus().name(), auditDetails);
        return toResponse(saved);
    }

    private BigDecimal getAssessedMonthlyIncome(CreditCardApplication application) {
        if (application.getEmploymentType() == com.nova.bank.credit_card.enums.EmploymentType.SELF_EMPLOYED) {
            if (application.getAnnualBusinessIncome() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Annual business income is required for self-employed applicants");
            }
            return application.getAnnualBusinessIncome().divide(new BigDecimal("12"), 2, RoundingMode.HALF_UP);
        }
        if (application.getMonthlyNetIncome() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Monthly income is required for the selected employment type");
        }
        return application.getMonthlyNetIncome();
    }

    @Transactional
    public CreditCardApplicationResponse acceptOffer(Long applicationId, OfferAcceptanceRequest request, String customerIdentifier) {
        CreditCardApplication application = getOwnedApplication(applicationId, customerIdentifier);
        if (application.getStatus() != CreditCardApplicationStatus.CUSTOMER_ACCEPTANCE_PENDING || !request.accepted()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only an approved offer can be accepted");
        }
        String previous = application.getStatus().name();
        application.setOfferAcceptedAt(LocalDateTime.now());
        application.setStatus(CreditCardApplicationStatus.OFFER_ACCEPTED);
        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "OFFER_ACCEPTED", customerIdentifier, previous, saved.getStatus().name(), "Customer explicitly accepted the credit card offer");
        return toResponse(saved);
    }

    private void requireStatus(CreditCardApplication application, CreditCardApplicationStatus expected) {
        if (application.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This action is not allowed while application status is " + application.getStatus());
        }
    }

    private void requireReviewable(CreditCardApplication application) {
        if (application.getStatus() != CreditCardApplicationStatus.VERIFICATION_IN_PROGRESS
                && application.getStatus() != CreditCardApplicationStatus.UNDER_REVIEW
                && application.getStatus() != CreditCardApplicationStatus.ON_HOLD) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Application is not in a reviewable state");
        }
    }

    private void requireNotes(CreditCardReviewRequest request, String message) {
        if (request.notes() == null || request.notes().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    @Transactional
    public CreditCardApplicationResponse issueCard(Long applicationId, String reviewerIdentifier) {
        CreditCardApplication application = applicationRepository.findByIdForUpdate(applicationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        if (application.getStatus() == CreditCardApplicationStatus.ACCOUNT_CREATED
                || application.getStatus() == CreditCardApplicationStatus.CARD_DISPATCHED
                || application.getStatus() == CreditCardApplicationStatus.DELIVERED
                || application.getStatus() == CreditCardApplicationStatus.ACTIVE) {
            ensureCardNumber(application);
            applicationRepository.save(application);
            return toResponse(application);
        }
        if (application.getStatus() != CreditCardApplicationStatus.OFFER_ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer must accept the approved offer before card account creation");
        }
        String previous = application.getStatus().name();
        application.setCardAccountReference("CCA-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        application.setCardReference(application.getCardAccountReference());
        application.setDemoCardNumber(null);
        ensureCardNumber(application);
        application.setOutstandingAmount(application.getOutstandingAmount() == null ? BigDecimal.ZERO : application.getOutstandingAmount());
        application.setAvailableCredit(application.getCreditLimit().subtract(application.getOutstandingAmount()));
        application.setIssuedAt(LocalDateTime.now());
        application.setStatus(CreditCardApplicationStatus.ACCOUNT_CREATED);
        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "CARD_ACCOUNT_CREATED", reviewerIdentifier, previous, saved.getStatus().name(), "Card account reference created; card credentials are provisioned by an issuer");
        return toResponse(saved);
    }

    @Transactional
    public String getCardNumber(Long applicationId, String customerIdentifier) {
        CreditCardApplication application = getOwnedApplication(applicationId, customerIdentifier);
        if (application.getCardReference() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card has not been issued");
        }
        ensureCardNumber(application);
        applicationRepository.save(application);
        return cardNumberService.decrypt(application.getEncryptedCardNumber());
    }

    private void ensureCardNumber(CreditCardApplication application) {
        if (application.getEncryptedCardNumber() != null
                && application.getCardNumberFingerprint() != null) {
            return;
        }
        for (int attempt = 0; attempt < 5; attempt++) {
            String cardNumber = cardNumberService.generate();
            String fingerprint = cardNumberService.fingerprint(cardNumber);
            if (applicationRepository.findByCardNumberFingerprint(fingerprint).isEmpty()) {
                application.setEncryptedCardNumber(cardNumberService.encrypt(cardNumber))
                        .setCardNumberFingerprint(fingerprint)
                        .setMaskedCardNumber("•••• •••• •••• " + cardNumber.substring(12));
                return;
            }
        }
        throw new IllegalStateException("Could not generate a unique credit-card number");
    }

    @Transactional
    public CreditCardApplicationResponse dispatchCard(Long applicationId, CardDeliveryRequest request, String reviewerIdentifier) {
        CreditCardApplication application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        requireStatus(application, CreditCardApplicationStatus.ACCOUNT_CREATED);
        String previous = application.getStatus().name();
        application.setDeliveryCarrier(request.carrier().trim());
        application.setDeliveryTrackingReference(request.trackingReference().trim());
        application.setDispatchedAt(LocalDateTime.now());
        application.setStatus(CreditCardApplicationStatus.CARD_DISPATCHED);
        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "CARD_DISPATCHED", reviewerIdentifier, previous, saved.getStatus().name(), "Card dispatched using " + request.carrier());
        return toResponse(saved);
    }

    @Transactional
    public CreditCardApplicationResponse confirmDelivery(Long applicationId, String deliveryReference, String reviewerIdentifier) {
        CreditCardApplication application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        requireStatus(application, CreditCardApplicationStatus.CARD_DISPATCHED);
        if (!application.getDeliveryTrackingReference().equals(deliveryReference)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery reference does not match the dispatch record");
        }
        String previous = application.getStatus().name();
        application.setDeliveredAt(LocalDateTime.now());
        application.setStatus(CreditCardApplicationStatus.DELIVERED);
        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "CARD_DELIVERED", reviewerIdentifier, previous, saved.getStatus().name(), "Card delivery confirmed");
        return toResponse(saved);
    }

    @Transactional
    public CreditCardApplicationResponse activateCard(Long applicationId, String customerIdentifier) {
        CreditCardApplication application = getOwnedApplication(applicationId, customerIdentifier);
        if (application.getStatus() != CreditCardApplicationStatus.DELIVERED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only a delivered card can be activated");
        }
        String previous = application.getStatus().name();
        application.setCardActive(true);
        application.setStatus(CreditCardApplicationStatus.ACTIVE);
        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "CARD_ACTIVATED", customerIdentifier, previous, saved.getStatus().name(), "Customer confirmed receipt and activated card");
        return toResponse(saved);
    }

    @Transactional
    public CreditCardApplicationResponse setCardControl(Long applicationId, String control, String customerIdentifier) {
        CreditCardApplication application = getOwnedApplication(applicationId, customerIdentifier);
        if (application.getCardReference() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card has not been issued");
        }
        if (!java.util.List.of("BLOCK", "UNBLOCK", "FREEZE", "UNFREEZE").contains(control == null ? "" : control.toUpperCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid card control");
        }
        String normalized = control.toUpperCase();
        String previous = application.getStatus().name();
        if (normalized.equals("BLOCK") || normalized.equals("FREEZE")) {
            if (application.getStatus() != CreditCardApplicationStatus.ACTIVE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only active cards can be blocked or frozen");
            }
            application.setStatus(normalized.equals("BLOCK") ? CreditCardApplicationStatus.BLOCKED : CreditCardApplicationStatus.FROZEN);
        } else if (normalized.equals("UNBLOCK")) {
            if (application.getStatus() != CreditCardApplicationStatus.BLOCKED) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only blocked cards can be unblocked");
            }
            application.setStatus(CreditCardApplicationStatus.ACTIVE);
        } else {
            if (application.getStatus() != CreditCardApplicationStatus.FROZEN) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only frozen cards can be unfrozen");
            }
            application.setStatus(CreditCardApplicationStatus.ACTIVE);
        }
        application.setCardActive(application.getStatus() == CreditCardApplicationStatus.ACTIVE);
        CreditCardApplication saved = applicationRepository.save(application);
        saveAudit(saved, "CARD_CONTROL_" + normalized, customerIdentifier, previous, saved.getStatus().name(), "Customer changed card control");
        return toResponse(saved);
    }

    @Transactional
    public CreditCardApplicationResponse payBill(Long applicationId, java.math.BigDecimal amount, String customerIdentifier) {
        CreditCardApplication application = getOwnedApplication(applicationId, customerIdentifier);
        if (amount == null || amount.compareTo(java.math.BigDecimal.ZERO) <= 0
                || amount.stripTrailingZeros().scale() > 2 || amount.precision() > 15) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment amount must be positive and have at most two decimal places");
        }
        BigDecimal outstanding = application.getOutstandingAmount() == null ? java.math.BigDecimal.ZERO : application.getOutstandingAmount();
        if (outstanding.compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No outstanding balance to pay");
        }
        if (amount.compareTo(outstanding) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment amount cannot exceed the outstanding balance");
        }
        java.math.BigDecimal payment = amount.setScale(2, RoundingMode.HALF_UP);
        application.setOutstandingAmount(outstanding.subtract(payment));
        BigDecimal creditLimit = application.getCreditLimit() == null ? application.getCreditCardProduct().getMaxCreditLimit() : application.getCreditLimit();
        application.setCreditLimit(creditLimit);
        application.setAvailableCredit(creditLimit.subtract(application.getOutstandingAmount()));

        CreditCardApplication saved = applicationRepository.save(application);

        if (transactionRepository != null) {
            CreditCardTransaction transaction = new CreditCardTransaction()
                    .setApplication(saved)
                    .setTransactionType(CreditCardTransactionType.PAYMENT)
                    .setStatus(CreditCardTransactionStatus.COMPLETED)
                    .setAmount(payment)
                    .setMerchantName("BILL PAYMENT");
            transactionRepository.save(transaction);
        }
        saveAudit(saved, "BILL_PAYMENT", customerIdentifier, saved.getStatus().name(), saved.getStatus().name(), "Customer paid " + payment + " toward the outstanding balance");
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<CreditCardApplicationResponse> getAllApplications(int page, int size) {
        return PageResponse.fromPage(applicationRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<CreditCardAuditResponse> getAllAudit() {
        return auditRepository.findAllByOrderByCreatedAtDesc().stream().map(this::auditResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CreditCardAuditResponse> getApplicationAudit(Long applicationId, String customerIdentifier) {
        CreditCardApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        String customerId = customerIdentifier == null ? null : requireProfile(customerClient.getCurrentProfile()).customerId();
        if (customerId != null && !application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This application belongs to another customer");
        }
        return auditRepository.findAllByApplicationOrderByCreatedAtDesc(application).stream().map(this::auditResponse).toList();
    }

    private CreditCardApplication getOwnedApplication(Long applicationId, String customerIdentifier) {
        CreditCardApplication application = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card application not found"));
        String customerId = requireProfile(customerClient.getCurrentProfile()).customerId();
        if (!application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This application belongs to another customer");
        }
        return application;
    }

    private CreditCardApplicationResponse toResponse(CreditCardApplication application) {
        CreditCardProduct product = application.getCreditCardProduct();
        BigDecimal limit = application.getCreditLimit() == null ? BigDecimal.ZERO : application.getCreditLimit();
        java.math.BigDecimal outstanding = application.getOutstandingAmount() == null ? java.math.BigDecimal.ZERO : application.getOutstandingAmount();
        java.math.BigDecimal available = application.getAvailableCredit() == null ? limit.subtract(outstanding) : application.getAvailableCredit();
        return new CreditCardApplicationResponse(
                application.getId(), application.getApplicationReference(), product.getId(), product.getProductCode(),
                product.getProductName(), product.getMinCreditLimit(), product.getMaxCreditLimit(), product.getJoiningFee(),
                product.getAnnualFee(), product.getAnnualInterestRate(), application.getStatus(), application.getCreatedAt(), application.getCardReference(),
                application.getMaskedCardNumber(), application.getSystemCalculatedCreditLimit(), limit, outstanding, available,
                application.isCardActive(), application.getCardPinHash() != null, application.getExpiryDate(), application.getCustomerIdentifier(),
                application.getCustomerName(), application.getCustomerEmail(), application.getCustomerMobile(),
                application.getDateOfBirth(), application.getEmploymentType() == null ? null : application.getEmploymentType().name(), application.getEmployerOrBusinessName(),
                application.getJobTitle(), application.getDepartment(), application.getOfficeOrBusinessAddress(),
                application.getWorkExperienceYears(), application.getBusinessType(), application.getAnnualBusinessTurnover(),
                application.getAnnualBusinessIncome(), application.getMonthlyNetIncome(), application.getExistingMonthlyEmi(),
                application.getMonthlyCreditCardObligation(), application.getExistingCreditCardCount(),
                application.getExistingCreditCardOutstanding(), application.getOtherMonthlyObligations(),
                application.getCurrentAddress(), application.getPermanentAddress(), application.getCity(), application.getState(),
                application.getPinCode(), application.getResidenceType() == null ? null : application.getResidenceType().name(), application.getYearsAtCurrentResidence(),
                application.isTermsAccepted(), application.isCreditBureauConsent(), application.isVerificationConsent(),
                application.isKycVerified(), application.isIncomeVerified(), application.getCreditScore(),
                application.getBureauProvider(), application.getBureauSummary(), application.getRiskCategory(),
                application.getReviewNotes(), application.getRejectionReason(), application.getOfferAcceptedAt(),
                application.getCardAccountReference(), application.getDeliveryCarrier(), application.getDeliveryTrackingReference(),
                application.getDispatchedAt(), application.getDeliveredAt());
    }

    private CreditCardAuditResponse auditResponse(CreditCardAudit audit) {
        CreditCardApplication application = audit.getApplication();
        return new CreditCardAuditResponse(
                audit.getId(),
                application.getId(),
                application.getApplicationReference(),
                audit.getAction(),
                audit.getActor(),
                audit.getPreviousStatus(),
                audit.getNewStatus(),
                audit.getDetails(),
                audit.getCreatedAt()
        );
    }

    private void saveAudit(CreditCardApplication application, String action, String performedBy, String previousStatus, String newStatus, String description) {
        CreditCardAudit audit = new CreditCardAudit();
        audit.setApplication(application);
        audit.setAction(action);
        audit.setActor(performedBy);
        audit.setPreviousStatus(previousStatus);
        audit.setNewStatus(newStatus);
        audit.setDetails(description);
        auditRepository.save(audit);
    }
}