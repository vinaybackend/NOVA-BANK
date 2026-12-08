package com.nova.bank.credit_card.repositories;


import com.nova.bank.credit_card.entities.CreditCardApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CreditCardApplicationRepository extends JpaRepository<CreditCardApplication, Long> {

    List<CreditCardApplication> findAllByCustomerIdentifierOrderByCreatedAtDesc(String customerIdentifier);

    @EntityGraph(attributePaths = "creditCardProduct")
    Page<CreditCardApplication> findAll(Pageable pageable);

    Optional<CreditCardApplication> findByCardNumberFingerprint(String cardNumberFingerprint);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from CreditCardApplication application where application.id = :id")
    Optional<CreditCardApplication> findByIdForUpdate(@Param("id") Long id);

}
