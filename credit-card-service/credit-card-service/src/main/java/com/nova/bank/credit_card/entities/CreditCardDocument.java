package com.nova.bank.credit_card.entities;

import com.nova.bank.credit_card.enums.CreditCardDocumentType;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="credit_card_documents")
public class CreditCardDocument {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="application_id",nullable=false)
    private CreditCardApplication application;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private CreditCardDocumentType documentType;
    @Column(nullable=false)
    private String fileName;
    @Column(nullable=false)
    private String storedPath;
    @Column(nullable=false)
    private LocalDateTime uploadedAt;
    private Boolean verified = false;
    @Column(name="reviewed_by", length=150)
    private String reviewedBy;
    @Column(name="review_notes", length=1000)
    private String reviewNotes;

    @PrePersist
    public void onCreate() {
        uploadedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public CreditCardDocument setId(Long v) {
        id = v;
        return this;
    }

    public CreditCardApplication getApplication() {
        return application;
    }

    public CreditCardDocument setApplication(CreditCardApplication v) {
        application = v;
        return this;
    }

    public CreditCardDocumentType getDocumentType() {
        return documentType;
    }

    public CreditCardDocument setDocumentType(CreditCardDocumentType v) {
        documentType = v;
        return this;
    }

    public String getFileName() {
        return fileName;
    }

    public CreditCardDocument setFileName(String v) {
        fileName = v;
        return this;
    }

    public String getStoredPath() {
        return storedPath;
    }

    public CreditCardDocument setStoredPath(String v) {
        storedPath = v;
        return this;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public CreditCardDocument setUploadedAt(LocalDateTime v) {
        uploadedAt = v;
        return this;
    }

    public boolean isVerified() {
        return Boolean.TRUE.equals(verified);
    }

    public CreditCardDocument setVerified(boolean v) {
        verified = v;
        return this;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public CreditCardDocument setReviewedBy(String v) {
        reviewedBy = v;
        return this;
    }

    public String getReviewNotes() {
        return reviewNotes;
    }

    public CreditCardDocument setReviewNotes(String v) {
        reviewNotes = v;
        return this;
    }
}
