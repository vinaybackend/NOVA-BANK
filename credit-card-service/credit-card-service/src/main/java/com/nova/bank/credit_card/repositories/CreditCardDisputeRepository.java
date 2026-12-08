package com.nova.bank.credit_card.repositories;
import com.nova.bank.credit_card.entities.CreditCardDispute;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CreditCardDisputeRepository extends JpaRepository<CreditCardDispute,Long> {
 List<CreditCardDispute> findAllByApplicationOrderByCreatedAtDesc(CreditCardApplication application);
 List<CreditCardDispute> findAllByOrderByCreatedAtDesc();
}

