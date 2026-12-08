package com.nova.bank.account;

import com.nova.bank.account.clients.AuthClient;
import com.nova.bank.account.clients.BranchClient;
import com.nova.bank.account.clients.CustomerClient;
import com.nova.bank.account.clients.EmployeeClient;
import com.nova.bank.account.dto.LoanBalanceRequest;
import com.nova.bank.account.dto.CashAdvanceCreditRequest;
import com.nova.bank.account.dto.CustomerProfileResponse;
import com.nova.bank.account.entities.Account;
import com.nova.bank.account.entities.AccountStatus;
import com.nova.bank.account.entities.AccountType;
import com.nova.bank.account.entities.BankRevenueLedgerEntry;
import com.nova.bank.account.entities.LoanBalanceOperation;
import com.nova.bank.account.producer.AccountEvenPublisher;
import com.nova.bank.account.producer.LoanTransactionEvent;
import com.nova.bank.account.producer.LoanTransactionEventPublisher;
import com.nova.bank.account.repositories.AccountRepository;
import com.nova.bank.account.repositories.BankRevenueLedgerRepository;
import com.nova.bank.account.repositories.LoanBalanceOperationRepository;
import com.nova.bank.account.services.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.security.access.AccessDeniedException;

class LoanBalanceOperationsTest {

    private AccountRepository accountRepository;
    private BankRevenueLedgerRepository bankRevenueLedgerRepository;
    private LoanBalanceOperationRepository operationRepository;
    private LoanTransactionEventPublisher loanTransactionEventPublisher;
    private CustomerClient customerClient;
    private AccountService accountService;
    private Account customerAccount;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        bankRevenueLedgerRepository = mock(BankRevenueLedgerRepository.class);
        operationRepository = mock(LoanBalanceOperationRepository.class);
        loanTransactionEventPublisher = mock(LoanTransactionEventPublisher.class);
        customerClient = mock(CustomerClient.class);
        accountService = new AccountService(
                customerClient,
                accountRepository,
                mock(BranchClient.class),
                mock(AccountEvenPublisher.class),
                mock(AuthClient.class),
                operationRepository,
                bankRevenueLedgerRepository,
                loanTransactionEventPublisher,
                mock(EmployeeClient.class));

        customerAccount = new Account();
        customerAccount.setAccountNumber("1234567890");
        customerAccount.setCustomerId("CUST-1");
        customerAccount.setAccountType(AccountType.SAVINGS);
        customerAccount.setAccountStatus(AccountStatus.ACTIVE);
        customerAccount.setBalance(new BigDecimal("1000.00"));
        customerAccount.setCurrency("INR");

        when(operationRepository.findById("LOAN-DISBURSE-1")).thenReturn(Optional.empty());
        when(accountRepository.findActiveAccountsForUpdate(
                "CUST-1", AccountType.SAVINGS, AccountStatus.ACTIVE))
                .thenReturn(List.of(customerAccount));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void creditsDisbursementToTheCustomersActiveAccount() {
        var response = accountService.creditLoanDisbursement(new LoanBalanceRequest(
                "LOAN-DISBURSE-1", "CUST-1", null, new BigDecimal("500.00")));

        assertEquals(new BigDecimal("1500.00"), response.balance());
        assertEquals("1234567890", response.accountNumber());
        verify(operationRepository).save(any(LoanBalanceOperation.class));
    }

    @Test
    void retryingTheSameDisbursementDoesNotCreditTwice() {
        accountService.creditLoanDisbursement(new LoanBalanceRequest(
                "LOAN-DISBURSE-1", "CUST-1", null, new BigDecimal("500.00")));

        LoanBalanceOperation savedOperation = new LoanBalanceOperation();
        savedOperation.setOperationId("LOAN-DISBURSE-1");
        savedOperation.setCustomerId("CUST-1");
        savedOperation.setAccountNumber("1234567890");
        savedOperation.setOperationType("DISBURSEMENT");
        savedOperation.setAmount(new BigDecimal("500.00"));
        when(operationRepository.findById("LOAN-DISBURSE-1"))
                .thenReturn(Optional.of(savedOperation));
        when(accountRepository.findByAccountNumberForUpdate("1234567890"))
                .thenReturn(Optional.of(customerAccount));

        var response = accountService.creditLoanDisbursement(new LoanBalanceRequest(
                "LOAN-DISBURSE-1", "CUST-1", null, new BigDecimal("500.00")));

        assertEquals(new BigDecimal("1500.00"), response.balance());
        verify(operationRepository, times(1)).save(any(LoanBalanceOperation.class));
    }

    @Test
    void loanPaymentDebitsTheCustomerAccountOnlyOnce() {
        CustomerProfileResponse profile = new CustomerProfileResponse();
        ReflectionTestUtils.setField(profile, "customerId", "CUST-1");
        when(customerClient.getMyProfile()).thenReturn(profile);
        when(accountRepository.findByAccountNumberForUpdate("1234567890"))
                .thenReturn(Optional.of(customerAccount));
        when(operationRepository.findById("LOAN-PAYMENT-1"))
                .thenReturn(Optional.empty());

        LoanBalanceRequest request = new LoanBalanceRequest(
                "LOAN-PAYMENT-1", "CUST-1", "1234567890", new BigDecimal("200.00"));
        var firstResponse = accountService.debitLoanPayment(request);

        LoanBalanceOperation savedOperation = new LoanBalanceOperation();
        savedOperation.setOperationId("LOAN-PAYMENT-1");
        savedOperation.setCustomerId("CUST-1");
        savedOperation.setAccountNumber("1234567890");
        savedOperation.setOperationType("PAYMENT");
        savedOperation.setAmount(new BigDecimal("200.00"));
        when(operationRepository.findById("LOAN-PAYMENT-1"))
                .thenReturn(Optional.of(savedOperation));
        var retryResponse = accountService.debitLoanPayment(request);

        assertEquals(new BigDecimal("800.00"), firstResponse.balance());
        assertEquals(new BigDecimal("800.00"), retryResponse.balance());
        verify(operationRepository, times(1)).save(any(LoanBalanceOperation.class));
    }

    @Test
    void creditCardPaymentDebitsOnlyTheSignedInCustomersNOVAAccountAndIsIdempotent() {
        CustomerProfileResponse profile = new CustomerProfileResponse();
        ReflectionTestUtils.setField(profile, "customerId", "CUST-1");
        when(customerClient.getMyProfile()).thenReturn(profile);
        when(accountRepository.findByAccountNumberForUpdate("1234567890"))
                .thenReturn(Optional.of(customerAccount));
        when(operationRepository.findById("CC-PAY-OP1")).thenReturn(Optional.empty());

        LoanBalanceRequest request = new LoanBalanceRequest(
                "CC-PAY-OP1", "CUST-1", "1234567890", new BigDecimal("200.00"));
        var firstResponse = accountService.debitCreditCardPayment(request);

        LoanBalanceOperation savedOperation = new LoanBalanceOperation();
        savedOperation.setOperationId("CC-PAY-OP1");
        savedOperation.setCustomerId("CUST-1");
        savedOperation.setAccountNumber("1234567890");
        savedOperation.setOperationType("CARD_PAYMENT");
        savedOperation.setAmount(new BigDecimal("200.00"));
        when(operationRepository.findById("CC-PAY-OP1")).thenReturn(Optional.of(savedOperation));
        var retryResponse = accountService.debitCreditCardPayment(request);

        assertEquals(new BigDecimal("800.00"), firstResponse.balance());
        assertEquals(firstResponse.balance(), retryResponse.balance());
        verify(operationRepository, times(1)).save(any(LoanBalanceOperation.class));
        var event = org.mockito.ArgumentCaptor.forClass(LoanTransactionEvent.class);
        verify(loanTransactionEventPublisher).publish(event.capture());
        assertEquals("CARD_PAYMENT", event.getValue().getTransactionType());
        assertEquals("1234567890", event.getValue().getFromAccountNumber());
        assertEquals("NOVA-CREDIT-CARD-ACCOUNT", event.getValue().getToAccountNumber());
    }

    @Test
    void creditCardPaymentCannotDebitAnotherCustomersAccount() {
        CustomerProfileResponse profile = new CustomerProfileResponse();
        ReflectionTestUtils.setField(profile, "customerId", "CUST-1");
        when(customerClient.getMyProfile()).thenReturn(profile);
        Account otherCustomerAccount = new Account();
        otherCustomerAccount.setAccountNumber("9876543210");
        otherCustomerAccount.setCustomerId("CUST-2");
        when(accountRepository.findByAccountNumberForUpdate("9876543210"))
                .thenReturn(Optional.of(otherCustomerAccount));

        assertThrows(AccessDeniedException.class, () -> accountService.debitCreditCardPayment(
                new LoanBalanceRequest("CC-PAY-OP2", "CUST-1", "9876543210", new BigDecimal("25.00"))));
    }

    @Test
    void cardCashAdvanceCreditsAnyNominatedNovaAccountAndIsIdempotent() {
        Account recipient = new Account();
        recipient.setAccountNumber("9876543210");
        recipient.setCustomerId("CUST-2");
        recipient.setAccountType(AccountType.SAVINGS);
        recipient.setAccountStatus(AccountStatus.ACTIVE);
        recipient.setBalance(new BigDecimal("25.00"));
        recipient.setCurrency("INR");
        when(operationRepository.findById("CC-ADV-7-OP1")).thenReturn(Optional.empty());
        when(accountRepository.findByAccountNumberForUpdate("9876543210"))
                .thenReturn(Optional.of(recipient));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CashAdvanceCreditRequest request = new CashAdvanceCreditRequest(
                "CC-ADV-7-OP1", "CUST-1", "9876543210",
                new BigDecimal("500.00"), new BigDecimal("250.00"));

        var firstResponse = accountService.creditCardCashAdvance(request);

        LoanBalanceOperation savedOperation = new LoanBalanceOperation();
        savedOperation.setOperationId("CC-ADV-7-OP1");
        savedOperation.setCustomerId("CUST-1");
        savedOperation.setAccountNumber("9876543210");
        savedOperation.setOperationType("CARD_CASH_ADVANCE");
        savedOperation.setAmount(new BigDecimal("500.00"));
        when(operationRepository.findById("CC-ADV-7-OP1")).thenReturn(Optional.of(savedOperation));
        BankRevenueLedgerEntry savedRevenueEntry = new BankRevenueLedgerEntry();
        savedRevenueEntry.setOperationId("CC-ADV-7-OP1");
        savedRevenueEntry.setBankAccountId(BankRevenueLedgerEntry.CREDIT_CARD_CASH_ADVANCE_ACCOUNT);
        savedRevenueEntry.setAmount(new BigDecimal("250.00"));
        when(bankRevenueLedgerRepository.findById("CC-ADV-7-OP1"))
                .thenReturn(Optional.of(savedRevenueEntry));
        var retryResponse = accountService.creditCardCashAdvance(request);

        assertEquals(new BigDecimal("525.00"), firstResponse.balance());
        assertEquals(firstResponse.balance(), retryResponse.balance());
        verify(operationRepository, times(1)).save(any(LoanBalanceOperation.class));
        var savedRevenue = org.mockito.ArgumentCaptor.forClass(BankRevenueLedgerEntry.class);
        verify(bankRevenueLedgerRepository).save(savedRevenue.capture());
        assertEquals(new BigDecimal("250.00"), savedRevenue.getValue().getAmount());
        assertEquals(BankRevenueLedgerEntry.CREDIT_CARD_CASH_ADVANCE_ACCOUNT,
                savedRevenue.getValue().getBankAccountId());
        var event = org.mockito.ArgumentCaptor.forClass(LoanTransactionEvent.class);
        verify(loanTransactionEventPublisher).publish(event.capture());
        assertEquals("CARD_CASH_ADVANCE", event.getValue().getTransactionType());
        assertEquals("9876543210", event.getValue().getToAccountNumber());
    }

    @Test
    void cashAdvanceCanCreditAnotherNovaCustomersActiveAccount() {
        Account recipient = new Account();
        recipient.setAccountNumber("9876543210");
        recipient.setCustomerId("CUST-2");
        recipient.setAccountType(AccountType.SAVINGS);
        recipient.setAccountStatus(AccountStatus.ACTIVE);
        recipient.setBalance(new BigDecimal("25.00"));
        recipient.setCurrency("INR");
        when(accountRepository.findByAccountNumberForUpdate("9876543210"))
                .thenReturn(Optional.of(recipient));
        CashAdvanceCreditRequest request = new CashAdvanceCreditRequest(
                "CC-ADV-7-OP2", "CUST-1", "9876543210",
                new BigDecimal("500.00"), new BigDecimal("250.00"));

        var response = accountService.creditCardCashAdvance(request);

        assertEquals(new BigDecimal("525.00"), response.balance());
        verify(accountRepository).save(recipient);
        verify(bankRevenueLedgerRepository).save(any(BankRevenueLedgerEntry.class));
    }
}
