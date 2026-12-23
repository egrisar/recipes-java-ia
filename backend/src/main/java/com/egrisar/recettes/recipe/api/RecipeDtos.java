package com.egrisar.recettes.recipe.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class RecipeDtos {

    private RecipeDtos() {
    }

    public record IngredientLineRequest(
            @NotNull Long ingredientId,
            @DecimalMin("0") BigDecimal quantity,
            Long unitId,
            @Size(max = 200) String note) {
    }

    public record RecipeRequest(
            @NotBlank @Size(min = 2, max = 150) String name,
            @Size(max = 2000) String description,
            @NotNull @Min(1) @Max(50) Integer servings,
            @NotNull com.egrisar.recettes.recipe.domain.Difficulty difficulty,
            @Min(0) @Max(100000) Integer preparationMinutes,
            @Min(0) @Max(100000) Integer cookingMinutes,
            @Min(0) @Max(100000) Integer restingMinutes,
            @NotEmpty @Size(max = 50) List<@NotNull Long> categoryIds,
            @NotEmpty @Size(max = 100) List<@Valid IngredientLineRequest> ingredients,
            @NotEmpty @Size(max = 100) List<@NotBlank @Size(max = 2000) String> steps) {
    }

    public record CategoryRef(Long id, String name) {
    }

    public record IngredientLineResponse(
            Long ingredientId,
            String ingredientName,
            BigDecimal quantity,
            Long unitId,
            String unitName,
            String note) {
    }

    public record RecipeResponse(
            UUID id,
            String name,
            String description,
            int servings,
            String difficulty,
            Integer preparationMinutes,
            Integer cookingMinutes,
            Integer restingMinutes,
            String visibility,
            List<CategoryRef> categories,
            List<IngredientLineResponse> ingredients,
            List<String> steps,
            Instant updatedAt) {
    }

    public record RecipeSummary(UUID id, String name, String difficulty, int servings, Instant updatedAt) {
    }
}
