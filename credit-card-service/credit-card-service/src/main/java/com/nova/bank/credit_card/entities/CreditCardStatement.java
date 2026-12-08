package com.nova.bank.credit_card.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="credit_card_statements", uniqueConstraints=@UniqueConstraint(name="uk_card_statement_period", columnNames={"application_id","period_start","period_end"}))
public class CreditCardStatement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="application_id",nullable=false)
    private CreditCardApplication application;
    @Column(name="period_start",nullable=false)
    private LocalDate periodStart;
    @Column(name="period_end",nullable=false)
    private LocalDate periodEnd;
    @Column(nullable=false,precision=15,scale=2)
    private BigDecimal openingBalance;
    @Column(nullable=false,precision=15,scale=2)
    private BigDecimal totalPurchases;
    @Column(nullable=false,precision=15,scale=2)
    private BigDecimal totalPayments;
    @Column(nullable=false,precision=15,scale=2)
    private BigDecimal closingBalance;
    @Column(nullable=false,precision=15,scale=2)
    private BigDecimal minimumDue;
    @Column(nullable=false)
    private LocalDate paymentDueDate;
    @Column(nullable=false)
    private LocalDateTime generatedAt;

    @PrePersist
    public void onCreate(){
        generatedAt=LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public CreditCardStatement setId(Long v) {
        id = v;
        return this;
    }

    public CreditCardApplication getApplication() {
        return application;
    }

    public CreditCardStatement setApplication(CreditCardApplication v) {
        application = v;
        return this;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public CreditCardStatement setPeriodStart(LocalDate v) {
        periodStart = v;
        return this;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public CreditCardStatement setPeriodEnd(LocalDate v) {
        periodEnd = v;
        return this;
    }

    public BigDecimal getOpeningBalance() {
        return openingBalance;
    }

    public CreditCardStatement setOpeningBalance(BigDecimal v) {
        openingBalance = v;
        return this;
    }

    public BigDecimal getTotalPurchases() {
        return totalPurchases;
    }

    public CreditCardStatement setTotalPurchases(BigDecimal v) {
        totalPurchases = v;
        return this;
    }

    public BigDecimal getTotalPayments() {
        return totalPayments;
    }

    public CreditCardStatement setTotalPayments(BigDecimal v) {
        totalPayments = v;
        return this;
    }

    public BigDecimal getClosingBalance() {
        return closingBalance;
    }

    public CreditCardStatement setClosingBalance(BigDecimal v) {
        closingBalance = v;
        return this;
    }

    public BigDecimal getMinimumDue() {
        return minimumDue;
    }

    public CreditCardStatement setMinimumDue(BigDecimal v) {
        minimumDue = v;
        return this;
    }

    public LocalDate getPaymentDueDate() {
        return paymentDueDate;
    }

    public CreditCardStatement setPaymentDueDate(LocalDate v) {
        paymentDueDate = v;
        return this;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public CreditCardStatement setGeneratedAt(LocalDateTime v) {
        generatedAt = v;
        return this;
    }
}

