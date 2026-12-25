package com.egrisar.recettes.community.persistence;

import java.util.List;

import com.egrisar.recettes.community.domain.CommentReport;

import org.springframework.data.jpa.repository.Query;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentReportRepository extends JpaRepository<CommentReport, Long> {

    boolean existsByCommentIdAndReporterUserId(Long commentId, Long reporterUserId);

    long countByCommentId(Long commentId);

    List<CommentReport> findByCommentId(Long commentId);

    @Query("select distinct r.commentId from CommentReport r")
    List<Long> findReportedCommentIds();
}
