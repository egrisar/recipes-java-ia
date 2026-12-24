package com.egrisar.recettes.community.api;

import java.time.Instant;
import java.util.UUID;

import com.egrisar.recettes.community.domain.ReportReason;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class CommentDtos {

    private CommentDtos() {
    }

    public record CommentRequest(@NotBlank @Size(max = 2000) String content) {
    }

    public record HiddenRequest(@NotNull Boolean hidden) {
    }

    public record ReportRequest(@NotNull ReportReason reason) {
    }

    /** Pseudo de l'auteur (ou « Membre » sans profil). Jamais d'e-mail. */
    public record CommentResponse(UUID id, String authorName, String content, Instant createdAt, Instant updatedAt) {
    }
}
