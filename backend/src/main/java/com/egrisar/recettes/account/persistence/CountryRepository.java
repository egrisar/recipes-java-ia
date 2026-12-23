package com.egrisar.recettes.account.persistence;

import java.util.List;
import java.util.Optional;

import com.egrisar.recettes.account.domain.Country;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CountryRepository extends JpaRepository<Country, Long> {

    Optional<Country> findByCodeAndActiveTrue(String code);

    List<Country> findByActiveTrueOrderByNameAsc();
}
