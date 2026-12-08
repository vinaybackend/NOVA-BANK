package com.nova.bank.credit_card.repositories;

import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.entities.CreditCardAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditCardAuditRepository extends JpaRepository<CreditCardAudit,Long> {
    List<CreditCardAudit> findAllByApplicationOrderByCreatedAtDesc(CreditCardApplication application);
    List<CreditCardAudit> findAllByOrderByCreatedAtDesc();
}

