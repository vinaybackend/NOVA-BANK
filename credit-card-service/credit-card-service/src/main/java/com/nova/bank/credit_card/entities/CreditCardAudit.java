package com.nova.bank.credit_card.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="credit_card_audit")
public class CreditCardAudit {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="application_id",nullable=false)
    private CreditCardApplication application;
    @Column(nullable=false)
    private String action;
    @Column(nullable=false)
    private String actor;
    private String previousStatus;
    private String newStatus;
    @Column(length=2000)
    private String details;
    @Column(nullable=false)
    private LocalDateTime createdAt;

    @PrePersist public void onCreate() {
        createdAt=LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public CreditCardAudit setId(Long v) {
        id = v;
        return this;
    }

    public CreditCardApplication getApplication() {
        return application;
    }

    public CreditCardAudit setApplication(CreditCardApplication v) {
        application = v;
        return this;
    }

    public String getAction() {
        return action;
    }

    public CreditCardAudit setAction(String v) {
        action = v;
        return this;
    }

    public String getActor() {
        return actor;
    }

    public CreditCardAudit setActor(String v) {
        actor = v;
        return this;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public CreditCardAudit setPreviousStatus(String v) {
        previousStatus = v;
        return this;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public CreditCardAudit setNewStatus(String v) {
        newStatus = v;
        return this;
    }

    public String getDetails() {
        return details;
    }

    public CreditCardAudit setDetails(String v) {
        details = v;
        return this;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public CreditCardAudit setCreatedAt(LocalDateTime v) {
        createdAt = v;
        return this;
    }
}

