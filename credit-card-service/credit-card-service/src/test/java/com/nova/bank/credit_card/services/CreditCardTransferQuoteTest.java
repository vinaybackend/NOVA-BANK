package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.clients.AccountClient;
import com.nova.bank.credit_card.clients.CustomerClient;
import com.nova.bank.credit_card.clients.CustomerProfileResponse;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import com.nova.bank.credit_card.repositories.CreditCardAuditRepository;
import com.nova.bank.credit_card.repositories.CreditCardDisputeRepository;
import com.nova.bank.credit_card.repositories.CreditCardStatementRepository;
import com.nova.bank.credit_card.repositories.CreditCardTransactionRepository;
import com.nova.bank.credit_card.repositories.CreditCardRepaymentPlanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreditCardTransferQuoteTest {

    @Test
    void chargesExactlyOneRupeeForEveryHundredRupeesTransferred() {
        CreditCardApplicationRepository applications = mock(CreditCardApplicationRepository.class);
        CustomerClient customerClient = mock(CustomerClient.class);
        CreditCardApplication card = new CreditCardApplication()
                .setCustomerIdentifier("CUST-1")
                .setStatus(CreditCardApplicationStatus.ACTIVE)
                .setCardActive(true)
                .setCreditLimit(new BigDecimal("1000.00"))
                .setAvailableCredit(new BigDecimal("1000.00"));
        when(customerClient.getCurrentProfile()).thenReturn(
                new CustomerProfileResponse("CUST-1", null, null, null, null, null, null, null, null, null));
        when(applications.findById(1L)).thenReturn(Optional.of(card));

        CreditCardAccountServiceImpl service = new CreditCardAccountServiceImpl(
                applications,
                mock(CreditCardTransactionRepository.class),
                mock(CreditCardStatementRepository.class),
                mock(CreditCardDisputeRepository.class),
                mock(CreditCardAuditRepository.class),
                mock(CreditCardRepaymentPlanRepository.class),
                customerClient,
                mock(AccountClient.class),
                mock(CreditCardCashAdvanceSigner.class),
                mock(CreditCardPinService.class),
                new CardNumberService("test-only-pan-encryption-key-with-at-least-32-characters"),
                mock(PlatformTransactionManager.class),
                new BigDecimal("0.01"),
                BigDecimal.ZERO);

        var quote = service.quoteCashAdvance(1L, new BigDecimal("100.00"), "CUST-1");

        assertEquals(new BigDecimal("1.00"), quote.fee());
        assertEquals(new BigDecimal("101.00"), quote.totalCreditUsed());
        assertEquals(new BigDecimal("899.00"), quote.availableCreditAfterAdvance());
    }
}
