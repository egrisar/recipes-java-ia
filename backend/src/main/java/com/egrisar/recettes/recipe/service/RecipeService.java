package com.egrisar.recettes.recipe.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.recipe.api.RecipeDtos.CategoryRef;
import com.egrisar.recettes.recipe.api.RecipeDtos.IngredientLineRequest;
import com.egrisar.recettes.recipe.api.RecipeDtos.IngredientLineResponse;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeRequest;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;
import com.egrisar.recettes.recipe.domain.Recipe;
import com.egrisar.recettes.recipe.domain.RecipeIngredient;
import com.egrisar.recettes.recipe.domain.RecipeStep;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;
import com.egrisar.recettes.referential.domain.Category;
import com.egrisar.recettes.referential.domain.Ingredient;
import com.egrisar.recettes.referential.domain.ReferenceStatus;
import com.egrisar.recettes.referential.domain.Unit;
import com.egrisar.recettes.referential.persistence.CategoryRepository;
import com.egrisar.recettes.referential.persistence.IngredientRepository;
import com.egrisar.recettes.referential.persistence.UnitRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecipeService {

    private final RecipeRepository recipes;
    private final CategoryRepository categories;
    private final IngredientRepository ingredients;
    private final UnitRepository units;
    private final AuthService auth;

    public RecipeService(RecipeRepository recipes, CategoryRepository categories,
                         IngredientRepository ingredients, UnitRepository units, AuthService auth) {
        this.recipes = recipes;
        this.categories = categories;
        this.ingredients = ingredients;
        this.units = units;
        this.auth = auth;
    }

    @Transactional
    public RecipeResponse create(UUID ownerPublicId, RecipeRequest request) {
        User owner = auth.currentUser(ownerPublicId);
        Recipe recipe = new Recipe(UUID.randomUUID(), owner.getId());
        apply(recipe, owner, request);
        recipes.save(recipe);
        return toResponse(recipe);
    }

    @Transactional(readOnly = true)
    public List<RecipeSummary> mine(UUID ownerPublicId) {
        User owner = auth.currentUser(ownerPublicId);
        return recipes.findByOwnerUserIdOrderByUpdatedAtDesc(owner.getId()).stream()
                .map(r -> new RecipeSummary(r.getPublicId(), r.getName(), r.getDifficulty().name(),
                        r.getServings(), r.getUpdatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RecipeResponse get(UUID ownerPublicId, UUID recipeId) {
        return toResponse(owned(ownerPublicId, recipeId));
    }

    @Transactional
    public RecipeResponse update(UUID ownerPublicId, UUID recipeId, RecipeRequest request) {
        Recipe recipe = owned(ownerPublicId, recipeId);
        apply(recipe, auth.currentUser(ownerPublicId), request);
        return toResponse(recipe);
    }

    @Transactional
    public void delete(UUID ownerPublicId, UUID recipeId) {
        recipes.delete(owned(ownerPublicId, recipeId));
    }

    /** Une recette d'un autre membre est introuvable, pour ne pas révéler son existence. */
    private Recipe owned(UUID ownerPublicId, UUID recipeId) {
        User owner = auth.currentUser(ownerPublicId);
        return recipes.findByPublicIdAndOwnerUserId(recipeId, owner.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPE_NOT_FOUND", "Recette introuvable."));
    }

    private void apply(Recipe recipe, User owner, RecipeRequest request) {
        Set<Long> categoryIds = Set.copyOf(request.categoryIds());
        checkCategories(categoryIds);
        checkIngredientLines(request.ingredients(), owner.getId());

        List<RecipeIngredient> lines = new java.util.ArrayList<>();
        for (int i = 0; i < request.ingredients().size(); i++) {
            IngredientLineRequest line = request.ingredients().get(i);
            lines.add(new RecipeIngredient(recipe, line.ingredientId(), line.quantity(), line.unitId(),
                    blankToNull(line.note()), i + 1));
        }
        List<RecipeStep> steps = new java.util.ArrayList<>();
        for (int i = 0; i < request.steps().size(); i++) {
            steps.add(new RecipeStep(recipe, request.steps().get(i).trim(), i + 1));
        }
        recipe.replaceContent(request.name().trim(), blankToNull(request.description()),
                request.preparationMinutes(), request.cookingMinutes(), request.restingMinutes(),
                request.servings(), request.difficulty(), categoryIds, lines, steps);
    }

    private void checkCategories(Set<Long> ids) {
        List<Category> found = categories.findAllById(ids);
        if (found.size() != ids.size() || found.stream().anyMatch(c -> !c.isActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CATEGORY_UNAVAILABLE",
                    "Une catégorie demandée n'existe pas ou n'est plus disponible.");
        }
    }

    /** Ingrédients distincts, approuvés ou proposés par le demandeur ; unités visibles. */
    private void checkIngredientLines(List<IngredientLineRequest> lines, Long userId) {
        Set<Long> ids = lines.stream().map(IngredientLineRequest::ingredientId).collect(Collectors.toSet());
        if (ids.size() != lines.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_INGREDIENT",
                    "Un ingrédient ne peut être ajouté qu'une fois par recette.");
        }
        Map<Long, Ingredient> found = ingredients.findAllById(ids).stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        for (Long id : ids) {
            Ingredient ingredient = found.get(id);
            boolean usable = ingredient != null && ingredient.isActive()
                    && (ingredient.getStatus() == ReferenceStatus.APPROVED
                        || (ingredient.getStatus() == ReferenceStatus.PENDING
                            && userId.equals(ingredient.getCreatedByUserId())));
            if (!usable) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INGREDIENT_UNAVAILABLE",
                        "Un ingrédient demandé n'est pas disponible.");
            }
        }
        Set<Long> unitIds = lines.stream().map(IngredientLineRequest::unitId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Unit> foundUnits = units.findAllById(unitIds).stream()
                .collect(Collectors.toMap(Unit::getId, Function.identity()));
        for (Long unitId : unitIds) {
            Unit unit = foundUnits.get(unitId);
            boolean usable = unit != null && unit.isActive()
                    && (unit.getStatus() == ReferenceStatus.APPROVED
                        || (unit.getStatus() == ReferenceStatus.PENDING && userId.equals(unit.getCreatedByUserId())));
            if (!usable) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "UNIT_UNAVAILABLE",
                        "Une unité demandée n'est pas disponible.");
            }
        }
    }

    /** Représentation complète, pour un propriétaire ou pour une lecture publique autorisée. */
    @Transactional(readOnly = true)
    public RecipeResponse toResponse(Recipe recipe) {
        Map<Long, String> categoryNames = categories.findAllById(recipe.getCategoryIds()).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        Set<Long> ingredientIds = recipe.getIngredients().stream()
                .map(RecipeIngredient::getIngredientId).collect(Collectors.toSet());
        Map<Long, String> ingredientNames = new HashMap<>();
        ingredients.findAllById(ingredientIds).forEach(i -> ingredientNames.put(i.getId(), i.getName()));
        Set<Long> unitIds = recipe.getIngredients().stream()
                .map(RecipeIngredient::getUnitId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> unitNames = new HashMap<>();
        units.findAllById(unitIds).forEach(u -> unitNames.put(u.getId(), u.getName()));

        List<CategoryRef> categoryRefs = recipe.getCategoryIds().stream()
                .sorted()
                .map(id -> new CategoryRef(id, categoryNames.get(id)))
                .toList();
        List<IngredientLineResponse> lines = recipe.getIngredients().stream()
                .map(line -> new IngredientLineResponse(line.getIngredientId(),
                        ingredientNames.get(line.getIngredientId()), line.getQuantity(), line.getUnitId(),
                        line.getUnitId() == null ? null : unitNames.get(line.getUnitId()), line.getNote()))
                .toList();
        List<String> steps = recipe.getSteps().stream().map(RecipeStep::getInstruction).toList();

        return new RecipeResponse(recipe.getPublicId(), recipe.getName(), recipe.getDescription(),
                recipe.getServings(), recipe.getDifficulty().name(), recipe.getPreparationMinutes(),
                recipe.getCookingMinutes(), recipe.getRestingMinutes(), recipe.getVisibility().name(),
                categoryRefs, lines, steps, recipe.getUpdatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
