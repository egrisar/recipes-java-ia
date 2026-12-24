package com.egrisar.recettes.community.service;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.account.persistence.UserProfileRepository;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.community.api.CommentDtos.CommentResponse;
import com.egrisar.recettes.community.domain.Comment;
import com.egrisar.recettes.community.domain.CommentReport;
import com.egrisar.recettes.community.domain.CommentStatus;
import com.egrisar.recettes.community.domain.ReportReason;
import com.egrisar.recettes.community.persistence.CommentRepository;
import com.egrisar.recettes.community.persistence.CommentReportRepository;
import com.egrisar.recettes.recipe.domain.Recipe;
import com.egrisar.recettes.recipe.domain.Visibility;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Commentaires des recettes publiques et signalements.
 * - publier exige un compte vérifié ; l'auteur modifie ou supprime son commentaire ;
 * - le propriétaire de la recette peut masquer ou réafficher un commentaire ;
 * - un membre signale un commentaire une seule fois ; on ne signale pas son propre commentaire.
 */
@Service
public class CommentService {

    private final RecipeRepository recipes;
    private final CommentRepository comments;
    private final CommentReportRepository reports;
    private final UserProfileRepository profiles;
    private final AuthService auth;

    public CommentService(RecipeRepository recipes, CommentRepository comments, CommentReportRepository reports,
                          UserProfileRepository profiles, AuthService auth) {
        this.recipes = recipes;
        this.comments = comments;
        this.reports = reports;
        this.profiles = profiles;
        this.auth = auth;
    }

    /** Le propriétaire voit aussi les commentaires qu'il a masqués, pour pouvoir les réafficher. */
    @Transactional(readOnly = true)
    public List<CommentResponse> list(UUID viewerPublicId, UUID recipePublicId) {
        Recipe recipe = publicRecipe(recipePublicId);
        Long viewerId = viewerPublicId == null ? null : auth.currentUser(viewerPublicId).getId();
        boolean owner = viewerId != null && viewerId.equals(recipe.getOwnerUserId());
        List<CommentStatus> statuses = owner
                ? List.of(CommentStatus.VISIBLE, CommentStatus.HIDDEN_BY_OWNER)
                : List.of(CommentStatus.VISIBLE);
        return comments.findByRecipeIdAndStatusInOrderByCreatedAtAsc(recipe.getId(), statuses).stream()
                .map(c -> toResponse(c, viewerId, recipe.getOwnerUserId()))
                .toList();
    }

    @Transactional
    public CommentResponse add(UUID viewerPublicId, UUID recipePublicId, String content) {
        User author = verifiedMember(viewerPublicId);
        Recipe recipe = publicRecipe(recipePublicId);
        Comment comment = comments.save(new Comment(recipe.getId(), author.getId(), content.trim()));
        return toResponse(comment, author.getId(), recipe.getOwnerUserId());
    }

    @Transactional
    public CommentResponse edit(UUID viewerPublicId, UUID commentPublicId, String content) {
        Comment comment = visibleOwnComment(viewerPublicId, commentPublicId);
        comment.changeContent(content.trim());
        return toResponse(comment, viewerIdOf(viewerPublicId), ownerOf(comment));
    }

    @Transactional
    public void delete(UUID viewerPublicId, UUID commentPublicId) {
        Comment comment = find(commentPublicId);
        User viewer = auth.currentUser(viewerPublicId);
        if (!viewer.getId().equals(comment.getAuthorUserId()) || comment.getStatus() == CommentStatus.DELETED) {
            throw notFound();
        }
        comment.changeStatus(CommentStatus.DELETED);
    }

    /** Réservé au propriétaire de la recette : masquer ou réafficher. */
    @Transactional
    public void setHidden(UUID viewerPublicId, UUID commentPublicId, boolean hidden) {
        Comment comment = find(commentPublicId);
        User viewer = auth.currentUser(viewerPublicId);
        Recipe recipe = recipes.findById(comment.getRecipeId()).orElseThrow(CommentService::notFound);
        if (!viewer.getId().equals(recipe.getOwnerUserId()) || comment.getStatus() == CommentStatus.DELETED) {
            throw notFound();
        }
        if (comment.getStatus() == CommentStatus.HIDDEN_BY_ADMIN) {
            throw notFound();
        }
        comment.changeStatus(hidden ? CommentStatus.HIDDEN_BY_OWNER : CommentStatus.VISIBLE);
    }

    @Transactional
    public void report(UUID viewerPublicId, UUID commentPublicId, ReportReason reason) {
        User reporter = verifiedMember(viewerPublicId);
        Comment comment = find(commentPublicId);
        if (comment.getStatus() != CommentStatus.VISIBLE) {
            throw notFound();
        }
        if (comment.getAuthorUserId().equals(reporter.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_REPORT_OWN", "Vous ne pouvez pas signaler votre propre commentaire.");
        }
        if (reports.existsByCommentIdAndReporterUserId(comment.getId(), reporter.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_REPORTED", "Vous avez déjà signalé ce commentaire.");
        }
        reports.save(new CommentReport(comment.getId(), reporter.getId(), reason));
    }

    private Comment visibleOwnComment(UUID viewerPublicId, UUID commentPublicId) {
        Comment comment = find(commentPublicId);
        User viewer = auth.currentUser(viewerPublicId);
        if (!viewer.getId().equals(comment.getAuthorUserId()) || comment.getStatus() != CommentStatus.VISIBLE) {
            throw notFound();
        }
        return comment;
    }

    private Comment find(UUID commentPublicId) {
        return comments.findByPublicId(commentPublicId).orElseThrow(CommentService::notFound);
    }

    private Recipe publicRecipe(UUID recipePublicId) {
        return recipes.findByPublicId(recipePublicId)
                .filter(r -> r.getVisibility() == Visibility.PUBLIC)
                .orElseThrow(CommentService::notFound);
    }

    private User verifiedMember(UUID viewerPublicId) {
        User user = auth.currentUser(viewerPublicId);
        if (!user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Vérifiez votre adresse e-mail pour participer.");
        }
        return user;
    }

    private String authorName(Long authorUserId) {
        return profiles.findById(authorUserId).map(p -> p.getPseudo()).orElse("Membre");
    }

    private CommentResponse toResponse(Comment comment, Long viewerId, Long recipeOwnerId) {
        boolean mine = viewerId != null && viewerId.equals(comment.getAuthorUserId());
        boolean owner = viewerId != null && viewerId.equals(recipeOwnerId);
        return new CommentResponse(comment.getPublicId(), authorName(comment.getAuthorUserId()),
                comment.getContent(), comment.getCreatedAt(), comment.getUpdatedAt(),
                mine, owner, comment.getStatus() == CommentStatus.HIDDEN_BY_OWNER);
    }

    private Long viewerIdOf(UUID viewerPublicId) {
        return viewerPublicId == null ? null : auth.currentUser(viewerPublicId).getId();
    }

    private Long ownerOf(Comment comment) {
        return recipes.findById(comment.getRecipeId()).map(Recipe::getOwnerUserId).orElse(null);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Élément introuvable.");
    }
}
