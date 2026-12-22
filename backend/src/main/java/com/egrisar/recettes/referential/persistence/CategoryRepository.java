package com.egrisar.recettes.referential.persistence;

import java.util.List;

import com.egrisar.recettes.referential.domain.Category;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByActiveTrueOrderBySortOrderAscNameAsc();
}
