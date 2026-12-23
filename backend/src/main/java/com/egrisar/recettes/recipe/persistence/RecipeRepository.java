package com.egrisar.recettes.recipe.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.recipe.domain.Recipe;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    /** Une recette n'est accessible qu'à son propriétaire tant qu'elle n'est pas publiée. */
    Optional<Recipe> findByPublicIdAndOwnerUserId(UUID publicId, Long ownerUserId);

    List<Recipe> findByOwnerUserIdOrderByUpdatedAtDesc(Long ownerUserId);

    List<Recipe> findByOwnerUserIdAndPreferredTrueOrderByUpdatedAtDesc(Long ownerUserId);
}
