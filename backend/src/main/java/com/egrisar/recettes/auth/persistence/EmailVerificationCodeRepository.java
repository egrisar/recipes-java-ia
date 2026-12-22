package com.egrisar.recettes.auth.persistence;

import java.util.Optional;

import com.egrisar.recettes.auth.domain.EmailVerificationCode;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailVerificationCodeRepository extends JpaRepository<EmailVerificationCode, Long> {

    Optional<EmailVerificationCode> findFirstByUserIdAndConsumedAtIsNullOrderByCreatedAtDesc(Long userId);

    void deleteByUserId(Long userId);
}
