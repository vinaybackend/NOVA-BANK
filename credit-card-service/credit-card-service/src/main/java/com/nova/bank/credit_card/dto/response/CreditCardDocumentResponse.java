package com.nova.bank.credit_card.dto.response;

import com.nova.bank.credit_card.enums.CreditCardDocumentType;
import java.time.LocalDateTime;

public record CreditCardDocumentResponse(Long id, Long applicationId, CreditCardDocumentType documentType,
                                         String fileName, boolean verified, String reviewedBy,
                                         String reviewNotes, LocalDateTime uploadedAt) {}
