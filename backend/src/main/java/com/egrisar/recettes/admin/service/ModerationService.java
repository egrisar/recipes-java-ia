package com.egrisar.recettes.admin.service;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.admin.api.ModerationDtos.CommentDecisionRequest;
import com.egrisar.recettes.admin.api.ModerationDtos.ReportedComment;
import com.egrisar.recettes.admin.audit.AuditService;
import com.egrisar.recettes.auth.domain.Role;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.community.domain.Comment;
import com.egrisar.recettes.community.domain.CommentStatus;
import com.egrisar.recettes.community.persistence.CommentRepository;
import com.egrisar.recettes.community.persistence.CommentReportRepository;
import com.egrisar.recettes.community.persistence.FavoriteRepository;
import com.egrisar.recettes.recipe.domain.Recipe;
import com.egrisar.recettes.recipe.domain.Visibility;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Modération : commentaires signalés (S7.4) et retrait de recettes publiques (S7.3).
 * Toute décision est tracée dans le journal d'audit, dans la même transaction.
 */
@Service
public class ModerationService {

    private final AuthService auth;
    private final CommentRepository comments;
    private final CommentReportRepository reports;
    private final RecipeRepository recipes;
    private final FavoriteRepository favorites;
    private final AuditService audit;

    public ModerationService(AuthService auth, CommentRepository comments, CommentReportRepository reports,
                             RecipeRepository recipes, FavoriteRepository favorites, AuditService audit) {
        this.auth = auth;
        this.comments = comments;
        this.reports = reports;
        this.recipes = recipes;
        this.favorites = favorites;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ReportedComment> reportedComments(UUID adminPublicId) {
        requireAdmin(adminPublicId);
        return reports.findReportedCommentIds().stream()
                .map(id -> comments.findById(id))
                .flatMap(java.util.Optional::stream)
                .filter(c -> c.getStatus() != CommentStatus.DELETED)
                .map(c -> new ReportedComment(c.getPublicId(), recipePublicId(c), c.getContent(),
                        c.getStatus().name(), reports.countByCommentId(c.getId()),
                        reports.findByCommentId(c.getId()).stream().map(r -> r.reasonName()).toList(),
                        c.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void decideComment(UUID adminPublicId, UUID commentPublicId, CommentDecisionRequest request) {
        User admin = requireAdmin(adminPublicId);
        CommentStatus target = request.status();
        if (target != CommentStatus.VISIBLE && target != CommentStatus.HIDDEN_BY_ADMIN && target != CommentStatus.DELETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DECISION", "Décision attendue : VISIBLE, HIDDEN_BY_ADMIN ou DELETED.");
        }
        Comment comment = comments.findByPublicId(commentPublicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Élément introuvable."));
        comment.changeStatus(target);
        audit.record(admin.getId(), "COMMENT_" + target.name(), "COMMENT", commentPublicId.toString(), null);
    }

    /** Retrait d'une recette publique : elle redevient privée et sort des favoris (F20). */
    @Transactional
    public void unpublishRecipe(UUID adminPublicId, UUID recipePublicId) {
        User admin = requireAdmin(adminPublicId);
        Recipe recipe = recipes.findByPublicId(recipePublicId)
                .filter(r -> r.getVisibility() == Visibility.PUBLIC)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Élément introuvable."));
        recipe.changeVisibility(Visibility.PRIVATE);
        favorites.deleteByRecipeId(recipe.getId());
        audit.record(admin.getId(), "RECIPE_UNPUBLISHED", "RECIPE", recipePublicId.toString(), null);
    }

    private String recipePublicId(Comment comment) {
        return recipes.findById(comment.getRecipeId()).map(r -> r.getPublicId().toString()).orElse(null);
    }

    private User requireAdmin(UUID adminPublicId) {
        User user = auth.currentUser(adminPublicId);
        if (user.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ADMIN_REQUIRED", "Action réservée aux administrateurs.");
        }
        return user;
    }
}
