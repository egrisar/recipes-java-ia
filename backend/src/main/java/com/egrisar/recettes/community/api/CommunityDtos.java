package com.egrisar.recettes.community.api;

import com.egrisar.recettes.recipe.domain.Visibility;

import jakarta.validation.constraints.NotNull;

public final class CommunityDtos {

    private CommunityDtos() {
    }

    public record VisibilityRequest(@NotNull Visibility visibility) {
    }
}
