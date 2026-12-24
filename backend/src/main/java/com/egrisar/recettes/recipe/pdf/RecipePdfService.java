package com.egrisar.recettes.recipe.pdf;

import java.util.UUID;

import com.egrisar.recettes.recipe.service.RecipeService;

import org.springframework.stereotype.Service;

@Service
public class RecipePdfService {

    private final RecipeService recipes;
    private final RecipePdfRenderer renderer;

    public RecipePdfService(RecipeService recipes, RecipePdfRenderer renderer) {
        this.recipes = recipes;
        this.renderer = renderer;
    }

    /** Recette de mon carnet uniquement : une recette d'un autre membre est introuvable (404). */
    public byte[] pdf(UUID ownerPublicId, UUID recipeId) {
        return renderer.render(recipes.get(ownerPublicId, recipeId));
    }
}
