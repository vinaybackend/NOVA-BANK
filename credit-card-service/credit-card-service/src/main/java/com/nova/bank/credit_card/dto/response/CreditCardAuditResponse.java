package com.nova.bank.credit_card.dto.response;

import java.time.LocalDateTime;

public record CreditCardAuditResponse(
        Long id,
        Long applicationId,
        String applicationReference,
        String action,
        String actor,
        String previousStatus,
        String newStatus,
        String details,
        LocalDateTime createdAt
) {}

