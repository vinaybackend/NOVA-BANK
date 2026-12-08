package com.nova.bank.credit_card.services;

import com.nova.bank.credit_card.dto.request.CreditCardProductCreateRequest;
import com.nova.bank.credit_card.dto.response.CreditCardProductResponse;
import com.nova.bank.credit_card.entities.CreditCardProduct;
import com.nova.bank.credit_card.repositories.CreditCardProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;

@Service
public class CreditCardProductServiceImpl implements CreditCardProductService {

    private final CreditCardProductRepository productRepository;

    public CreditCardProductServiceImpl(CreditCardProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<CreditCardProductResponse> getActiveProducts() {

        return productRepository.findByActiveTrue().stream().map(product -> new CreditCardProductResponse(
                        product.getId(),

                        product.getProductCode(),

                        product.getProductName(),

                        product.getDescription(),

                        product.getProductTier(),

                        product.getMinMonthlyIncome(),

                        product.getMinCreditLimit(),

                        product.getMaxCreditLimit(),

                        product.getAnnualInterestRate(),

                        product.getJoiningFee(),

                        product.getAnnualFee(),

                        product.getMinAge(),

                        product.getMaxAge(),

                        product.isActive()

                )).toList();
    }

    @Transactional(readOnly = true)
    public List<CreditCardProductResponse> getAllProducts() {
        return productRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CreditCardProductResponse createProduct(CreditCardProductCreateRequest request) {

        // 2. Validate age range
        if (request.minAge() > request.maxAge()) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum age cannot exceed maximum age");
        }
        if (request.minCreditLimit().compareTo(request.maxCreditLimit()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum credit limit cannot exceed maximum credit limit");
        }

        // 3. Create entity
        CreditCardProduct product = new CreditCardProduct();

        String productCode= UUID.randomUUID().toString().substring(0,7);
        product.setProductCode(productCode);
        product.setProductName(request.productName());
        product.setDescription(request.description());
        product.setProductTier(request.productTier());

        product.setMinMonthlyIncome(request.minMonthlyIncome());
        product.setMinCreditLimit(request.minCreditLimit());
        product.setMaxCreditLimit(request.maxCreditLimit());
        product.setAnnualInterestRate(request.annualInterestRate());

        product.setJoiningFee(request.joiningFee());
        product.setAnnualFee(request.annualFee());

        product.setMinAge(request.minAge());
        product.setMaxAge(request.maxAge());

        product.setActive(true);

        CreditCardProduct savedProduct = productRepository.save(product);

        return new CreditCardProductResponse(
                savedProduct.getId(),
                savedProduct.getProductCode(),
                savedProduct.getProductName(),
                savedProduct.getDescription(),
                savedProduct.getProductTier(),
                savedProduct.getMinMonthlyIncome(),
                savedProduct.getMinCreditLimit(),
                savedProduct.getMaxCreditLimit(),
                savedProduct.getAnnualInterestRate(),
                savedProduct.getJoiningFee(),
                savedProduct.getAnnualFee(),
                savedProduct.getMinAge(),
                savedProduct.getMaxAge(),
                savedProduct.isActive()
        );
    }

    @Transactional
    public CreditCardProductResponse setProductActive(Long productId, boolean active) {
        CreditCardProduct product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit card product not found"));
        product.setActive(active);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public CreditCardProductResponse setAnnualInterestRate(Long productId, BigDecimal annualInterestRate) {
        CreditCardProduct product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Credit card product not found"));
        product.setAnnualInterestRate(annualInterestRate);
        return toResponse(productRepository.save(product));
    }

    private CreditCardProductResponse toResponse(CreditCardProduct product) {
        return new CreditCardProductResponse(
                product.getId(), product.getProductCode(), product.getProductName(), product.getDescription(),
                product.getProductTier(), product.getMinMonthlyIncome(), product.getMinCreditLimit(),
                product.getMaxCreditLimit(), product.getAnnualInterestRate(),
                product.getJoiningFee(), product.getAnnualFee(), product.getMinAge(), product.getMaxAge(), product.isActive()
        );
    }
}
