package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.clients.AccountClient;
import com.nova.bank.credit_card.clients.CustomerClient;
import com.nova.bank.credit_card.dto.response.CreditCardPortfolioResponse;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.entities.CreditCardProduct;
import com.nova.bank.credit_card.entities.CreditCardTransaction;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionType;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import com.nova.bank.credit_card.repositories.CreditCardAuditRepository;
import com.nova.bank.credit_card.repositories.CreditCardDisputeRepository;
import com.nova.bank.credit_card.repositories.CreditCardRepaymentPlanRepository;
import com.nova.bank.credit_card.repositories.CreditCardStatementRepository;
import com.nova.bank.credit_card.repositories.CreditCardTransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreditCardStaffDashboardTest {
    @Test
    void returnsPaginatedCardPortfolioWithTotals() {
        var applications = mock(CreditCardApplicationRepository.class);
        CreditCardProduct product = new CreditCardProduct();
        product.setProductName("NOVA Gold");
        product.setMaxCreditLimit(new BigDecimal("50000.00"));
        CreditCardApplication application = new CreditCardApplication()
                .setId(1L)
                .setApplicationReference("APP-1")
                .setCustomerIdentifier("CUST-1")
                .setCustomerName("Customer")
                .setMaskedCardNumber("**** 1234")
                .setCreditCardProduct(product)
                .setStatus(CreditCardApplicationStatus.ACTIVE)
                .setOutstandingAmount(new BigDecimal("125.00"));
        when(applications.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(application), PageRequest.of(0, 1), 3));

        CreditCardAccountServiceImpl service = service(applications,
                mock(CreditCardTransactionRepository.class));
        var response = service.staffPortfolio(0, 1);

        assertEquals(1, response.content().size());
        assertEquals(3, response.totalElement());
        assertEquals(3, response.totalPage());
        assertEquals(true, response.first());
        assertEquals(false, response.last());
        CreditCardPortfolioResponse card = response.content().get(0);
        assertEquals(new BigDecimal("125.00"), card.outstandingAmount());
        assertEquals(new BigDecimal("49875.00"), card.availableCredit());
    }

    @Test
    void returnsDetailedCardAndTransactionFieldsForStaff() {
        var transactions = mock(CreditCardTransactionRepository.class);
        CreditCardProduct product = new CreditCardProduct();
        product.setProductName("NOVA Gold");
        product.setAnnualInterestRate(new BigDecimal("18.00"));
        product.setMaxCreditLimit(new BigDecimal("50000.00"));
        CreditCardApplication application = new CreditCardApplication()
                .setId(1L)
                .setApplicationReference("APP-1")
                .setCustomerIdentifier("CUST-1")
                .setCustomerName("Customer")
                .setMaskedCardNumber("**** 1234")
                .setCardReference("CARD-1")
                .setCreditCardProduct(product)
                .setStatus(CreditCardApplicationStatus.ACTIVE)
                .setCardActive(true)
                .setCreditLimit(new BigDecimal("10000.00"))
                .setOutstandingAmount(new BigDecimal("125.00"))
                .setAvailableCredit(new BigDecimal("9875.00"));
        CreditCardTransaction transaction = new CreditCardTransaction()
                .setId(9L)
                .setApplication(application)
                .setTransactionReference("TXN-1")
                .setTransactionType(CreditCardTransactionType.PURCHASE)
                .setStatus(CreditCardTransactionStatus.COMPLETED)
                .setAmount(new BigDecimal("125.00"))
                .setMerchantName("Shop")
                .setMerchantCategory("Retail");
        when(transactions.findById(9L)).thenReturn(Optional.of(transaction));

        var response = service(mock(CreditCardApplicationRepository.class), transactions)
                .staffTransactionDetail(9L);

        assertEquals("TXN-1", response.transactionReference());
        assertEquals("CUST-1", response.customerIdentifier());
        assertEquals("**** 1234", response.maskedCardNumber());
        assertEquals("NOVA Gold", response.productName());
        assertEquals(new BigDecimal("125.00"), response.amount());
        assertEquals(new BigDecimal("9875.00"), response.availableCredit());
    }

    @Test
    void returnsNotFoundForUnknownStaffTransaction() {
        var transactions = mock(CreditCardTransactionRepository.class);
        when(transactions.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () ->
                service(mock(CreditCardApplicationRepository.class), transactions)
                        .staffTransactionDetail(404L));
    }

    private CreditCardAccountServiceImpl service(CreditCardApplicationRepository applications,
                                                  CreditCardTransactionRepository transactions) {
        return new CreditCardAccountServiceImpl(
                applications,
                transactions,
                mock(CreditCardStatementRepository.class),
                mock(CreditCardDisputeRepository.class),
                mock(CreditCardAuditRepository.class),
                mock(CreditCardRepaymentPlanRepository.class),
                mock(CustomerClient.class),
                mock(AccountClient.class),
                mock(CreditCardCashAdvanceSigner.class),
                mock(CreditCardPinService.class),
                new CardNumberService("test-only-pan-encryption-key-with-at-least-32-characters"),
                mock(PlatformTransactionManager.class),
                new BigDecimal("0.01"),
                BigDecimal.ZERO);
    }
}
