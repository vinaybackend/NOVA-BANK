package com.nova.bank.transaction.consumer;

import com.nova.bank.transaction.entities.Transaction;
import com.nova.bank.transaction.entities.TransactionStatus;
import com.nova.bank.transaction.entities.TransactionType;
import com.nova.bank.transaction.repositories.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoanTransactionEventConsumerTest {

    @Test
    void persistsDepositForCustomerAndBranchHistory() {
        TransactionRepository repository = mock(TransactionRepository.class);
        when(repository.existsByTransactionId("TXN-123")).thenReturn(false);
        LoanTransactionEventConsumer consumer = new LoanTransactionEventConsumer(repository);

        LoanTransactionEvent event = new LoanTransactionEvent();
        event.setTransactionId("TXN-123");
        event.setTransactionType("DEPOSIT");
        event.setToAccountNumber("ACC-123");
        event.setCustomerId("CUST-123");
        event.setBranchCode("BR-123");
        event.setAmount(new BigDecimal("250.00"));
        event.setCurrency("INR");
        event.setTransactionStatus("SUCCESS");
        event.setReference("DEP-123");
        event.setDescription("Branch cash deposit");
        event.setPerformedBy("branch.manager");

        consumer.consumeLoanEvent(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(transactionCaptor.capture());
        Transaction saved = transactionCaptor.getValue();
        assertEquals(TransactionType.DEPOSIT, saved.getTransactionType());
        assertEquals(TransactionStatus.SUCCESS, saved.getTransactionStatus());
        assertEquals("ACC-123", saved.getAccountNumber());
        assertEquals("CUST-123", saved.getCustomerId());
        assertEquals("BR-123", saved.getBranchCode());
        assertEquals(new BigDecimal("250.00"), saved.getAmount());
        assertEquals("branch.manager", saved.getPerformedBy());
    }

    @Test
    void persistsCreditCardCashAdvanceAsSuccessfulAccountCredit() {
        TransactionRepository repository = mock(TransactionRepository.class);
        when(repository.existsByTransactionId("TXN-CC-123")).thenReturn(false);
        LoanTransactionEventConsumer consumer = new LoanTransactionEventConsumer(repository);

        LoanTransactionEvent event = new LoanTransactionEvent();
        event.setTransactionId("TXN-CC-123");
        event.setTransactionType("CARD_CASH_ADVANCE");
        event.setFromAccountNumber("NOVA-CREDIT-FACILITY");
        event.setToAccountNumber("ACC-456");
        event.setCustomerId("CUST-456");
        event.setBranchCode("BR-456");
        event.setAmount(new BigDecimal("1000.00"));
        event.setCurrency("INR");
        event.setTransactionStatus("SUCCESS");
        event.setReference("CC-ADV-123");
        event.setDescription("Credit-card cash advance");

        consumer.consumeLoanEvent(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(transactionCaptor.capture());
        Transaction saved = transactionCaptor.getValue();
        assertEquals(TransactionType.CREDIT, saved.getTransactionType());
        assertEquals(TransactionStatus.SUCCESS, saved.getTransactionStatus());
        assertEquals("ACC-456", saved.getAccountNumber());
        assertEquals("NOVA-CREDIT-FACILITY", saved.getFromAccountNumber());
        assertEquals("ACC-456", saved.getToAccountNumber());
        assertEquals("BR-456", saved.getBranchCode());
        assertEquals(new BigDecimal("1000.00"), saved.getAmount());
    }

    @Test
    void persistsCreditCardRepaymentAsAccountDebit() {
        TransactionRepository repository = mock(TransactionRepository.class);
        when(repository.existsByTransactionId("TXN-CC-PAY-123")).thenReturn(false);
        LoanTransactionEventConsumer consumer = new LoanTransactionEventConsumer(repository);

        LoanTransactionEvent event = new LoanTransactionEvent();
        event.setTransactionId("TXN-CC-PAY-123");
        event.setTransactionType("CARD_PAYMENT");
        event.setFromAccountNumber("ACC-789");
        event.setToAccountNumber("NOVA-CREDIT-CARD-ACCOUNT");
        event.setCustomerId("CUST-789");
        event.setBranchCode("BR-789");
        event.setAmount(new BigDecimal("106.62"));
        event.setCurrency("INR");
        event.setTransactionStatus("SUCCESS");
        event.setReference("CC-PAY-123");

        consumer.consumeLoanEvent(event);

        ArgumentCaptor<Transaction> transactionCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(repository).save(transactionCaptor.capture());
        Transaction saved = transactionCaptor.getValue();
        assertEquals(TransactionType.CARD_PAYMENT, saved.getTransactionType());
        assertEquals(TransactionStatus.SUCCESS, saved.getTransactionStatus());
        assertEquals("ACC-789", saved.getAccountNumber());
        assertEquals("ACC-789", saved.getFromAccountNumber());
        assertEquals("NOVA-CREDIT-CARD-ACCOUNT", saved.getToAccountNumber());
        assertEquals("Credit-card repayment", saved.getDescription());
        assertEquals(new BigDecimal("106.62"), saved.getAmount());
    }
}
