package com.egrisar.recettes.community.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "comment_reports")
public class CommentReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "comment_id", nullable = false)
    private Long commentId;

    @Column(name = "reporter_user_id", nullable = false)
    private Long reporterUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportReason reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CommentReport() {
    }

    public String reasonName() {
        return reason.name();
    }

    public CommentReport(Long commentId, Long reporterUserId, ReportReason reason) {
        this.commentId = commentId;
        this.reporterUserId = reporterUserId;
        this.reason = reason;
        this.createdAt = Instant.now();
    }
}
