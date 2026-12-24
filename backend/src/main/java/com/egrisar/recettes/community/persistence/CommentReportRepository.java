package com.egrisar.recettes.community.persistence;

import com.egrisar.recettes.community.domain.CommentReport;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentReportRepository extends JpaRepository<CommentReport, Long> {

    boolean existsByCommentIdAndReporterUserId(Long commentId, Long reporterUserId);
}
