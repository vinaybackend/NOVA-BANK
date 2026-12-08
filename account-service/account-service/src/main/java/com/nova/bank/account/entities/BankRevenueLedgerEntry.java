package com.nova.bank.account.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_revenue_ledger_entries")
@Getter
@Setter
@NoArgsConstructor
public class BankRevenueLedgerEntry {

    public static final String CREDIT_CARD_CASH_ADVANCE_ACCOUNT = "NOVA-CC-CASH-ADVANCE-REVENUE";

    @Id
    @Column(length = 80)
    private String operationId;

    @Column(nullable = false, length = 50)
    private String bankAccountId;

    @Column(nullable = false, length = 40)
    private String operationType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
