package com.nova.bank.account.repositories;

import com.nova.bank.account.entities.BankRevenueLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface BankRevenueLedgerRepository extends JpaRepository<BankRevenueLedgerEntry, String> {

    @Query("select coalesce(sum(entry.amount), 0) from BankRevenueLedgerEntry entry where entry.bankAccountId = :bankAccountId")
    BigDecimal totalForBankAccount(@Param("bankAccountId") String bankAccountId);
}
