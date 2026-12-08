package com.nova.bank.credit_card.clients;

import com.nova.bank.credit_card.dto.request.AccountCashAdvanceRequest;
import com.nova.bank.credit_card.dto.response.AccountCashAdvanceResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "account-service", configuration = CustomerClientConfig.class)
public interface AccountClient {

    @PostMapping("/api/v1/accounts/internal/card-cash-advance")
    AccountCashAdvanceResponse creditCardCashAdvance(@RequestBody AccountCashAdvanceRequest request, @RequestHeader("X-NOVA-CREDIT-SIGNATURE") String signature);

    @PostMapping("/api/v1/accounts/internal/credit-card-payment")
    AccountCardPaymentResponse debitCreditCardPayment(@RequestBody AccountCardPaymentRequest request);
}
