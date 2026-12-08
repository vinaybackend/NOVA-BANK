package com.nova.bank.credit_card.entities;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_card_repayment_plans")
public class CreditCardRepaymentPlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private CreditCardApplication application;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal principal;

    @Column(name = "annual_interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualInterestRate;

    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;

    @Column(name = "monthly_installment", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyInstallment;

    @Column(name = "total_payable", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalPayable;

    @Column(name = "remaining_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal remainingAmount;

    @Column(name = "installments_paid", nullable = false)
    private int installmentsPaid;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public CreditCardRepaymentPlan setId(Long id) {
        this.id = id;
        return this;
    }

    public CreditCardApplication getApplication() {
        return application;
    }

    public CreditCardRepaymentPlan setApplication(CreditCardApplication application) {
        this.application = application;
        return this;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public CreditCardRepaymentPlan setPrincipal(BigDecimal principal) {
        this.principal = principal;
        return this;
    }

    public BigDecimal getAnnualInterestRate() {
        return annualInterestRate;
    }

    public CreditCardRepaymentPlan setAnnualInterestRate(BigDecimal annualInterestRate) {
        this.annualInterestRate = annualInterestRate;
        return this;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public CreditCardRepaymentPlan setTenureMonths(int tenureMonths) {
        this.tenureMonths = tenureMonths;
        return this;
    }

    public BigDecimal getMonthlyInstallment() {
        return monthlyInstallment;
    }

    public CreditCardRepaymentPlan setMonthlyInstallment(BigDecimal monthlyInstallment) {
        this.monthlyInstallment = monthlyInstallment;
        return this;
    }

    public BigDecimal getTotalPayable() {
        return totalPayable;
    }

    public CreditCardRepaymentPlan setTotalPayable(BigDecimal totalPayable) {
        this.totalPayable = totalPayable;
        return this;
    }

    public BigDecimal getRemainingAmount() {
        return remainingAmount;
    }

    public CreditCardRepaymentPlan setRemainingAmount(BigDecimal remainingAmount) {
        this.remainingAmount = remainingAmount;
        return this;
    }

    public int getInstallmentsPaid() {
        return installmentsPaid;
    }

    public CreditCardRepaymentPlan setInstallmentsPaid(int installmentsPaid) {
        this.installmentsPaid = installmentsPaid;
        return this;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public CreditCardRepaymentPlan setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
        return this;
    }

    public boolean isActive() {
        return active;
    }

    public CreditCardRepaymentPlan setActive(boolean active) {
        this.active = active;
        return this;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
