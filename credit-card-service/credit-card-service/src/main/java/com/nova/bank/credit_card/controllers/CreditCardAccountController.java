package com.nova.bank.credit_card.controllers;

import com.nova.bank.credit_card.dto.request.CreditCardDisputeRequest;
import com.nova.bank.credit_card.dto.request.CreditCardPurchaseRequest;
import com.nova.bank.credit_card.dto.request.CreditCardCashAdvanceRequest;
import com.nova.bank.credit_card.dto.request.CreditCardNumberTransferRequest;
import com.nova.bank.credit_card.dto.request.CreditCardPinRequest;
import com.nova.bank.credit_card.dto.request.CreditCardPaymentRequest;
import java.math.BigDecimal;
import com.nova.bank.credit_card.services.CreditCardAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/credit-card")
@Validated
public class CreditCardAccountController {
    private final CreditCardAccountService service;

    public CreditCardAccountController(CreditCardAccountService service) { this.service=service; }

    @PostMapping("/applications/{applicationId}/purchase")
    public ResponseEntity<?> purchase(@PathVariable Long applicationId,@Valid @RequestBody CreditCardPurchaseRequest request,Principal principal){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.purchase(applicationId,request,requirePrincipal(principal)));
    }

    @PutMapping("/applications/{applicationId}/pin")
    public ResponseEntity<Void> setPin(@PathVariable Long applicationId, @Valid @RequestBody CreditCardPinRequest request, Principal principal) {
        service.setPin(applicationId, request, requirePrincipal(principal));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/applications/{applicationId}/cash-advance")
    public ResponseEntity<?> cashAdvance(@PathVariable Long applicationId, @Valid @RequestBody CreditCardCashAdvanceRequest request, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.cashAdvance(applicationId, request));
    }

    @PostMapping("/transfers")
    public ResponseEntity<?> transferByCardNumber(@Valid @RequestBody CreditCardNumberTransferRequest request, Principal principal) {requirePrincipal(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.transferByCardNumber(request));
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyAuthority('ROLE_CUSTOMER','CUSTOMER')")
    public ResponseEntity<?> payByCardNumber(@Valid @RequestBody CreditCardPaymentRequest request, Principal principal) {requirePrincipal(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.payByCardNumber(request));
    }

    @GetMapping("/customer/dashboard")
    @PreAuthorize("hasAnyAuthority('ROLE_CUSTOMER','CUSTOMER')")
    public ResponseEntity<?> customerDashboard(Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(service.customerDashboard());
    }

    @GetMapping("/applications/{applicationId}/cash-advance/quote")
    public ResponseEntity<?> quoteCashAdvance(@PathVariable Long applicationId, @RequestParam BigDecimal amount, Principal principal) {
        return ResponseEntity.ok(service.quoteCashAdvance(applicationId, amount, requirePrincipal(principal)));
    }

    @PostMapping("/applications/{applicationId}/transactions/{transactionId}/emi")
    public ResponseEntity<?> convertToEmi(@PathVariable Long applicationId,@PathVariable Long transactionId,@RequestParam int months,Principal principal){
        return ResponseEntity.ok(service.convertToEmi(applicationId,transactionId,months,requirePrincipal(principal)));
    }

    @GetMapping("/applications/{applicationId}/transactions")
    public ResponseEntity<?> transactions(@PathVariable Long applicationId,Principal principal){
        return ResponseEntity.ok(service.transactions(applicationId,requirePrincipal(principal)));
    }

    @GetMapping("/staff/activities")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<?> staffActivities(@RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(service.staffActivities(page, size));
    }

    @GetMapping("/staff/portfolio")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN')")
    public ResponseEntity<?> staffPortfolio(@RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(service.staffPortfolio(page, size));
    }

    @GetMapping("/staff/transactions/{transactionId}")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<?> staffTransactionDetail(@PathVariable Long transactionId) {
        return ResponseEntity.ok(service.staffTransactionDetail(transactionId));
    }

    @PostMapping("/applications/{applicationId}/statements/generate")
    public ResponseEntity<?> generateStatement(@PathVariable Long applicationId,Principal principal){
        return ResponseEntity.ok(service.generateStatement(applicationId,requirePrincipal(principal)));
    }

    @GetMapping("/applications/{applicationId}/statements")
    public ResponseEntity<?> statements(@PathVariable Long applicationId,Principal principal){
        return ResponseEntity.ok(service.statements(applicationId,requirePrincipal(principal)));
    }

    @PostMapping("/applications/{applicationId}/disputes")
    public ResponseEntity<?> dispute(@PathVariable Long applicationId,@Valid @RequestBody CreditCardDisputeRequest request,Principal principal){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createDispute(applicationId,request,requirePrincipal(principal)));
    }

    @GetMapping("/applications/{applicationId}/disputes")
    public ResponseEntity<?> disputes(@PathVariable Long applicationId,Principal principal){
        return ResponseEntity.ok(service.disputes(applicationId,requirePrincipal(principal)));
    }

    @GetMapping("/applications/{applicationId}/rewards")
    public ResponseEntity<?> rewards(@PathVariable Long applicationId,Principal principal){
        return ResponseEntity.ok(java.util.Map.of("rewardPoints",service.rewardBalance(applicationId,requirePrincipal(principal))));
    }

    private String requirePrincipal(Principal principal){
        if(principal==null || principal.getName()==null || principal.getName().isBlank() || "anonymousUser".equals(principal.getName()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Customer authentication is required");
        return principal.getName();
    }
}
