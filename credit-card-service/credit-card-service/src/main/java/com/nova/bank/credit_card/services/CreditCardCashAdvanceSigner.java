package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.dto.request.AccountCashAdvanceRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Component
public class CreditCardCashAdvanceSigner {

    @Value("${nova.credit-card.cash-advance.shared-secret:}")
    private String sharedSecret;

    public String sign(AccountCashAdvanceRequest request) {
        if (sharedSecret == null || sharedSecret.isBlank()) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                    "Cash advances are disabled; configure NOVA_CREDIT_CARD_CASH_ADVANCE_SHARED_SECRET " + "in both account-service and credit-card-service, then restart both services");
        }
        try {
            String payload = String.join("|", request.operationId(), request.customerId(), request.accountNumber(), request.amount().setScale(2).toPlainString(), request.fee().setScale(2).toPlainString());
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(sharedSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Could not sign credit-card cash advance request", ex);
        }
    }
}
