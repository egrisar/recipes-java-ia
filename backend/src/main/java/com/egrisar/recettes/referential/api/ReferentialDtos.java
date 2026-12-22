package com.egrisar.recettes.referential.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ReferentialDtos {

    private ReferentialDtos() {
    }

    public record CategoryResponse(Long id, String name, String slug, String description, int sortOrder) {
    }

    /** Ingrédient ou unité. Le symbole n'est renseigné que pour les unités. */
    public record ReferenceItem(Long id, String name, String symbol, String status) {
    }

    public record NameRequest(@NotBlank @Size(min = 2, max = 120) String name) {
    }

    public record UnitRequest(
            @NotBlank @Size(min = 1, max = 60) String name,
            @Size(max = 20) String symbol) {
    }
}
