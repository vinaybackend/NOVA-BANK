package com.nova.bank.credit_card.clients;

import java.time.LocalDate;

public record CustomerProfileResponse(
        String customerId,
        String name,
        LocalDate dateOfBirth,
        String email,
        String mobileNumber,
        String permanentAddress,
        String permanentCity,
        String permanentState,
        String permanentPinCode,
        String communicationAddress
) {
}
