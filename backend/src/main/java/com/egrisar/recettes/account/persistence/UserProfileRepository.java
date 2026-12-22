package com.egrisar.recettes.account.persistence;

import java.util.Optional;

import com.egrisar.recettes.account.domain.UserProfile;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    Optional<UserProfile> findByPseudoIgnoreCase(String pseudo);

    boolean existsByPseudoIgnoreCaseAndUserIdNot(String pseudo, Long userId);

    void deleteByUserId(Long userId);
}
