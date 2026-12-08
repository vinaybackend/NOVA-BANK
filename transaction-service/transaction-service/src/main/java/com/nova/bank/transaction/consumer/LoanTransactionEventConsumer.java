package com.nova.bank.transaction.consumer;

import com.nova.bank.transaction.entities.Transaction;
import com.nova.bank.transaction.entities.TransactionStatus;
import com.nova.bank.transaction.entities.TransactionType;
import com.nova.bank.transaction.repositories.TransactionRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LoanTransactionEventConsumer {
    private final TransactionRepository transactionRepository;

    public LoanTransactionEventConsumer(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @KafkaListener(topics = "transaction-topic", groupId = "loan-transaction-history")
    public void consumeLoanEvent(LoanTransactionEvent event) {
        if (event == null || event.getTransactionId() == null
                || !("DISBURSEMENT".equalsIgnoreCase(event.getTransactionType())
                    || "PAYMENT".equalsIgnoreCase(event.getTransactionType())
                    || "CARD_CASH_ADVANCE".equalsIgnoreCase(event.getTransactionType())
                    || "CARD_PAYMENT".equalsIgnoreCase(event.getTransactionType())
                    || "DEPOSIT".equalsIgnoreCase(event.getTransactionType()))) {
            return;
        }
        if (transactionRepository.existsByTransactionId(event.getTransactionId())) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        boolean deposit = "DEPOSIT".equalsIgnoreCase(event.getTransactionType());
        boolean credit = deposit || "DISBURSEMENT".equalsIgnoreCase(event.getTransactionType())
                || "CARD_CASH_ADVANCE".equalsIgnoreCase(event.getTransactionType());
        String accountNumber = credit
                ? event.getToAccountNumber() : event.getFromAccountNumber();
        boolean cashAdvance = "CARD_CASH_ADVANCE".equalsIgnoreCase(event.getTransactionType());
        boolean cardPayment = "CARD_PAYMENT".equalsIgnoreCase(event.getTransactionType());
        Transaction transaction = Transaction.builder()
                .transactionId(event.getTransactionId())
                .accountHolderName(event.getCustomerName())
                .accountNumber(accountNumber)
                .fromAccountNumber(event.getFromAccountNumber())
                .toAccountNumber(event.getToAccountNumber())
                .customerId(event.getCustomerId())
                .branchCode(event.getBranchCode())
                .transactionType(deposit
                        ? TransactionType.DEPOSIT
                        : cashAdvance ? TransactionType.CREDIT
                        : cardPayment ? TransactionType.CARD_PAYMENT : TransactionType.LOAN)
                .amount(event.getAmount())
                .currency(event.getCurrency() == null ? "INR" : event.getCurrency())
                .transactionStatus(TransactionStatus.SUCCESS)
                .reference(event.getReference())
                .description(deposit
                        ? event.getDescription()
                        : cashAdvance
                            ? "Credit-card cash advance"
                            : cardPayment
                                ? "Credit-card repayment"
                            : "DISBURSEMENT".equalsIgnoreCase(event.getTransactionType())
                                ? "Loan amount disbursed" : "EMI payment successful")
                .performedBy(event.getPerformedBy() == null ? "SYSTEM" : event.getPerformedBy())
                .createdAt(now)
                .updatedAt(now)
                .build();
        transactionRepository.save(transaction);
    }
}
