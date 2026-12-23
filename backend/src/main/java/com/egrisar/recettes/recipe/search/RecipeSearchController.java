package com.egrisar.recettes.recipe.search;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.recipe.domain.Difficulty;
import com.egrisar.recettes.recipe.search.RecipeSearchDtos.SearchResponse;
import com.egrisar.recettes.recipe.search.RecipeSearchService.Criteria;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recipes")
public class RecipeSearchController {

    private final RecipeSearchService search;

    public RecipeSearchController(RecipeSearchService search) {
        this.search = search;
    }

    @GetMapping("/search")
    public SearchResponse search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) Integer maxPreparationMinutes,
            @RequestParam(required = false) List<Long> ingredientIds,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID owner = UUID.fromString(jwt.getSubject());
        return search.search(owner, new Criteria(query, categoryId, difficulty, maxPreparationMinutes,
                ingredientIds, sort, page, size));
    }
}
