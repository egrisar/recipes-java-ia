package com.egrisar.recettes.community.service;

import java.util.UUID;

import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;
import com.egrisar.recettes.recipe.domain.Recipe;
import com.egrisar.recettes.recipe.domain.Visibility;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;
import com.egrisar.recettes.recipe.service.RecipeService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publication et lecture communautaire. Règles :
 * - publier (non répertoriée ou publique) exige un compte dont l'e-mail est vérifié ;
 * - PUBLIC : lisible par tous ; UNLISTED : par les membres vérifiés qui connaissent le lien ;
 * - toute autre lecture répond 404, pour ne pas révéler l'existence d'une recette.
 */
@Service
public class CommunityService {

    private final RecipeRepository recipes;
    private final RecipeService recipeService;
    private final AuthService auth;

    public CommunityService(RecipeRepository recipes, RecipeService recipeService, AuthService auth) {
        this.recipes = recipes;
        this.recipeService = recipeService;
        this.auth = auth;
    }

    @Transactional
    public void setVisibility(UUID ownerPublicId, UUID recipeId, Visibility visibility) {
        User owner = auth.currentUser(ownerPublicId);
        if (visibility != Visibility.PRIVATE && !owner.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Vérifiez votre adresse e-mail pour publier une recette.");
        }
        Recipe recipe = recipes.findByPublicId(recipeId)
                .filter(r -> r.getOwnerUserId().equals(owner.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPE_NOT_FOUND", "Recette introuvable."));
        recipe.changeVisibility(visibility);
    }

    /** viewerPublicId est null pour un visiteur non connecté. */
    @Transactional(readOnly = true)
    public RecipeResponse read(UUID viewerPublicId, UUID recipeId) {
        Recipe recipe = recipes.findByPublicId(recipeId).orElseThrow(AuthorizationFailures::notFound);
        if (!canRead(recipe, viewerPublicId)) {
            throw AuthorizationFailures.notFound();
        }
        return recipeService.toResponse(recipe);
    }

    private boolean canRead(Recipe recipe, UUID viewerPublicId) {
        if (viewerPublicId == null) {
            return recipe.getVisibility() == Visibility.PUBLIC;
        }
        User viewer = auth.currentUser(viewerPublicId);
        if (viewer.getId().equals(recipe.getOwnerUserId())) {
            return true;
        }
        return switch (recipe.getVisibility()) {
            case PUBLIC -> true;
            case UNLISTED -> viewer.isEmailVerified();
            case PRIVATE -> false;
        };
    }

    /** Erreur 404 commune : même réponse qu'une recette inexistante. */
    static final class AuthorizationFailures {

        private AuthorizationFailures() {
        }

        static ApiException notFound() {
            return new ApiException(HttpStatus.NOT_FOUND, "RECIPE_NOT_FOUND", "Recette introuvable.");
        }
    }
}
