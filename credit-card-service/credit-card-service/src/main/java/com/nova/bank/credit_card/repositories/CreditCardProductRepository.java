package com.nova.bank.credit_card.repositories;
import com.nova.bank.credit_card.entities.CreditCardProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditCardProductRepository extends JpaRepository<CreditCardProduct, Long> {

    List<CreditCardProduct> findByActiveTrue();

    Optional<CreditCardProduct> findByProductCode(String productCode);

    boolean existsByProductCode(String productCode);
}