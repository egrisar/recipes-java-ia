package com.egrisar.recettes.recipe.search;

import java.util.List;

import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;

public final class RecipeSearchDtos {

    private RecipeSearchDtos() {
    }

    public record SearchResponse(
            List<RecipeSummary> items,
            int page,
            int size,
            long totalElements,
            int totalPages) {
    }
}
