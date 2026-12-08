package com.nova.bank.account.security;

import com.nova.bank.account.dto.CashAdvanceCreditRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class CreditCardCashAdvanceSignatureVerifier {

    @Value("${nova.credit-card.cash-advance.shared-secret:}")
    private String sharedSecret;

    public boolean isValid(CashAdvanceCreditRequest request, String signature) {
        if (sharedSecret == null || sharedSecret.isBlank() || signature == null || signature.isBlank()) {
            return false;
        }
        if (request == null || request.operationId() == null || request.customerId() == null
                || request.accountNumber() == null || request.amount() == null || request.fee() == null) {
            return false;
        }
        try {
            String payload = String.join("|",
                    request.operationId(),
                    request.customerId(),
                    request.accountNumber(),
                    request.amount().setScale(2).toPlainString(),
                    request.fee().setScale(2).toPlainString());
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(sharedSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            byte[] provided = HexFormat.of().parseHex(signature);
            return MessageDigest.isEqual(expected, provided);
        } catch (IllegalArgumentException ex) {
            return false;
        } catch (Exception ex) {
            throw new IllegalStateException("Could not verify credit-card service signature", ex);
        }
    }
}
