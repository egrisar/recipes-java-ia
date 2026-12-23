package com.egrisar.recettes.recipe.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeRequest;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;
import com.egrisar.recettes.recipe.service.RecipeService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recipes")
public class RecipeController {

    private final RecipeService recipes;

    public RecipeController(RecipeService recipes) {
        this.recipes = recipes;
    }

    @PostMapping
    public ResponseEntity<RecipeResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                 @Valid @RequestBody RecipeRequest request) {
        RecipeResponse created = recipes.create(subject(jwt), request);
        return ResponseEntity.created(URI.create("/api/v1/recipes/" + created.id())).body(created);
    }

    @GetMapping("/mine")
    public List<RecipeSummary> mine(@AuthenticationPrincipal Jwt jwt) {
        return recipes.mine(subject(jwt));
    }

    @GetMapping("/{id}")
    public RecipeResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return recipes.get(subject(jwt), id);
    }

    @PutMapping("/{id}")
    public RecipeResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                 @Valid @RequestBody RecipeRequest request) {
        return recipes.update(subject(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        recipes.delete(subject(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
