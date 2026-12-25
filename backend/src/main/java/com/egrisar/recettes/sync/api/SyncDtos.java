package com.egrisar.recettes.sync.api;

import java.time.Instant;
import java.util.List;

import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeResponse;

/**
 * Instantané pour la lecture hors ligne : mes recettes (toutes visibilités) et mes favoris encore publics.
 * Chaque appel renvoie le contenu complet ; le client remplace son cache.
 */
public final class SyncDtos {

    private SyncDtos() {
    }

    public record Snapshot(Instant generatedAt, List<RecipeResponse> recipes, List<RecipeResponse> favorites) {
    }
}
