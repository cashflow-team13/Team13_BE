
package com.cashflow.backend.transaction;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository
        extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountId(Long accountId);

    List<Transaction>
    findByAccount_User_IdAndTypeAndTransactionDateBetween(
        Long userId,
        String type,
        LocalDate startDate,
        LocalDate endDate
    );
}
