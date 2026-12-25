package com.egrisar.recettes.admin.api;

import com.egrisar.recettes.referential.domain.ReferenceStatus;

import jakarta.validation.constraints.NotNull;

public final class AdminDtos {

    private AdminDtos() {
    }

    /** Élément en attente : type INGREDIENT ou UNIT. */
    public record PendingItem(String type, Long id, String name, String symbol) {
    }

    public record DecisionRequest(@NotNull ReferenceStatus decision) {
    }
}
