
package com.cashflow.backend.user.service;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.cashflow.backend.account.Account;
import com.cashflow.backend.account.AccountRepository;
import com.cashflow.backend.account.AccountService;
import com.cashflow.backend.exception.ResourceNotFoundException;
import com.cashflow.backend.paymentmethod.PaymentMethodRepository;
import com.cashflow.backend.subscription.SubscriptionRepository;
import com.cashflow.backend.user.User;
import com.cashflow.backend.user.UserRepository;
import com.cashflow.backend.user.dto.UserRequestDto;
import com.cashflow.backend.user.dto.UserResponseDto;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentMethodRepository paymentMethodRepository;

    // 1. 사용자 등록
    public UserResponseDto createUser(UserRequestDto request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "이미 사용 중인 이메일입니다."
            );
        }

        User user = new User(
                request.getName(),
                request.getEmail()
        );

        User savedUser = userRepository.save(user);

        return new UserResponseDto(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail()
        );
    }

    // 2. 사용자 조회
    public UserResponseDto getUser(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("사용자를 찾을 수 없습니다.")
                );

        return new UserResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }

    // 3. 사용자 수정
    @Transactional
    public UserResponseDto updateUser(Long id, UserRequestDto request) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("사용자를 찾을 수 없습니다.")
                );

        userRepository.findByEmail(request.getEmail())
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "이미 사용 중인 이메일입니다."
                    );
                });

        user.update(request.getName(), request.getEmail());

        return new UserResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }

    // 4. 사용자 삭제
    @Transactional
    public void deleteUser(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "사용자를 찾을 수 없습니다."));

        // 1. 사용자의 등록 구독 삭제
        subscriptionRepository.deleteAll(
                subscriptionRepository.findByUserId(id)
        );

        // 2. 사용자의 결제수단 삭제
        paymentMethodRepository.deleteAll(
                paymentMethodRepository.findByUserId(id)
        );

        // 3. 계좌 및 연결된 거래 내역 삭제
        for (Account account : accountRepository.findByUser_Id(id)) {
            accountService.deleteAccount(account.getId());
        }

        // 연관 데이터 삭제를 DB에 먼저 반영
        userRepository.flush();

        // 4. 사용자 삭제
        userRepository.delete(user);
        userRepository.flush();
    }
}
