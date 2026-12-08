package com.nova.bank.auth.services;

public interface SmsSender {

    void sendOtp(String mobileNumber, String otp);

}
