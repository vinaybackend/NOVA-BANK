package com.nova.bank.account.dto;

import com.nova.bank.account.entities.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class CreateAccountRequest {

    @NotBlank(message = "Customer ID is required")
    @Size(max = 30, message = "Customer ID must not exceed 30 characters")
    private String customerId;

    @NotNull(message = "Account type is required")
    private AccountType accountType;

    private BigDecimal balance;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be a 3-letter code")
    private String currency;

    @NotBlank(message = "Branch ID is required")
    @Size(max = 30, message = "Branch ID must not exceed 30 characters")
    private String branchCode;

    private String email;
    private String name;

    private String mobileNumber;

    private LocalDate dob;

}