package com.egrisar.recettes.carnet.persistence;

import java.util.Optional;

import com.egrisar.recettes.carnet.domain.PersonalNote;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonalNoteRepository extends JpaRepository<PersonalNote, Long> {

    Optional<PersonalNote> findByUserIdAndRecipeId(Long userId, Long recipeId);

    void deleteByUserIdAndRecipeId(Long userId, Long recipeId);
}
