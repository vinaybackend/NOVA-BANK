package com.nova.bank.account.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "employee-service", configuration = FeignClientConfig.class)
public interface EmployeeClient {
    @GetMapping("/api/v1/employees/active-check")
    Void requireActiveEmployee();
}

