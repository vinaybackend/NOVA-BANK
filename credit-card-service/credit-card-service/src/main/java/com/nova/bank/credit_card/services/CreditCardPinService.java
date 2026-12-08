package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class CreditCardPinService {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;

    private final CreditCardApplicationRepository applications;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public CreditCardPinService(CreditCardApplicationRepository applications) {
        this.applications = applications;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PinResult verify(Long applicationId, String customerId, String pin) {
        CreditCardApplication application = findOwnedCard(applicationId, customerId);
        if (application.getCardPinHash() == null) {
            return PinResult.NOT_CONFIGURED;
        }
        if (isLocked(application)) {
            return PinResult.LOCKED;
        }
        if (!passwordEncoder.matches(pin, application.getCardPinHash())) {
            return recordFailedAttempt(application);
        }
        application.setCardPinFailedAttempts(0).setCardPinLockedUntil(null);
        applications.save(application);
        return PinResult.VERIFIED;
    }

    @Transactional
    public PinResult setPin(Long applicationId, String customerId, String currentPin, String newPin) {
        CreditCardApplication application = findOwnedCard(applicationId, customerId);
        if (!application.isCardActive() || application.getStatus() != CreditCardApplicationStatus.ACTIVE) {
            return PinResult.CARD_NOT_ACTIVE;
        }
        if (application.getCardPinHash() != null) {
            if (isLocked(application)) {
                return PinResult.LOCKED;
            }
            if (currentPin == null || !passwordEncoder.matches(currentPin, application.getCardPinHash())) {
                return recordFailedAttempt(application);
            }
        }
        application.setCardPinHash(passwordEncoder.encode(newPin))
                .setPinSet(true)
                .setCardPinFailedAttempts(0)
                .setCardPinLockedUntil(null);
        applications.save(application);
        return PinResult.SET;
    }

    private CreditCardApplication findOwnedCard(Long applicationId, String customerId) {
        CreditCardApplication application = applications.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card not found"));
        if (!application.getCustomerIdentifier().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This card belongs to another customer");
        }
        return application;
    }

    private boolean isLocked(CreditCardApplication application) {
        LocalDateTime lockedUntil = application.getCardPinLockedUntil();
        if (lockedUntil == null) {
            return false;
        }
        if (lockedUntil.isAfter(LocalDateTime.now())) {
            return true;
        }
        application.setCardPinFailedAttempts(0).setCardPinLockedUntil(null);
        return false;
    }

    private PinResult recordFailedAttempt(CreditCardApplication application) {
        int failedAttempts = application.getCardPinFailedAttempts() + 1;
        application.setCardPinFailedAttempts(failedAttempts);
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            application.setCardPinLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
        }
        applications.save(application);
        return failedAttempts >= MAX_FAILED_ATTEMPTS ? PinResult.LOCKED : PinResult.INVALID;
    }

    public enum PinResult {
        VERIFIED,
        SET,
        NOT_CONFIGURED,
        INVALID,
        LOCKED,
        CARD_NOT_ACTIVE
    }
}
