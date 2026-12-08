package com.nova.bank.credit_card.dto.response;
import com.nova.bank.credit_card.enums.CreditCardDisputeStatus;
import java.time.LocalDateTime;
public record CreditCardDisputeResponse(Long id,Long applicationId,Long transactionId,String reason,String description,CreditCardDisputeStatus status,LocalDateTime createdAt) {}

