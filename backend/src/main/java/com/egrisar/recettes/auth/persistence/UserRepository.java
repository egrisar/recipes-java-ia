package com.egrisar.recettes.auth.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.auth.domain.AccountStatus;
import com.egrisar.recettes.auth.domain.User;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPublicId(UUID publicId);

    List<User> findByStatusAndDeletionScheduledForBefore(AccountStatus status, Instant at);

    long countByStatus(AccountStatus status);

    List<User> findByEmailContainingIgnoreCase(String email, org.springframework.data.domain.Pageable pageable);

    List<User> findAllBy(org.springframework.data.domain.Pageable pageable);
}
