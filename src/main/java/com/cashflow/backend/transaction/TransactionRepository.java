
package com.cashflow.backend.transaction;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository
        extends JpaRepository<Transaction, Long> {

    // 특정 계좌의 전체 거래내역 조회
    List<Transaction> findByAccountId(Long accountId);

    // 특정 계좌의 기간별 거래내역 조회
    List<Transaction> findByAccountIdAndTransactionDateBetween(
            Long accountId,
            LocalDate startDate,
            LocalDate endDate
    );

    // 특정 사용자의 거래 유형별 기간 조회
    List<Transaction>
    findByAccount_User_IdAndTypeAndTransactionDateBetween(
            Long userId,
            String type,
            LocalDate startDate,
            LocalDate endDate
    );
}
