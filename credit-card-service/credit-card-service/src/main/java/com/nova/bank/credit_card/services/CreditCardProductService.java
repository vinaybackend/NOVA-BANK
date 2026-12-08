package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.dto.request.CreditCardProductCreateRequest;
import java.math.BigDecimal;
import com.nova.bank.credit_card.dto.response.CreditCardProductResponse;

import java.util.List;

public interface CreditCardProductService {
    CreditCardProductResponse  createProduct(CreditCardProductCreateRequest request);

    List<CreditCardProductResponse> getActiveProducts();

    List<CreditCardProductResponse> getAllProducts();

    CreditCardProductResponse setProductActive(Long productId, boolean active);

    CreditCardProductResponse setAnnualInterestRate(Long productId, BigDecimal annualInterestRate);
}
