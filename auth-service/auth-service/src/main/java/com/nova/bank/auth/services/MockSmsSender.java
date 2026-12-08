package com.nova.bank.auth.services;

import org.springframework.stereotype.Service;

@Service
public class MockSmsSender implements SmsSender {

    @Override
    public void sendOtp(String mobileNumber, String otp) {

        System.out.println("Development OTP for " + mobileNumber + ": " + otp);

    }
}
