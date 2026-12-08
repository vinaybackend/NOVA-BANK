package com.nova.bank.credit_card.controllers;

import com.nova.bank.credit_card.dto.request.CreditCardApplicationCreateRequest;
import com.nova.bank.credit_card.dto.request.CreditCardReviewRequest;
import com.nova.bank.credit_card.dto.request.OfferAcceptanceRequest;
import com.nova.bank.credit_card.dto.request.CardDeliveryRequest;
import com.nova.bank.credit_card.dto.request.CardDeliveryUpdateRequest;

import com.nova.bank.credit_card.dto.response.CreditCardApplicationResponse;

import com.nova.bank.credit_card.dto.response.CreditCardNumberResponse;
import com.nova.bank.credit_card.services.CreditCardApplicationService;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/credit-card")
@Validated
public class CreditCardApplicationController {

    private final CreditCardApplicationService applicationService;

    public CreditCardApplicationController(CreditCardApplicationService applicationService) {

        this.applicationService = applicationService;
    }

    @PostMapping("/applications")
    public ResponseEntity<CreditCardApplicationResponse> createDraft(@Valid @RequestBody CreditCardApplicationCreateRequest request,

            Principal principal) {

        if (principal == null || principal.getName() == null || principal.getName().isBlank() || "anonymousUser".equals(principal.getName())) {

            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Customer authentication is required");
        }

        CreditCardApplicationResponse response = applicationService.createDraft(request, principal.getName());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my-applications")
    public ResponseEntity<List<CreditCardApplicationResponse>> getMyApplications(Principal principal) {

        if (principal == null || principal.getName() == null || principal.getName().isBlank() || "anonymousUser".equals(principal.getName())) {

            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Customer authentication is required");
        }

        List<CreditCardApplicationResponse> applications = applicationService.getMyApplications(principal.getName());

        return ResponseEntity.ok(applications);
    }

    @GetMapping("/applications/{applicationId}/card-number")
    public ResponseEntity<com.nova.bank.credit_card.dto.response.CreditCardNumberResponse> getCardNumber(@PathVariable Long applicationId, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(new CreditCardNumberResponse(applicationService.getCardNumber(applicationId, principal.getName())));
    }

    @GetMapping("/applications/{applicationId}")
    @PreAuthorize("hasAnyAuthority('ROLE_CUSTOMER','CUSTOMER','ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<CreditCardApplicationResponse> getApplication(@PathVariable Long applicationId, Principal principal) {
        requirePrincipal(principal);
        boolean isCustomer = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("CUSTOMER") || authority.getAuthority().equals("ROLE_CUSTOMER"));
        return ResponseEntity.ok(applicationService.getApplication(applicationId, isCustomer ? principal.getName() : null));
    }

    @PostMapping("/applications/{applicationId}/submit")
    public ResponseEntity<CreditCardApplicationResponse> submitApplication(@PathVariable Long applicationId, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.submitApplication(applicationId, principal.getName()));
    }

    @GetMapping("/applications")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<?> getAllApplications(@RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(applicationService.getAllApplications(page, size));
    }

    @PostMapping("/applications/on-behalf")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN')")
    public ResponseEntity<CreditCardApplicationResponse> createForCustomer(@Valid @RequestBody CreditCardApplicationCreateRequest request, @RequestParam("customerIdentifier") String customerIdentifier, Principal principal) {
        requirePrincipal(principal);
        if (customerIdentifier == null || customerIdentifier.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer identifier is required");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.createForCustomer(request, customerIdentifier.trim(), principal.getName()));
    }

    @PatchMapping("/applications/{applicationId}/review")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<CreditCardApplicationResponse> reviewApplication(@PathVariable Long applicationId,
            @Valid @RequestBody CreditCardReviewRequest request, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.reviewApplication(applicationId, request, principal.getName()));
    }

    @PostMapping("/applications/{applicationId}/issue")
    @PreAuthorize("hasAnyAuthority('BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<CreditCardApplicationResponse> issueCard(@PathVariable Long applicationId, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.issueCard(applicationId, principal.getName()));
    }

    @PostMapping("/applications/{applicationId}/offer/accept")
    public ResponseEntity<CreditCardApplicationResponse> acceptOffer(@PathVariable Long applicationId,
            @Valid @RequestBody OfferAcceptanceRequest request, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.acceptOffer(applicationId, request, principal.getName()));
    }

    @PostMapping("/applications/{applicationId}/dispatch")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN')")
    public ResponseEntity<CreditCardApplicationResponse> dispatchCard(@PathVariable Long applicationId,
            @Valid @RequestBody CardDeliveryRequest request, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.dispatchCard(applicationId, request, principal.getName()));
    }

    @PostMapping("/applications/{applicationId}/delivery/confirm")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN')")
    public ResponseEntity<CreditCardApplicationResponse> confirmDelivery(@PathVariable Long applicationId,
            @Valid @RequestBody CardDeliveryUpdateRequest request, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.confirmDelivery(applicationId, request.deliveryReference(), principal.getName()));
    }

    @PostMapping("/applications/{applicationId}/activate")
    public ResponseEntity<CreditCardApplicationResponse> activateCard(@PathVariable Long applicationId, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.activateCard(applicationId, principal.getName()));
    }

    @PostMapping("/applications/{applicationId}/control")
    public ResponseEntity<CreditCardApplicationResponse> setCardControl(@PathVariable Long applicationId, @RequestParam("control") String control, Principal principal) {
        requirePrincipal(principal);
        return ResponseEntity.ok(applicationService.setCardControl(applicationId, control, principal.getName()));
    }

    @PostMapping("/applications/{applicationId}/pay")
    public ResponseEntity<Void> payBill(@PathVariable Long applicationId, Principal principal) {
        requirePrincipal(principal);
        throw new ResponseStatusException(HttpStatus.GONE,
                "Direct card payments are disabled; use POST /api/v1/credit-card/payments to pay from a NOVA account");
    }

    @GetMapping("/audit")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER')")
    public ResponseEntity<java.util.List<com.nova.bank.credit_card.dto.response.CreditCardAuditResponse>> getAllAudit() {
        return ResponseEntity.ok(applicationService.getAllAudit());
    }

    @GetMapping("/applications/{applicationId}/audit")
    @PreAuthorize("hasAnyAuthority('ROLE_BRANCH_MANAGER','BRANCH_MANAGER','ROLE_BRANCH_ADMIN','BRANCH_ADMIN','ROLE_ADMIN','ADMIN','ROLE_KYC_OFFICER','KYC_OFFICER','ROLE_CUSTOMER','CUSTOMER')")
    public ResponseEntity<java.util.List<com.nova.bank.credit_card.dto.response.CreditCardAuditResponse>> getApplicationAudit(@PathVariable Long applicationId, Principal principal) {
        requirePrincipal(principal);
        boolean isCustomer = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("CUSTOMER") || authority.getAuthority().equals("ROLE_CUSTOMER"));
        String customerIdentifier = isCustomer ? principal.getName() : null;
        return ResponseEntity.ok(applicationService.getApplicationAudit(applicationId, customerIdentifier));
    }

    private void requirePrincipal(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank() || "anonymousUser".equals(principal.getName())) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Customer authentication is required");
        }
    }
}