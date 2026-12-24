package com.egrisar.recettes.community.persistence;

import java.util.List;
import java.util.Optional;

import com.egrisar.recettes.community.domain.Favorite;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    Optional<Favorite> findByUserIdAndRecipeId(Long userId, Long recipeId);

    List<Favorite> findByUserIdOrderByCreatedAtDesc(Long userId);

    void deleteByRecipeId(Long recipeId);

    void deleteByUserId(Long userId);
}
