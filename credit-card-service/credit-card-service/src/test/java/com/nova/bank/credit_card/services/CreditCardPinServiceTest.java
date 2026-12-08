package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.enums.CreditCardApplicationStatus;
import com.nova.bank.credit_card.repositories.CreditCardApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;

class CreditCardPinServiceTest {
    private final CreditCardApplicationRepository applications = mock(CreditCardApplicationRepository.class);
    private final CreditCardPinService service = new CreditCardPinService(applications);
    private final CreditCardApplication card = new CreditCardApplication()
            .setCustomerIdentifier("customer-1")
            .setCardActive(true)
            .setStatus(CreditCardApplicationStatus.ACTIVE);

    @BeforeEach
    void setUp() {
        when(applications.findByIdForUpdate(1L)).thenReturn(Optional.of(card));
    }

    @Test
    void storesOnlyHashedPinAndVerifiesIt() {
        assertEquals(CreditCardPinService.PinResult.SET, service.setPin(1L, "customer-1", null, "1234"));

        assertNotEquals("1234", card.getCardPinHash());
        assertTrue(new BCryptPasswordEncoder().matches("1234", card.getCardPinHash()));
        assertEquals(CreditCardPinService.PinResult.VERIFIED, service.verify(1L, "customer-1", "1234"));
        verify(applications, times(2)).save(card);
    }

    @Test
    void reportsUnconfiguredPinInsteadOfAuthorizingUsage() {
        assertEquals(CreditCardPinService.PinResult.NOT_CONFIGURED, service.verify(1L, "customer-1", "1234"));
    }

    @Test
    void locksPinAfterFiveFailedAttempts() {
        card.setCardPinHash(new BCryptPasswordEncoder().encode("1234"));

        for (int attempt = 0; attempt < 4; attempt++) {
            assertEquals(CreditCardPinService.PinResult.INVALID, service.verify(1L, "customer-1", "9999"));
        }
        assertEquals(CreditCardPinService.PinResult.LOCKED, service.verify(1L, "customer-1", "9999"));
        assertEquals(CreditCardPinService.PinResult.LOCKED, service.verify(1L, "customer-1", "1234"));
    }
}
