
package com.cashflow.backend.account;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cashflow.backend.account.dto.AccountCreateRequest;
import com.cashflow.backend.account.dto.AccountResponse;
import com.cashflow.backend.account.dto.AccountUpdateRequest;
import com.cashflow.backend.exception.ResourceNotFoundException;
import com.cashflow.backend.mockaroo.SampleDataImportRepository;
import com.cashflow.backend.subscription.RejectedSubscriptionRepository;
import com.cashflow.backend.transaction.TransactionRepository;
import com.cashflow.backend.user.User;
import com.cashflow.backend.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final RejectedSubscriptionRepository rejectedSubscriptionRepository;
    private final SampleDataImportRepository sampleDataImportRepository;

    // 1. 계좌 생성
    @Transactional
    public AccountResponse createAccount(AccountCreateRequest request) {

        User user = userRepository.findById(request.userId())
                .orElseThrow(() ->
                        new IllegalArgumentException("사용자를 찾을 수 없습니다."));

        Account account = new Account(
                request.accountName(),
                request.balance(),
                user
        );

        Account savedAccount = accountRepository.save(account);

        return AccountResponse.from(savedAccount);
    }

    // 2. 계좌 단건 조회
    public AccountResponse getAccount(Long accountId) {

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() ->
                        new IllegalArgumentException("계좌를 찾을 수 없습니다."));

        return AccountResponse.from(account);
    }

    // 3. 전체 계좌 조회
    public List<AccountResponse> getAllAccounts() {

        return accountRepository.findAll()
                .stream()
                .map(AccountResponse::from)
                .toList();
    }

    // 4. 계좌 이름 수정
    @Transactional
    public AccountResponse updateAccount(
            Long accountId,
            AccountUpdateRequest request
    ) {

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() ->
                        new IllegalArgumentException("계좌를 찾을 수 없습니다."));

        account.updateAccountName(request.accountName());

        return AccountResponse.from(account);
    }

    // 5. 계좌 삭제
    @Transactional
    public void deleteAccount(Long accountId) {

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "계좌를 찾을 수 없습니다."));

        // 1. 연결된 거래 내역 삭제
        transactionRepository.deleteAll(
                transactionRepository.findByAccountId(accountId)
        );

        // 2. 구독 탐지 제외 기록 삭제
        rejectedSubscriptionRepository.deleteAll(
                rejectedSubscriptionRepository.findByAccountId(accountId)
        );

        // 3. 샘플 데이터 등록 이력 삭제
        sampleDataImportRepository.deleteByAccountId(accountId);

        // 연관 데이터 삭제를 DB에 먼저 반영
        accountRepository.flush();

        // 4. 계좌 삭제
        accountRepository.delete(account);
        accountRepository.flush();
    }
}
