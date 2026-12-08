package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.dto.request.CreditCardApplicationCreateRequest;
import com.nova.bank.credit_card.dto.request.CreditCardReviewRequest;
import com.nova.bank.credit_card.dto.request.OfferAcceptanceRequest;
import com.nova.bank.credit_card.dto.request.CardDeliveryRequest;
import com.nova.bank.credit_card.dto.response.CreditCardApplicationResponse;
import com.nova.bank.credit_card.dto.response.CreditCardAuditResponse;
import com.nova.bank.credit_card.dto.response.PageResponse;

import java.util.List;

public interface CreditCardApplicationService {
    CreditCardApplicationResponse createDraft(CreditCardApplicationCreateRequest request, String customerIdentifier);

    CreditCardApplicationResponse createForCustomer(CreditCardApplicationCreateRequest request, String customerIdentifier, String reviewerIdentifier);

    List<CreditCardApplicationResponse> getMyApplications(String customerIdentifier);

    CreditCardApplicationResponse getApplication(Long applicationId, String customerIdentifier);

    String getCardNumber(Long applicationId, String customerIdentifier);

    CreditCardApplicationResponse submitApplication(Long applicationId, String customerIdentifier);

    CreditCardApplicationResponse reviewApplication(Long applicationId, CreditCardReviewRequest request, String reviewerIdentifier);

    CreditCardApplicationResponse acceptOffer(Long applicationId, OfferAcceptanceRequest request, String customerIdentifier);

    CreditCardApplicationResponse issueCard(Long applicationId, String reviewerIdentifier);

    CreditCardApplicationResponse dispatchCard(Long applicationId, CardDeliveryRequest request, String reviewerIdentifier);

    CreditCardApplicationResponse confirmDelivery(Long applicationId, String deliveryReference, String reviewerIdentifier);

    CreditCardApplicationResponse activateCard(Long applicationId, String customerIdentifier);

    CreditCardApplicationResponse setCardControl(Long applicationId, String control, String customerIdentifier);

    CreditCardApplicationResponse payBill(Long applicationId, java.math.BigDecimal amount, String customerIdentifier);

    PageResponse<CreditCardApplicationResponse> getAllApplications(int page, int size);

    List<CreditCardAuditResponse> getAllAudit();

    List<CreditCardAuditResponse> getApplicationAudit(Long applicationId, String customerIdentifier);
}