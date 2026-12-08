package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.clients.AccountClient;
import com.nova.bank.credit_card.clients.CustomerClient;
import com.nova.bank.credit_card.clients.CustomerProfileResponse;
import com.nova.bank.credit_card.dto.request.CreditCardPaymentRequest;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.entities.CreditCardProduct;
import com.nova.bank.credit_card.entities.CreditCardRepaymentPlan;
import com.nova.bank.credit_card.entities.CreditCardTransaction;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.enums.CreditCardPaymentMode;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import com.nova.bank.credit_card.repositories.CreditCardAuditRepository;
import com.nova.bank.credit_card.repositories.CreditCardDisputeRepository;
import com.nova.bank.credit_card.repositories.CreditCardRepaymentPlanRepository;
import com.nova.bank.credit_card.repositories.CreditCardStatementRepository;
import com.nova.bank.credit_card.repositories.CreditCardTransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreditCardPaymentServiceTest {
    @Test
    void emiPaymentDebitsFirstInstallmentAndShowsRemainingDebt() {
        var applications = mock(CreditCardApplicationRepository.class);
        var transactions = mock(CreditCardTransactionRepository.class);
        var plans = mock(CreditCardRepaymentPlanRepository.class);
        var customerClient = mock(CustomerClient.class);
        var accountClient = mock(AccountClient.class);
        var transactionManager = mock(PlatformTransactionManager.class);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenAnswer(ignored -> new SimpleTransactionStatus());

        CustomerProfileResponse profile = new CustomerProfileResponse(
                "CUST-1", null, null, null, null, null, null, null, null, null);
        when(customerClient.getCurrentProfile()).thenReturn(profile);

        CreditCardProduct product = new CreditCardProduct();
        product.setAnnualInterestRate(new BigDecimal("12.00"));
        product.setMaxCreditLimit(new BigDecimal("1000.00"));
        CreditCardApplication card = new CreditCardApplication()
                .setId(1L)
                .setCustomerIdentifier("CUST-1")
                .setStatus(CreditCardApplicationStatus.ACTIVE)
                .setCreditCardProduct(product)
                .setMaskedCardNumber("**** 1111")
                .setCreditLimit(new BigDecimal("1000.00"))
                .setOutstandingAmount(new BigDecimal("1200.00"))
                .setAvailableCredit(new BigDecimal("-200.00"));
        CardNumberService cardNumbers =
                new CardNumberService("test-only-pan-encryption-key-with-at-least-32-characters");
        when(applications.findByCardNumberFingerprint(cardNumbers.fingerprint("4111111111111111")))
                .thenReturn(Optional.of(card));
        when(applications.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
        when(applications.findById(1L)).thenReturn(Optional.of(card));
        when(applications.save(any(CreditCardApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(plans.findActiveByApplicationForUpdate(card)).thenReturn(Optional.empty());

        AtomicReference<CreditCardTransaction> savedTransaction = new AtomicReference<>();
        when(transactions.findByTransactionReferenceForUpdate(
                "CC-PAY-12345678-1234-1234-1234-123456789012"))
                .thenAnswer(ignored -> Optional.ofNullable(savedTransaction.get()));
        when(transactions.existsByApplicationAndTransactionTypeAndStatus(any(), any(), any()))
                .thenReturn(false);
        when(transactions.save(any(CreditCardTransaction.class))).thenAnswer(invocation -> {
            CreditCardTransaction transaction = invocation.getArgument(0);
            transaction.setId(11L);
            savedTransaction.set(transaction);
            return transaction;
        });

        AtomicReference<CreditCardRepaymentPlan> savedPlan = new AtomicReference<>();
        when(plans.save(any(CreditCardRepaymentPlan.class))).thenAnswer(invocation -> {
            CreditCardRepaymentPlan plan = invocation.getArgument(0);
            plan.setId(21L);
            savedPlan.set(plan);
            return plan;
        });
        when(plans.findById(21L)).thenAnswer(ignored -> Optional.ofNullable(savedPlan.get()));

        CreditCardAccountServiceImpl service = new CreditCardAccountServiceImpl(
                applications,
                transactions,
                mock(CreditCardStatementRepository.class),
                mock(CreditCardDisputeRepository.class),
                mock(CreditCardAuditRepository.class),
                plans,
                customerClient,
                accountClient,
                mock(CreditCardCashAdvanceSigner.class),
                mock(CreditCardPinService.class),
                cardNumbers,
                transactionManager,
                new BigDecimal("0.01"),
                BigDecimal.ZERO);

        var response = service.payByCardNumber(new CreditCardPaymentRequest(
                "12345678-1234-1234-1234-123456789012",
                "4111 1111 1111 1111",
                "1234567890",
                CreditCardPaymentMode.EMI,
                12));

        assertEquals(new BigDecimal("106.62"), response.amountPaid());
        assertEquals(new BigDecimal("1172.82"), response.outstandingAmount());
        assertEquals(new BigDecimal("106.62"), response.monthlyInstallment());
        assertEquals(11, response.installmentsRemaining());
        assertEquals(1, savedPlan.get().getInstallmentsPaid());
        assertEquals(new BigDecimal("1172.82"), savedPlan.get().getRemainingAmount());
    }
}
