package com.egrisar.recettes.community.api;

import java.util.UUID;

import com.egrisar.recettes.community.api.CommunityDtos.VisibilityRequest;
import com.egrisar.recettes.community.service.CommunityService;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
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
}
