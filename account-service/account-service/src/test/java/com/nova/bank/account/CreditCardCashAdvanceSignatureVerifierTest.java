package com.nova.bank.account;

import com.nova.bank.account.dto.CashAdvanceCreditRequest;
import com.nova.bank.account.security.CreditCardCashAdvanceSignatureVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreditCardCashAdvanceSignatureVerifierTest {

    @Test
    void acceptsOnlyMatchingServiceSignature() throws Exception {
        String secret = "local-development-signing-key-not-for-production";
        CashAdvanceCreditRequest request = new CashAdvanceCreditRequest(
                "CC-ADV-7-operation", "CUST-1", "1234567890",
                new BigDecimal("125.00"), new BigDecimal("5.00"));
        CreditCardCashAdvanceSignatureVerifier verifier = new CreditCardCashAdvanceSignatureVerifier();
        ReflectionTestUtils.setField(verifier, "sharedSecret", secret);

        assertTrue(verifier.isValid(request, sign(request, secret)));
        assertFalse(verifier.isValid(request, sign(request, secret) + "00"));
        assertFalse(verifier.isValid(request, "not-a-signature"));
        CashAdvanceCreditRequest changedFee = new CashAdvanceCreditRequest(
                request.operationId(), request.customerId(), request.accountNumber(),
                request.amount(), new BigDecimal("6.00"));
        assertFalse(verifier.isValid(changedFee, sign(request, secret)));
    }

    @Test
    void rejectsCashAdvanceWhenServiceSecretIsNotConfigured() {
        CreditCardCashAdvanceSignatureVerifier verifier = new CreditCardCashAdvanceSignatureVerifier();
        ReflectionTestUtils.setField(verifier, "sharedSecret", "");
        CashAdvanceCreditRequest request = new CashAdvanceCreditRequest(
                "CC-ADV-7-operation", "CUST-1", "1234567890",
                new BigDecimal("125.00"), new BigDecimal("5.00"));

        assertFalse(verifier.isValid(request, "any-signature"));
    }

    private String sign(CashAdvanceCreditRequest request, String secret) throws Exception {
        String payload = String.join("|", request.operationId(), request.customerId(),
                request.accountNumber(), request.amount().setScale(2).toPlainString(),
                request.fee().setScale(2).toPlainString());
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }
}
