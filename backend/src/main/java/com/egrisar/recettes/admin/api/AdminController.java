package com.egrisar.recettes.admin.api;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.admin.api.AdminDtos.DecisionRequest;
import com.egrisar.recettes.admin.api.AdminDtos.PendingItem;
import com.egrisar.recettes.admin.service.AdminService;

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
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/references/pending")
    public List<PendingItem> pending(@AuthenticationPrincipal Jwt jwt) {
        return admin.pendingReferences(subject(jwt));
    }

    @PutMapping("/ingredients/{id}/decision")
    public ResponseEntity<Void> decideIngredient(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                 @Valid @RequestBody DecisionRequest request) {
        admin.decideIngredient(subject(jwt), id, request.decision());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/units/{id}/decision")
    public ResponseEntity<Void> decideUnit(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                           @Valid @RequestBody DecisionRequest request) {
        admin.decideUnit(subject(jwt), id, request.decision());
        return ResponseEntity.noContent().build();
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
