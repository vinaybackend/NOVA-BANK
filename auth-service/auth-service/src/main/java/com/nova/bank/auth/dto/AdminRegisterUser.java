package com.nova.bank.auth.dto;

import com.nova.bank.auth.entites.Role;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AdminRegisterUser {
    @NotBlank
    private String name;
    @Email
    private String email;
    @NotBlank(message = "password required min 5 (character and digit.")
    private String password;
    @NotBlank(message = "mobile number required ")
    @Size(min = 10, max = 10, message = "10 digit required")
    private String phone;
    private String branchCode;
    private String branchName;
    private String ifsc;

    @NotNull(message = "Date of Birth is required")
    @Past(message = "Date of Birth must be in the past")
    private LocalDate dob;

    private String roleName;
}
