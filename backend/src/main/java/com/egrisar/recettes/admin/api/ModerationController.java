package com.egrisar.recettes.admin.api;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.admin.api.ModerationDtos.CommentDecisionRequest;
import com.egrisar.recettes.admin.api.ModerationDtos.ReportedComment;
import com.egrisar.recettes.admin.service.ModerationService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class ModerationController {

    private final ModerationService moderation;

    public ModerationController(ModerationService moderation) {
        this.moderation = moderation;
    }

    @GetMapping("/moderation/reports")
    public List<ReportedComment> reports(@AuthenticationPrincipal Jwt jwt) {
        return moderation.reportedComments(UUID.fromString(jwt.getSubject()));
    }

    @PutMapping("/comments/{id}/decision")
    public ResponseEntity<Void> decideComment(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                              @Valid @RequestBody CommentDecisionRequest request) {
        moderation.decideComment(UUID.fromString(jwt.getSubject()), id, request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/recipes/{id}/unpublish")
    public ResponseEntity<Void> unpublish(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        moderation.unpublishRecipe(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }
}
