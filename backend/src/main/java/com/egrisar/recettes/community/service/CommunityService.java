package com.egrisar.recettes.community.service;

import java.util.UUID;

import java.util.List;

import com.egrisar.recettes.account.domain.UserProfile;
import com.egrisar.recettes.community.domain.Favorite;
import com.egrisar.recettes.community.persistence.FavoriteRepository;
import com.egrisar.recettes.account.persistence.UserProfileRepository;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;
import com.egrisar.recettes.recipe.search.RecipeSearchDtos.SearchResponse;
import com.egrisar.recettes.recipe.search.RecipeSearchService;
import com.egrisar.recettes.recipe.search.RecipeSearchService.Criteria;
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
    private final UserProfileRepository profiles;
    private final RecipeSearchService search;
    private final FavoriteRepository favorites;

    public CommunityService(RecipeRepository recipes, RecipeService recipeService, AuthService auth,
                            UserProfileRepository profiles, RecipeSearchService search,
                            FavoriteRepository favorites) {
        this.favorites = favorites;
        this.recipes = recipes;
        this.recipeService = recipeService;
        this.auth = auth;
        this.profiles = profiles;
        this.search = search;
    }

    @Transactional(readOnly = true)
    public SearchResponse publicSearch(Criteria criteria) {
        return search.publicSearch(criteria);
    }

    /** Recettes publiques d'un membre, identifié par son pseudo (404 si le profil n'existe pas). */
    @Transactional(readOnly = true)
    public List<RecipeSummary> publicRecipesOf(String pseudo) {
        UserProfile profile = profiles.findByPseudoIgnoreCase(pseudo)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profil introuvable."));
        return recipes.findByOwnerUserIdAndVisibilityOrderByUpdatedAtDesc(profile.getUserId(), Visibility.PUBLIC).stream()
                .map(r -> new RecipeSummary(r.getPublicId(), r.getName(), r.getDifficulty().name(),
                        r.getServings(), r.getUpdatedAt()))
                .toList();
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
        // F20 : une recette qui n'est plus publique ne reste dans les favoris de personne.
        if (visibility != Visibility.PUBLIC) {
            favorites.deleteByRecipeId(recipe.getId());
        }
    }

    /** Ajoute une recette publique d'un autre membre à mes favoris (référence, pas de copie). */
    @Transactional
    public void addFavorite(UUID viewerPublicId, UUID recipePublicId) {
        User viewer = verifiedMember(viewerPublicId);
        Recipe recipe = recipes.findByPublicId(recipePublicId)
                .filter(r -> r.getVisibility() == Visibility.PUBLIC)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPE_NOT_FOUND", "Recette introuvable."));
        if (recipe.getOwnerUserId().equals(viewer.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_FAVORITE_OWN", "Une recette à vous est déjà dans votre carnet.");
        }
        if (favorites.findByUserIdAndRecipeId(viewer.getId(), recipe.getId()).isEmpty()) {
            favorites.save(new Favorite(viewer.getId(), recipe.getId()));
        }
    }

    @Transactional
    public void removeFavorite(UUID viewerPublicId, UUID recipePublicId) {
        User viewer = auth.currentUser(viewerPublicId);
        recipes.findByPublicId(recipePublicId).ifPresent(recipe ->
                favorites.findByUserIdAndRecipeId(viewer.getId(), recipe.getId()).ifPresent(favorites::delete));
    }

    /** Mes favoris encore publics, les plus récents d'abord. */
    @Transactional(readOnly = true)
    public List<RecipeSummary> myFavorites(UUID viewerPublicId) {
        User viewer = auth.currentUser(viewerPublicId);
        return favorites.findByUserIdOrderByCreatedAtDesc(viewer.getId()).stream()
                .map(f -> recipes.findById(f.getRecipeId()))
                .flatMap(java.util.Optional::stream)
                .filter(r -> r.getVisibility() == Visibility.PUBLIC)
                .map(r -> new RecipeSummary(r.getPublicId(), r.getName(), r.getDifficulty().name(),
                        r.getServings(), r.getUpdatedAt()))
                .toList();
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

    private User verifiedMember(UUID viewerPublicId) {
        User user = auth.currentUser(viewerPublicId);
        if (!user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Vérifiez votre adresse e-mail pour continuer.");
        }
        return user;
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
