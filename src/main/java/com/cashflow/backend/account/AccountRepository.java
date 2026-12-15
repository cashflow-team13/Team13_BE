
package com.cashflow.backend.account;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AccountRepository extends JpaRepository<Account, Long> {

    // 특정 사용자가 보유한 전체 계좌 조회
    List<Account> findByUser_Id(Long userId);
}
