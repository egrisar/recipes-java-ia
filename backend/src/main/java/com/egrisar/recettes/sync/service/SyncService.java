package com.egrisar.recettes.sync.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.community.persistence.FavoriteRepository;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;
import com.egrisar.recettes.recipe.domain.Visibility;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;
import com.egrisar.recettes.recipe.service.RecipeService;
import com.egrisar.recettes.sync.api.SyncDtos.Snapshot;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SyncService {

    private final AuthService auth;
    private final RecipeRepository recipes;
    private final FavoriteRepository favorites;
    private final RecipeService recipeService;

    public SyncService(AuthService auth, RecipeRepository recipes, FavoriteRepository favorites, RecipeService recipeService) {
        this.auth = auth;
        this.recipes = recipes;
        this.favorites = favorites;
        this.recipeService = recipeService;
    }

    @Transactional(readOnly = true)
    public Snapshot snapshot(UUID viewerPublicId) {
        User user = auth.currentUser(viewerPublicId);
        List<RecipeResponse> mine = recipes.findByOwnerUserIdOrderByUpdatedAtDesc(user.getId()).stream()
                .map(recipeService::toResponse)
                .toList();
        List<RecipeResponse> saved = favorites.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(f -> recipes.findById(f.getRecipeId()))
                .flatMap(Optional::stream)
                .filter(r -> r.getVisibility() == Visibility.PUBLIC)
                .map(recipeService::toResponse)
                .toList();
        return new Snapshot(Instant.now(), mine, saved);
    }
}
