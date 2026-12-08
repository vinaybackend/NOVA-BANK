package com.nova.bank.auth.dto;

public record OtpRequestResponse(
        String message,
        String requestId,
        long expiresInSeconds
) {
}
