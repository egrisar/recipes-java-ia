package com.egrisar.recettes.auth.persistence;

import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.auth.domain.User;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByPublicId(UUID publicId);
}
