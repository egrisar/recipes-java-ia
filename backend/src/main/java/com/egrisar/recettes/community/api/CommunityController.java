package com.egrisar.recettes.community.api;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.community.api.CommunityDtos.VisibilityRequest;
import com.egrisar.recettes.community.service.CommunityService;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;
import com.egrisar.recettes.recipe.search.RecipeSearchDtos.SearchResponse;
import com.egrisar.recettes.recipe.search.RecipeSearchService.Criteria;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommunityController {

    private final CommunityService community;

    public CommunityController(CommunityService community) {
        this.community = community;
    }

    @PutMapping("/api/v1/recipes/{id}/visibility")
    public ResponseEntity<Void> setVisibility(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                              @Valid @RequestBody VisibilityRequest request) {
        community.setVisibility(UUID.fromString(jwt.getSubject()), id, request.visibility());
        return ResponseEntity.noContent().build();
    }

    /** Lecture publique : sans connexion, seules les recettes publiques sont visibles. */
    @GetMapping("/api/v1/community/recipes/{id}")
    public RecipeResponse read(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        UUID viewer = jwt == null ? null : UUID.fromString(jwt.getSubject());
        return community.read(viewer, id);
    }

    /** Recherche publique : seules les recettes publiques, sans compte. */
    @GetMapping("/api/v1/community/recipes/search")
    public SearchResponse search(@RequestParam(name = "q", required = false) String query,
                                 @RequestParam(required = false) Long categoryId,
                                 @RequestParam(required = false) com.egrisar.recettes.recipe.domain.Difficulty difficulty,
                                 @RequestParam(required = false) Integer maxPreparationMinutes,
                                 @RequestParam(required = false) List<Long> ingredientIds,
                                 @RequestParam(required = false) String sort,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return community.publicSearch(new Criteria(query, categoryId, difficulty, maxPreparationMinutes,
                ingredientIds, sort, page, size));
    }

    /** Recettes publiques d'un membre, affichées sur son profil. */
    @GetMapping("/api/v1/profiles/{pseudo}/recipes")
    public List<RecipeSummary> publicRecipes(@PathVariable String pseudo) {
        return community.publicRecipesOf(pseudo);
    }

    @PutMapping("/api/v1/community/recipes/{id}/favorite")
    public ResponseEntity<Void> addFavorite(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        community.addFavorite(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/community/recipes/{id}/favorite")
    public ResponseEntity<Void> removeFavorite(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        community.removeFavorite(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/favorites")
    public List<RecipeSummary> favorites(@AuthenticationPrincipal Jwt jwt) {
        return community.myFavorites(UUID.fromString(jwt.getSubject()));
    }
}
