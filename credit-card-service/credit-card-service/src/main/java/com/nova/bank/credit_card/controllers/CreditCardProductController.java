package com.nova.bank.credit_card.controllers;

import com.nova.bank.credit_card.dto.request.CreditCardProductCreateRequest;
import com.nova.bank.credit_card.dto.request.CreditCardInterestRateUpdateRequest;
import com.nova.bank.credit_card.dto.response.CreditCardProductResponse;
import com.nova.bank.credit_card.services.CreditCardProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/v1/credit")
public class CreditCardProductController{
    private final CreditCardProductService creditCardProductService;

    public CreditCardProductController(CreditCardProductService creditCardProductService) {
        this.creditCardProductService = creditCardProductService;
    }

    @PostMapping("/create")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<CreditCardProductResponse> createProduct(@Valid @RequestBody CreditCardProductCreateRequest request) {
        CreditCardProductResponse creditCardProductResponse = creditCardProductService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creditCardProductResponse);
    }

    @GetMapping("/active/product")
    public ResponseEntity<List<CreditCardProductResponse>> IsActiveProduct(){
        List<CreditCardProductResponse> activeProducts = creditCardProductService.getActiveProducts();
        return ResponseEntity.ok(activeProducts);
    }

    @GetMapping("/products")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ADMIN')")
    public ResponseEntity<List<CreditCardProductResponse>> getAllProducts(){
        return ResponseEntity.ok(creditCardProductService.getAllProducts());
    }

    @PatchMapping("/products/{productId}/active")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN')")
    public ResponseEntity<CreditCardProductResponse> setProductActive(@PathVariable Long productId,@RequestParam boolean active){
        return ResponseEntity.ok(creditCardProductService.setProductActive(productId,active));
    }

    @PatchMapping("/products/{productId}/interest-rate")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_ADMIN','ADMIN')")
    public ResponseEntity<CreditCardProductResponse> updateInterestRate(@PathVariable Long productId, @Valid @RequestBody CreditCardInterestRateUpdateRequest request) {
        return ResponseEntity.ok(creditCardProductService.setAnnualInterestRate(
                productId, request.annualInterestRate()));
    }

}