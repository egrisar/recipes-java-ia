package com.egrisar.recettes.community.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.community.domain.Comment;
import com.egrisar.recettes.community.domain.CommentStatus;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    Optional<Comment> findByPublicId(UUID publicId);

    List<Comment> findByRecipeIdAndStatusOrderByCreatedAtAsc(Long recipeId, CommentStatus status);

    List<Comment> findByRecipeIdAndStatusInOrderByCreatedAtAsc(Long recipeId, java.util.Collection<CommentStatus> statuses);
}
