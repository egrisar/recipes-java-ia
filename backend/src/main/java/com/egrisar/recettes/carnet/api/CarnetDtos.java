package com.egrisar.recettes.carnet.api;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CarnetDtos {

    private CarnetDtos() {
    }

    public record NoteRequest(@NotBlank @Size(max = 5000) String content) {
    }

    public record NoteResponse(String content, Instant updatedAt) {
    }
}
