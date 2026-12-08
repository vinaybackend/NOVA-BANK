package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.dto.request.CreditCardDisputeRequest;
import com.nova.bank.credit_card.dto.request.CreditCardPurchaseRequest;
import com.nova.bank.credit_card.dto.request.CreditCardCashAdvanceRequest;
import com.nova.bank.credit_card.dto.request.CreditCardNumberTransferRequest;
import com.nova.bank.credit_card.dto.request.CreditCardPinRequest;
import com.nova.bank.credit_card.dto.response.CreditCardDisputeResponse;
import com.nova.bank.credit_card.dto.response.CreditCardStatementResponse;
import com.nova.bank.credit_card.dto.response.CreditCardTransactionResponse;
import com.nova.bank.credit_card.dto.response.CreditCardCashAdvanceQuoteResponse;
import com.nova.bank.credit_card.dto.response.CreditCardStaffActivityResponse;
import com.nova.bank.credit_card.dto.request.CreditCardPaymentRequest;
import com.nova.bank.credit_card.dto.response.CreditCardDashboardResponse;
import com.nova.bank.credit_card.dto.response.CreditCardPaymentResponse;
import com.nova.bank.credit_card.dto.response.CreditCardPortfolioResponse;
import com.nova.bank.credit_card.dto.response.CreditCardTransactionDetailResponse;
import com.nova.bank.credit_card.dto.response.PageResponse;

import java.util.List;

public interface CreditCardAccountService {
    CreditCardTransactionResponse purchase(Long applicationId, CreditCardPurchaseRequest request, String customerIdentifier);

    void setPin(Long applicationId, CreditCardPinRequest request, String customerIdentifier);

    CreditCardTransactionResponse cashAdvance(Long applicationId, CreditCardCashAdvanceRequest request);

    CreditCardTransactionResponse transferByCardNumber(CreditCardNumberTransferRequest request);

    CreditCardCashAdvanceQuoteResponse quoteCashAdvance(Long applicationId, java.math.BigDecimal amount, String customerIdentifier);

    CreditCardTransactionResponse convertToEmi(Long applicationId, Long transactionId, int emiMonths, String customerIdentifier);

    List<CreditCardTransactionResponse> transactions(Long applicationId, String customerIdentifier);

    List<CreditCardStatementResponse> statements(Long applicationId, String customerIdentifier);

    CreditCardStatementResponse generateStatement(Long applicationId, String customerIdentifier);

    CreditCardDisputeResponse createDispute(Long applicationId, CreditCardDisputeRequest request, String customerIdentifier);

    List<CreditCardDisputeResponse> disputes(Long applicationId, String customerIdentifier);

    int rewardBalance(Long applicationId, String customerIdentifier);

    PageResponse<CreditCardStaffActivityResponse> staffActivities(int page, int size);

    CreditCardPaymentResponse payByCardNumber(CreditCardPaymentRequest request);

    List<CreditCardDashboardResponse> customerDashboard();

    PageResponse<CreditCardPortfolioResponse> staffPortfolio(int page, int size);

    CreditCardTransactionDetailResponse staffTransactionDetail(Long transactionId);
}
