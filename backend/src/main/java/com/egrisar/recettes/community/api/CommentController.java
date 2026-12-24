package com.egrisar.recettes.community.api;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.community.api.CommentDtos.CommentRequest;
import com.egrisar.recettes.community.api.CommentDtos.CommentResponse;
import com.egrisar.recettes.community.api.CommentDtos.HiddenRequest;
import com.egrisar.recettes.community.api.CommentDtos.ReportRequest;
import com.egrisar.recettes.community.service.CommentService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommentController {

    private final CommentService comments;

    public CommentController(CommentService comments) {
        this.comments = comments;
    }

    @GetMapping("/api/v1/community/recipes/{id}/comments")
    public List<CommentResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return comments.list(jwt == null ? null : UUID.fromString(jwt.getSubject()), id);
    }

    @PostMapping("/api/v1/community/recipes/{id}/comments")
    public ResponseEntity<CommentResponse> add(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                               @Valid @RequestBody CommentRequest request) {
        CommentResponse created = comments.add(subject(jwt), id, request.content());
        return ResponseEntity.status(201).body(created);
    }

    @PutMapping("/api/v1/community/comments/{id}")
    public CommentResponse edit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                @Valid @RequestBody CommentRequest request) {
        return comments.edit(subject(jwt), id, request.content());
    }

    @DeleteMapping("/api/v1/community/comments/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        comments.delete(subject(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/v1/community/comments/{id}/hidden")
    public ResponseEntity<Void> setHidden(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                          @Valid @RequestBody HiddenRequest request) {
        comments.setHidden(subject(jwt), id, request.hidden());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/community/comments/{id}/reports")
    public ResponseEntity<Void> report(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                       @Valid @RequestBody ReportRequest request) {
        comments.report(subject(jwt), id, request.reason());
        return ResponseEntity.noContent().build();
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
