package com.nova.bank.credit_card.entities;

import com.nova.bank.credit_card.enums.CreditCardTransactionStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_card_transactions")
public class CreditCardTransaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private CreditCardApplication application;
    @Column(nullable=false, unique=true)
    private String transactionReference;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private CreditCardTransactionType transactionType;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private CreditCardTransactionStatus status;
    @Column(nullable=false, precision=15, scale=2)
    private BigDecimal amount;
    @Column(precision = 15, scale = 2)
    private BigDecimal cashAdvancePrincipal;
    @Column(precision = 15, scale = 2)
    private BigDecimal cashAdvanceFee;
    @Column(length = 4)
    private String destinationAccountLast4;
    @Column(length = 64)
    private String sourceAccountFingerprint;
    private String merchantName;
    private String merchantCategory;
    private Integer emiMonths;
    @Column(precision = 5, scale = 2)
    private BigDecimal emiInterestRate;
    @Column(precision = 15, scale = 2)
    private BigDecimal emiPrincipal;
    private Long repaymentPlanId;
    private Boolean convertedToEmi = false;
    private int rewardPoints;
    private Boolean unauthorized = false;
    @Column(nullable=false)
    private LocalDateTime transactionAt;

    @PrePersist
    public void onCreate() {
        transactionAt = transactionAt == null ? LocalDateTime.now() : transactionAt;
        if (transactionReference == null) transactionReference = "TXN-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0,16).toUpperCase();
        if (status == null) status = CreditCardTransactionStatus.COMPLETED;
    }

    public Long getId() {
        return id;
    }

    public CreditCardTransaction setId(Long id) {
        this.id = id;
        return this;
    }

    public CreditCardApplication getApplication() {
        return application;
    }

    public CreditCardTransaction setApplication(CreditCardApplication application) {
        this.application = application;
        return this;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public CreditCardTransaction setTransactionReference(String v) {
        transactionReference = v;
        return this;
    }

    public CreditCardTransactionType getTransactionType() {
        return transactionType;
    }

    public CreditCardTransaction setTransactionType(CreditCardTransactionType v) {
        transactionType = v;
        return this;
    }

    public CreditCardTransactionStatus getStatus() {
        return status;
    }

    public CreditCardTransaction setStatus(CreditCardTransactionStatus v) {
        status = v;
        return this;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public CreditCardTransaction setAmount(BigDecimal v) {
        amount = v;
        return this;
    }

    public BigDecimal getCashAdvancePrincipal() {
        return cashAdvancePrincipal;
    }

    public CreditCardTransaction setCashAdvancePrincipal(BigDecimal v) {
        cashAdvancePrincipal = v;
        return this;
    }

    public BigDecimal getCashAdvanceFee() {
        return cashAdvanceFee;
    }

    public CreditCardTransaction setCashAdvanceFee(BigDecimal v) {
        cashAdvanceFee = v;
        return this;
    }

    public String getDestinationAccountLast4() {
        return destinationAccountLast4;
    }

    public CreditCardTransaction setDestinationAccountLast4(String v) {
        destinationAccountLast4 = v;
        return this;
    }

    public String getSourceAccountFingerprint() {
        return sourceAccountFingerprint;
    }

    public CreditCardTransaction setSourceAccountFingerprint(String v) {
        sourceAccountFingerprint = v;
        return this;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public CreditCardTransaction setMerchantName(String v) {
        merchantName = v;
        return this;
    }

    public String getMerchantCategory() {
        return merchantCategory;
    }

    public CreditCardTransaction setMerchantCategory(String v) {
        merchantCategory = v;
        return this;
    }

    public Integer getEmiMonths() {
        return emiMonths;
    }

    public CreditCardTransaction setEmiMonths(Integer v) {
        emiMonths = v;
        return this;
    }

    public BigDecimal getEmiInterestRate() {
        return emiInterestRate;
    }

    public CreditCardTransaction setEmiInterestRate(BigDecimal v) {
        emiInterestRate = v;
        return this;
    }

    public BigDecimal getEmiPrincipal() {
        return emiPrincipal;
    }

    public CreditCardTransaction setEmiPrincipal(BigDecimal v) {
        emiPrincipal = v;
        return this;
    }

    public Long getRepaymentPlanId() {
        return repaymentPlanId;
    }

    public CreditCardTransaction setRepaymentPlanId(Long v) {
        repaymentPlanId = v;
        return this;
    }

    public boolean isConvertedToEmi() {
        return Boolean.TRUE.equals(convertedToEmi);
    }

    public CreditCardTransaction setConvertedToEmi(boolean v) {
        convertedToEmi = v;
        return this;
    }

    public int getRewardPoints() {
        return rewardPoints;
    }

    public CreditCardTransaction setRewardPoints(int v) {
        rewardPoints = v;
        return this;
    }

    public boolean isUnauthorized() {
        return Boolean.TRUE.equals(unauthorized);
    }

    public CreditCardTransaction setUnauthorized(boolean v) {
        unauthorized = v;
        return this;
    }

    public LocalDateTime getTransactionAt() {
        return transactionAt;
    }

    public CreditCardTransaction setTransactionAt(LocalDateTime v) {
        transactionAt = v;
        return this;
    }
}
