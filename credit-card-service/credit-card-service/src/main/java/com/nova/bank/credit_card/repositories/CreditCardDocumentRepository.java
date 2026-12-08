package com.nova.bank.credit_card.repositories;
import com.nova.bank.credit_card.entities.CreditCardDocument;
import com.nova.bank.credit_card.entities.CreditCardApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CreditCardDocumentRepository extends JpaRepository<CreditCardDocument,Long> {
 List<CreditCardDocument> findAllByApplicationOrderByUploadedAtDesc(CreditCardApplication application);
}

