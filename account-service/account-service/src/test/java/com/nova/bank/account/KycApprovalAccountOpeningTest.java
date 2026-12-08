package com.nova.bank.account;

import com.nova.bank.account.clients.AuthClient;
import com.nova.bank.account.clients.BranchClient;
import com.nova.bank.account.clients.CustomerClient;
import com.nova.bank.account.clients.EmployeeClient;
import com.nova.bank.account.clients.branch.BranchResponse;
import com.nova.bank.account.clients.branch.BranchStatus;
import com.nova.bank.account.dto.CreateAccountRequest;
import com.nova.bank.account.entities.Account;
import com.nova.bank.account.entities.AccountType;
import com.nova.bank.account.producer.AccountEvenPublisher;
import com.nova.bank.account.producer.LoanTransactionEventPublisher;
import com.nova.bank.account.repositories.AccountRepository;
import com.nova.bank.account.repositories.BankRevenueLedgerRepository;
import com.nova.bank.account.repositories.LoanBalanceOperationRepository;
import com.nova.bank.account.services.AccountService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KycApprovalAccountOpeningTest {

    @Test
    void opensAccountWithZeroBalanceWhenCustomerHasNoOpeningDeposit() {
        AccountRepository accountRepository = mock(AccountRepository.class);
        BranchClient branchClient = mock(BranchClient.class);
        BranchResponse branch = mock(BranchResponse.class);
        when(branch.status()).thenReturn(BranchStatus.ACTIVE);
        when(branch.branchCode()).thenReturn("NOVA26Q");
        when(branch.branchName()).thenReturn("Nova Branch");
        when(branch.ifscCode()).thenReturn("NOVA0000026");
        when(branchClient.getBranchById("NOVA26Q")).thenReturn(branch);
        when(accountRepository.findByCustomerIdAndAccountType("CUST-1", AccountType.SAVINGS))
                .thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AccountService accountService = new AccountService(
                mock(CustomerClient.class),
                accountRepository,
                branchClient,
                mock(AccountEvenPublisher.class),
                mock(AuthClient.class),
                mock(LoanBalanceOperationRepository.class),
                mock(BankRevenueLedgerRepository.class),
                mock(LoanTransactionEventPublisher.class),
                mock(EmployeeClient.class));

        CreateAccountRequest request = new CreateAccountRequest();
        request.setCustomerId("CUST-1");
        request.setAccountType(AccountType.SAVINGS);
        request.setCurrency("INR");
        request.setBranchCode("NOVA26Q");
        request.setName("Test Customer");
        request.setEmail("customer@example.com");
        request.setMobileNumber("9876543210");

        accountService.openAccountAfterKycApproval(request);

        var savedAccount = org.mockito.ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(savedAccount.capture());
        assertEquals(BigDecimal.ZERO, savedAccount.getValue().getBalance());
    }
}
