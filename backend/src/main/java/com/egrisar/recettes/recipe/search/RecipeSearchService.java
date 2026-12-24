package com.egrisar.recettes.recipe.search;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.common.text.TextNormalizer;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;
import com.egrisar.recettes.recipe.domain.Difficulty;
import com.egrisar.recettes.recipe.domain.Recipe;
import com.egrisar.recettes.recipe.domain.RecipeIngredient;
import com.egrisar.recettes.recipe.domain.Visibility;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;
import com.egrisar.recettes.recipe.search.RecipeSearchDtos.SearchResponse;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recherche dans mon carnet : nom (sans accents), catégorie, difficulté, temps de préparation,
 * ingrédients (tous doivent être présents), tri et pagination.
 */
@Service
public class RecipeSearchService {

    private static final int MAX_PAGE_SIZE = 50;

    private final RecipeRepository recipes;
    private final AuthService auth;

    public RecipeSearchService(RecipeRepository recipes, AuthService auth) {
        this.recipes = recipes;
        this.auth = auth;
    }

    public record Criteria(
            String query,
            Long categoryId,
            Difficulty difficulty,
            Integer maxPreparationMinutes,
            List<Long> ingredientIds,
            String sort,
            int page,
            int size) {
    }

    @Transactional(readOnly = true)
    public SearchResponse search(UUID ownerPublicId, Criteria criteria) {
        User owner = auth.currentUser(ownerPublicId);
        return run(specification(owner.getId(), criteria), criteria);
    }

    /** Recherche communautaire : uniquement les recettes publiques, tous membres confondus. */
    @Transactional(readOnly = true)
    public SearchResponse publicSearch(Criteria criteria) {
        return run(specification(null, criteria), criteria);
    }

    private SearchResponse run(Specification<Recipe> spec, Criteria criteria) {
        Sort sort = sortFor(criteria.sort());
        int size = Math.min(Math.max(criteria.size(), 1), MAX_PAGE_SIZE);
        PageRequest pageRequest = PageRequest.of(Math.max(criteria.page(), 0), size, sort);

        Page<Recipe> result = recipes.findAll(spec, pageRequest);
        List<RecipeSummary> items = result.getContent().stream()
                .map(r -> new RecipeSummary(r.getPublicId(), r.getName(), r.getDifficulty().name(),
                        r.getServings(), r.getUpdatedAt()))
                .toList();
        return new SearchResponse(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private static Sort sortFor(String sort) {
        if (sort == null || sort.isBlank() || "name".equals(sort)) {
            return Sort.by("searchName").ascending();
        }
        return switch (sort) {
            case "updated" -> Sort.by("updatedAt").descending();
            case "servings" -> Sort.by("servings").ascending().and(Sort.by("searchName").ascending());
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SORT",
                    "Tri inconnu : utilisez name, updated ou servings.");
        };
    }

    /** ownerId renseigné : mes recettes ; ownerId null : recettes publiques de tous les membres. */
    private static Specification<Recipe> specification(Long ownerId, Criteria criteria) {
        return (Root<Recipe> root, jakarta.persistence.criteria.CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (ownerId != null) {
                predicates.add(cb.equal(root.get("ownerUserId"), ownerId));
            } else {
                predicates.add(cb.equal(root.get("visibility"), Visibility.PUBLIC));
            }

            if (criteria.query() != null && !criteria.query().isBlank()) {
                String normalized = TextNormalizer.normalize(criteria.query());
                predicates.add(cb.like(root.get("searchName"), "%" + normalized + "%"));
            }
            if (criteria.difficulty() != null) {
                predicates.add(cb.equal(root.get("difficulty"), criteria.difficulty()));
            }
            if (criteria.maxPreparationMinutes() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("preparationMinutes"), criteria.maxPreparationMinutes()));
            }
            if (criteria.categoryId() != null) {
                var categories = root.join("categoryIds");
                predicates.add(cb.equal(categories, criteria.categoryId()));
                query.distinct(true);
            }
            if (criteria.ingredientIds() != null) {
                for (Long ingredientId : criteria.ingredientIds().stream().distinct().toList()) {
                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<RecipeIngredient> line = sub.from(RecipeIngredient.class);
                    sub.select(line.get("id")).where(
                            cb.equal(line.get("recipe"), root),
                            cb.equal(line.get("ingredientId"), ingredientId));
                    predicates.add(cb.exists(sub));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
