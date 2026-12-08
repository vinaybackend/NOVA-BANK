package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.clients.CustomerClient;
import com.nova.bank.credit_card.clients.CustomerProfileResponse;
import com.nova.bank.credit_card.dto.request.CreditCardReviewRequest;
import com.nova.bank.credit_card.dto.request.OfferAcceptanceRequest;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.entities.CreditCardDocument;
import com.nova.bank.credit_card.entities.CreditCardProduct;
import com.nova.bank.credit_card.entities.CreditCardTransaction;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.enums.CreditCardReviewDecision;
import com.nova.bank.credit_card.enums.EmploymentType;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import com.nova.bank.credit_card.repositories.CreditCardAuditRepository;
import com.nova.bank.credit_card.repositories.CreditCardDocumentRepository;
import com.nova.bank.credit_card.repositories.CreditCardProductRepository;
import com.nova.bank.credit_card.repositories.CreditCardTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CreditCardApplicationServiceImplTest {
    @Mock private CreditCardApplicationRepository applications;
    @Mock private CreditCardProductRepository products;
    @Mock private CreditCardAuditRepository audits;
    @Mock private CreditCardTransactionRepository transactions;
    @Mock private CreditCardDocumentRepository documents;
    @Mock private CustomerClient customerClient;

    private CreditCardApplicationServiceImpl service;
    private CardNumberService cardNumberService;

    @BeforeEach
    void setUp() {
        cardNumberService = new CardNumberService("test-only-pan-encryption-key-with-at-least-32-characters");
        service = new CreditCardApplicationServiceImpl(
                applications, products, audits, transactions, documents, customerClient, cardNumberService);
    }

    @Test
    void cannotApproveApplicationBeforeAssessment() {
        CreditCardApplication application = new CreditCardApplication()
                .setStatus(CreditCardApplicationStatus.SUBMITTED);
        when(applications.findByIdForUpdate(1L)).thenReturn(Optional.of(application));
        CreditCardReviewRequest request = new CreditCardReviewRequest(
                CreditCardReviewDecision.APPROVE, null, null, null, null, null, null, null);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.reviewApplication(1L, request, "officer"));

        assertEquals(400, exception.getStatusCode().value());
        assertEquals(CreditCardApplicationStatus.SUBMITTED, application.getStatus());
    }

    @Test
    void calculatesLimitAtBranchAssessmentAfterSubtractingAllMonthlyObligations() {
        CreditCardProduct product = new CreditCardProduct();
        product.setMinCreditLimit(new BigDecimal("10000.00"));
        product.setMaxCreditLimit(new BigDecimal("500000.00"));
        product.setMinMonthlyIncome(new BigDecimal("30000.00"));

        CreditCardApplication application = new CreditCardApplication()
                .setStatus(CreditCardApplicationStatus.VERIFICATION_IN_PROGRESS)
                .setKycVerified(true)
                .setEmploymentType(EmploymentType.SALARIED)
                .setMonthlyNetIncome(new BigDecimal("80000.00"))
                .setExistingMonthlyEmi(new BigDecimal("10000.00"))
                .setMonthlyCreditCardObligation(new BigDecimal("5000.00"))
                .setOtherMonthlyObligations(new BigDecimal("5000.00"))
                .setCreditCardProduct(product);
        when(applications.findByIdForUpdate(2L)).thenReturn(Optional.of(application));
        when(applications.save(any(CreditCardApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreditCardReviewRequest request = new CreditCardReviewRequest(
                CreditCardReviewDecision.START_ASSESSMENT, true, null, null, null, null, null, null);
        service.reviewApplication(2L, request, "branch-manager");

        assertEquals(new BigDecimal("180000.00"), application.getSystemCalculatedCreditLimit());
        assertEquals(CreditCardApplicationStatus.UNDER_REVIEW, application.getStatus());
        verify(audits).save(any());
    }

    @Test
    void cannotAcceptAnOfferForAnotherCustomer() {
        CreditCardApplication application = new CreditCardApplication()
                .setCustomerIdentifier("customer-123")
                .setStatus(CreditCardApplicationStatus.CUSTOMER_ACCEPTANCE_PENDING);
        when(applications.findByIdForUpdate(1L)).thenReturn(Optional.of(application));
        when(customerClient.getCurrentProfile()).thenReturn(
                new CustomerProfileResponse("customer-456", null, null, null, null, null, null, null, null, null));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.acceptOffer(1L, new OfferAcceptanceRequest(true), "customer@example.com"));

        assertEquals(403, exception.getStatusCode().value());
        assertEquals(CreditCardApplicationStatus.CUSTOMER_ACCEPTANCE_PENDING, application.getStatus());
    }

    @Test
    void cannotActivateBeforeDelivery() {
        CreditCardApplication application = new CreditCardApplication()
                .setCustomerIdentifier("customer-123")
                .setStatus(CreditCardApplicationStatus.CARD_DISPATCHED);
        when(applications.findByIdForUpdate(1L)).thenReturn(Optional.of(application));
        when(customerClient.getCurrentProfile()).thenReturn(
                new CustomerProfileResponse("customer-123", null, null, null, null, null, null, null, null, null));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.activateCard(1L, "customer@example.com"));

        assertEquals(400, exception.getStatusCode().value());
        assertEquals(CreditCardApplicationStatus.CARD_DISPATCHED, application.getStatus());
    }

    @Test
    void legacyNullFlagsAreReadAsFalse() throws ReflectiveOperationException {
        CreditCardApplication application = new CreditCardApplication();
        setNull(application, "creditBureauConsent");
        setNull(application, "verificationConsent");
        setNull(application, "termsAccepted");
        setNull(application, "kycVerified");
        setNull(application, "incomeVerified");

        assertFalse(application.isCreditBureauConsent());
        assertFalse(application.isVerificationConsent());
        assertFalse(application.isTermsAccepted());
        assertFalse(application.isKycVerified());
        assertFalse(application.isIncomeVerified());

        CreditCardDocument document = new CreditCardDocument();
        setNull(document, "verified");
        assertFalse(document.isVerified());

        CreditCardTransaction transaction = new CreditCardTransaction();
        setNull(transaction, "convertedToEmi");
        setNull(transaction, "unauthorized");
        assertFalse(transaction.isConvertedToEmi());
        assertFalse(transaction.isUnauthorized());
    }

    @Test
    void generatedCardNumberIsLuhnValidAndEncryptedAtRest() {
        String cardNumber = cardNumberService.generate();
        CreditCardApplication application = new CreditCardApplication();
        application.setEncryptedCardNumber(cardNumberService.encrypt(cardNumber))
                .setCardNumberFingerprint(cardNumberService.fingerprint(cardNumber));

        assertEquals(16, cardNumber.length());
        assertEquals(cardNumber, cardNumberService.normalize(cardNumber));
        assertFalse(application.getEncryptedCardNumber().contains(cardNumber));
        assertEquals(cardNumber, cardNumberService.decrypt(application.getEncryptedCardNumber()));
        assertEquals(application.getCardNumberFingerprint(), cardNumberService.fingerprint(cardNumber));
    }

    @Test
    void customerCanRetrieveOnlyTheirIssuedCardNumber() {
        String cardNumber = cardNumberService.generate();
        CreditCardApplication application = new CreditCardApplication()
                .setCustomerIdentifier("customer-123")
                .setCardReference("NOVA-CARD-1")
                .setEncryptedCardNumber(cardNumberService.encrypt(cardNumber))
                .setCardNumberFingerprint(cardNumberService.fingerprint(cardNumber));
        when(applications.findByIdForUpdate(3L)).thenReturn(Optional.of(application));
        when(customerClient.getCurrentProfile()).thenReturn(
                new CustomerProfileResponse("customer-123", null, null, null, null, null, null, null, null, null));

        assertEquals(cardNumber, service.getCardNumber(3L, "customer@example.com"));
    }

    private void setNull(Object entity, String fieldName) throws ReflectiveOperationException {
        var field = entity.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(entity, null);
    }
}
