package com.nova.bank.credit_card.entities;

import com.nova.bank.credit_card.enums.CreditCardDisputeStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="credit_card_disputes")
public class CreditCardDispute {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="application_id",nullable=false)
    private CreditCardApplication application;
    @Column(nullable=false)
    private Long transactionId;
    @Column(nullable=false)
    private String reason;
    @Column(length=2000)
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private CreditCardDisputeStatus status;
    @Column(nullable=false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate(){createdAt=LocalDateTime.now();if(status==null)status=CreditCardDisputeStatus.OPEN;}

    public Long getId() {
        return id;
    }

    public CreditCardDispute setId(Long v) {
        id = v;
        return this;
    }

    public CreditCardApplication getApplication() {
        return application;
    }

    public CreditCardDispute setApplication(CreditCardApplication v) {
        application = v;
        return this;
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public CreditCardDispute setTransactionId(Long v) {
        transactionId = v;
        return this;
    }

    public String getReason() {
        return reason;
    }

    public CreditCardDispute setReason(String v) {
        reason = v;
        return this;
    }

    public String getDescription() {
        return description;
    }

    public CreditCardDispute setDescription(String v) {
        description = v;
        return this;
    }

    public CreditCardDisputeStatus getStatus() {
        return status;
    }

    public CreditCardDispute setStatus(CreditCardDisputeStatus v) {
        status = v;
        return this;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public CreditCardDispute setCreatedAt(LocalDateTime v) {
        createdAt = v;
        return this;
    }
}

