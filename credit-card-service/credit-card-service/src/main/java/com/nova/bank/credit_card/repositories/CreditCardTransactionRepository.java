package com.nova.bank.credit_card.repositories;
import com.nova.bank.credit_card.entities.CreditCardTransaction;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import com.nova.bank.credit_card.enums.CreditCardTransactionStatus;
import com.nova.bank.credit_card.enums.CreditCardTransactionType;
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
public interface CreditCardTransactionRepository extends JpaRepository<CreditCardTransaction,Long> {
 List<CreditCardTransaction> findAllByApplicationOrderByTransactionAtDesc(CreditCardApplication application);

 List<CreditCardTransaction> findAllByOrderByTransactionAtDesc();

 @EntityGraph(attributePaths = {"application", "application.creditCardProduct"})
 Page<CreditCardTransaction> findAllByOrderByTransactionAtDesc(Pageable pageable);

 boolean existsByApplicationAndTransactionTypeAndStatus(CreditCardApplication application, CreditCardTransactionType transactionType, CreditCardTransactionStatus status);
 Optional<CreditCardTransaction> findByTransactionReference(String transactionReference);

 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select transaction from CreditCardTransaction transaction where transaction.transactionReference = :reference")
 Optional<CreditCardTransaction> findByTransactionReferenceForUpdate(@Param("reference") String reference);

 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select transaction from CreditCardTransaction transaction where transaction.id = :id")
 Optional<CreditCardTransaction> findByIdForUpdate(@Param("id") Long id);
}
