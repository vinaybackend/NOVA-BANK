package com.nova.bank.credit_card.repositories;
import com.nova.bank.credit_card.entities.CreditCardStatement;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
public interface CreditCardStatementRepository extends JpaRepository<CreditCardStatement,Long> {
 List<CreditCardStatement> findAllByApplicationOrderByPeriodEndDesc(CreditCardApplication application);
 Optional<CreditCardStatement> findByApplicationAndPeriodStartAndPeriodEnd(CreditCardApplication application, LocalDate periodStart, LocalDate periodEnd);
}
