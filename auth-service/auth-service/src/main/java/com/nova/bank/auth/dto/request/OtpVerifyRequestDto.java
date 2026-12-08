package com.nova.bank.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpVerifyRequestDto(

        @NotBlank String requestId,

        @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid Indian mobile number with +91") String mobileNumber,

        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "OTP must contain exactly 6 digits") String otp

) {
}

