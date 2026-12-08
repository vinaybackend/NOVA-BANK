package com.nova.bank.credit_card.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class CardNumberService {
    private static final int PAN_LENGTH = 16;
    private static final int GCM_TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String encryptionKey;

    public CardNumberService(@Value("${nova.credit-card.pan.encryption-key:}") String encryptionKey) {
        this.encryptionKey = encryptionKey;
    }

    public String generate() {
        requireKey();
        StringBuilder pan = new StringBuilder("9900");
        while (pan.length() < PAN_LENGTH - 1) {
            pan.append(RANDOM.nextInt(10));
        }
        pan.append(checkDigit(pan.toString()));
        return pan.toString();
    }

    public String normalize(String cardNumber) {
        if (cardNumber == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid 16-digit card number");
        }
        String normalized = cardNumber.replaceAll("\\s", "");
        if (!normalized.matches("[0-9]{16}") || !hasValidCheckDigit(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid 16-digit card number");
        }
        return normalized;
    }

    public String fingerprint(String cardNumber) {
        String normalized = normalize(cardNumber);
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(deriveKey("fingerprint"), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not fingerprint credit-card number", exception);
        }
    }

    public String encrypt(String cardNumber) {
        String normalized = normalize(cardNumber);
        try {
            byte[] iv = new byte[12];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionSecret(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(normalized.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return Base64.getEncoder().encodeToString(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not encrypt credit-card number", exception);
        }
    }

    public String decrypt(String encryptedCardNumber) {
        try {
            byte[] payload = Base64.getDecoder().decode(encryptedCardNumber);
            byte[] iv = new byte[12];
            System.arraycopy(payload, 0, iv, 0, iv.length);
            byte[] encrypted = new byte[payload.length - iv.length];
            System.arraycopy(payload, iv.length, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionSecret(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not decrypt credit-card number", exception);
        }
    }

    private SecretKeySpec encryptionSecret() throws Exception {
        return new SecretKeySpec(deriveKey("encryption"), "AES");
    }

    private byte[] deriveKey(String purpose) throws Exception {
        return MessageDigest.getInstance("SHA-256")
                .digest((purpose + ":" + requireKey()).getBytes(StandardCharsets.UTF_8));
    }

    private String requireKey() {
        if (encryptionKey == null || encryptionKey.length() < 32) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Configure NOVA_CREDIT_CARD_PAN_ENCRYPTION_KEY with at least 32 characters "
                            + "before issuing or using credit cards");
        }
        return encryptionKey;
    }

    private static int checkDigit(String partialPan) {
        int sum = 0;
        boolean doubleDigit = true;
        for (int index = partialPan.length() - 1; index >= 0; index--) {
            int digit = partialPan.charAt(index) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return (10 - sum % 10) % 10;
    }

    private static boolean hasValidCheckDigit(String pan) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int index = pan.length() - 1; index >= 0; index--) {
            int digit = pan.charAt(index) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
