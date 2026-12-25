package com.egrisar.recettes.recipe.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.recipe.domain.Recipe;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RecipeRepository extends JpaRepository<Recipe, Long>, JpaSpecificationExecutor<Recipe> {

    /** Une recette n'est accessible qu'à son propriétaire tant qu'elle n'est pas publiée. */
    Optional<Recipe> findByPublicIdAndOwnerUserId(UUID publicId, Long ownerUserId);

    List<Recipe> findByOwnerUserIdOrderByUpdatedAtDesc(Long ownerUserId);

    Optional<Recipe> findByPublicId(UUID publicId);

    long countByVisibility(com.egrisar.recettes.recipe.domain.Visibility visibility);

    List<Recipe> findByOwnerUserIdAndVisibilityOrderByUpdatedAtDesc(Long ownerUserId,
                                                                   com.egrisar.recettes.recipe.domain.Visibility visibility);

    List<Recipe> findByOwnerUserIdAndPreferredTrueOrderByUpdatedAtDesc(Long ownerUserId);
}
