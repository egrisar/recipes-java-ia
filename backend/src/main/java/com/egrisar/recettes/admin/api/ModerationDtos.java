package com.egrisar.recettes.admin.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.community.domain.CommentStatus;

import jakarta.validation.constraints.NotNull;

public final class ModerationDtos {

    private ModerationDtos() {
    }

    /** Commentaire signalé : nombre de signalements et motifs, sans identité des signalants. */
    public record ReportedComment(UUID id, String recipeId, String content, String status, long reportCount,
                                  List<String> reasons, Instant createdAt) {
    }

    /** VISIBLE (rétablir), HIDDEN_BY_ADMIN (masquer) ou DELETED (supprimer). */
    public record CommentDecisionRequest(@NotNull CommentStatus status) {
    }
}
