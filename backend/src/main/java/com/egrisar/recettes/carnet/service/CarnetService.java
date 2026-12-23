package com.egrisar.recettes.carnet.service;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.carnet.api.CarnetDtos.NoteResponse;
import com.egrisar.recettes.carnet.domain.PersonalNote;
import com.egrisar.recettes.carnet.persistence.PersonalNoteRepository;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;
import com.egrisar.recettes.recipe.domain.Recipe;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carnet personnel : recettes préférées et notes. Tout est limité au propriétaire de la recette.
 */
@Service
public class CarnetService {

    private final RecipeRepository recipes;
    private final PersonalNoteRepository notes;
    private final AuthService auth;

    public CarnetService(RecipeRepository recipes, PersonalNoteRepository notes, AuthService auth) {
        this.recipes = recipes;
        this.notes = notes;
        this.auth = auth;
    }

    @Transactional
    public void setPreferred(UUID ownerPublicId, UUID recipeId, boolean preferred) {
        owned(ownerPublicId, recipeId).changePreferred(preferred);
    }

    @Transactional(readOnly = true)
    public List<RecipeSummary> preferred(UUID ownerPublicId) {
        User owner = auth.currentUser(ownerPublicId);
        return recipes.findByOwnerUserIdAndPreferredTrueOrderByUpdatedAtDesc(owner.getId()).stream()
                .map(r -> new RecipeSummary(r.getPublicId(), r.getName(), r.getDifficulty().name(),
                        r.getServings(), r.getUpdatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public NoteResponse note(UUID ownerPublicId, UUID recipeId) {
        Recipe recipe = owned(ownerPublicId, recipeId);
        return notes.findByUserIdAndRecipeId(recipe.getOwnerUserId(), recipe.getId())
                .map(n -> new NoteResponse(n.getContent(), n.getUpdatedAt()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOTE_NOT_FOUND", "Aucune note pour cette recette."));
    }

    /** Crée ou remplace la note (une seule par utilisateur et par recette). */
    @Transactional
    public NoteResponse saveNote(UUID ownerPublicId, UUID recipeId, String content) {
        Recipe recipe = owned(ownerPublicId, recipeId);
        PersonalNote note = notes.findByUserIdAndRecipeId(recipe.getOwnerUserId(), recipe.getId())
                .orElseGet(() -> new PersonalNote(recipe.getOwnerUserId(), recipe.getId(), content));
        note.changeContent(content);
        notes.save(note);
        return new NoteResponse(note.getContent(), note.getUpdatedAt());
    }

    @Transactional
    public void deleteNote(UUID ownerPublicId, UUID recipeId) {
        Recipe recipe = owned(ownerPublicId, recipeId);
        notes.deleteByUserIdAndRecipeId(recipe.getOwnerUserId(), recipe.getId());
    }

    /** Une recette d'un autre membre est introuvable, comme pour le reste de l'API. */
    private Recipe owned(UUID ownerPublicId, UUID recipeId) {
        User owner = auth.currentUser(ownerPublicId);
        return recipes.findByPublicIdAndOwnerUserId(recipeId, owner.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECIPE_NOT_FOUND", "Recette introuvable."));
    }
}
