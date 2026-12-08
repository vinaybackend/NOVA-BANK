package com.nova.bank.credit_card.repositories;

import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.entities.CreditCardRepaymentPlan;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CreditCardRepaymentPlanRepository extends JpaRepository<CreditCardRepaymentPlan, Long> {
    boolean existsByApplicationAndActiveTrue(CreditCardApplication application);

    Optional<CreditCardRepaymentPlan> findFirstByApplicationAndActiveTrue(CreditCardApplication application);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select plan from CreditCardRepaymentPlan plan where plan.application = :application "
            + "and plan.active = true")
    Optional<CreditCardRepaymentPlan> findActiveByApplicationForUpdate(
            @Param("application") CreditCardApplication application);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select plan from CreditCardRepaymentPlan plan where plan.id = :id")
    Optional<CreditCardRepaymentPlan> findByIdForUpdate(@Param("id") Long id);
}
