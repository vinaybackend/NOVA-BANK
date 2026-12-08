package com.nova.bank.auth.services;

import java.time.LocalDate;

public interface OtpService {

    String requestOtp(String mobileNumber, LocalDate dob);

    boolean verifyOtp(String requestId, String mobileNumber, String otp);

}
