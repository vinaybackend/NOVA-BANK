package com.nova.bank.credit_card.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service", configuration = CustomerClientConfig.class)
public interface CustomerClient {

    @GetMapping("/api/v1/customers/me")
    CustomerProfileResponse getCurrentProfile();

    @GetMapping("/api/v1/customers/{customerId}")
    CustomerProfileResponse getCustomer(@PathVariable("customerId") String customerId);
}
