package com.nova.bank.auth.services;

import com.nova.bank.auth.exception.UserNotFound;
import com.nova.bank.auth.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class OtpServiceImpl implements OtpService {

    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;
    private final SmsSender smsSender;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${nova.auth.otp.expiry-seconds}")
    private long expirySeconds;

    @Value("${nova.auth.otp.hmac-secret}")
    private String hmacSecret;

    public OtpServiceImpl(UserRepository userRepository, StringRedisTemplate redisTemplate, SmsSender smsSender) {
        this.userRepository = userRepository;
        this.redisTemplate = redisTemplate;
        this.smsSender = smsSender;
    }

    @Override
    public String requestOtp(String mobileNumber, LocalDate dob) {


        String requestId = UUID.randomUUID().toString().substring(0,6);

        // Check whether this mobile number belongs to a user.
        var user = userRepository.findByPhone(mobileNumber);

        if (!user.get().getDob().equals(dob)) {
            throw new UserNotFound("The Date of Birth does not match our records for this mobile number." + dob);
        }



        // Return a generic response even if the number is not registered.
        if (user.isEmpty()) {
            return requestId;
        }

        // Generate a secure six-digit OTP.
        int number = secureRandom.nextInt(1_000_000);

        String otp = String.format("%06d", number);

        // Protect the OTP before storing it.
        String protectedOtp = generateHmac(requestId, mobileNumber, otp);

        // Store protected OTP in Redis for five minutes.
        String redisKey = "OTP:REQUEST:" + requestId;

        redisTemplate.opsForValue().set(redisKey, protectedOtp, expirySeconds, TimeUnit.SECONDS);

        // Send OTP using the configured SMS sender.
        smsSender.sendOtp(mobileNumber, otp);

        return requestId;
    }


    private String generateHmac(String requestId, String mobileNumber, String otp) {

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");

            mac.init(secretKey);

            String data = requestId + ":" + mobileNumber + ":" + otp;

            byte[] result = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(result);

        } catch (Exception exception) {
            throw new IllegalStateException("Unable to protect OTP", exception);
        }
    }


    @Override
    public boolean verifyOtp(String requestId, String mobileNumber, String otp) {

        String otpKey = "OTP:REQUEST:" + requestId;
        String attemptsKey = "OTP:ATTEMPTS:" + requestId;

        // Check whether this mobile number is registered.
        var user = userRepository.findByPhone(mobileNumber);

        if (user.isEmpty()) {
            return false;
        }

        // Get the protected OTP from Redis.
        String storedOtp = redisTemplate.opsForValue().get(otpKey);

        if (storedOtp == null) {
            return false; // Expired or already used
        }

        // Increase verification attempts.
        Long attempts = redisTemplate.opsForValue().increment(attemptsKey);

        if (attempts != null && attempts == 1) {
            redisTemplate.expire(attemptsKey, 60, TimeUnit.SECONDS);
        }

        if (attempts != null && attempts > 5) {
            redisTemplate.delete(otpKey);
            redisTemplate.delete(attemptsKey);
            return false;
        }

        // Generate the expected protected OTP.
        String expectedOtp = generateHmac(requestId, mobileNumber, otp);

        // Compare protected values safely.
        boolean isValid = MessageDigest.isEqual(storedOtp.getBytes(StandardCharsets.UTF_8), expectedOtp.getBytes(StandardCharsets.UTF_8));

        if (!isValid) {
            return false;
        }

        // Consume OTP after successful verification.
        redisTemplate.delete(otpKey);
        redisTemplate.delete(attemptsKey);

        return true;
    }


}

