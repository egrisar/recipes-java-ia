package com.egrisar.recettes.admin.api;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.admin.api.UserAdminDtos.StatusRequest;
import com.egrisar.recettes.admin.api.UserAdminDtos.UserView;
import com.egrisar.recettes.admin.service.UserAdminService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
public class UserAdminController {

    private final UserAdminService users;

    public UserAdminController(UserAdminService users) {
        this.users = users;
    }

    @GetMapping
    public List<UserView> search(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String q) {
        return users.search(UUID.fromString(jwt.getSubject()), q);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Void> setStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                          @Valid @RequestBody StatusRequest request) {
        users.setStatus(UUID.fromString(jwt.getSubject()), id, request.status());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> scheduleDeletion(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        users.scheduleDeletion(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.accepted().build();
    }
}
