package com.egrisar.recettes.admin.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.admin.api.UserAdminDtos.UserView;
import com.egrisar.recettes.admin.audit.AuditService;
import com.egrisar.recettes.auth.domain.AccountStatus;
import com.egrisar.recettes.auth.domain.Role;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.persistence.RefreshTokenRepository;
import com.egrisar.recettes.auth.persistence.UserRepository;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion des comptes par l'administrateur (S7.2) : suspendre, réactiver, programmer la suppression.
 * Un administrateur n'agit jamais sur son propre compte. Chaque action est tracée.
 */
@Service
public class UserAdminService {

    private static final Duration DELETION_DELAY = Duration.ofDays(30);

    private final AuthService auth;
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AuditService audit;

    public UserAdminService(AuthService auth, UserRepository users, RefreshTokenRepository refreshTokens, AuditService audit) {
        this.auth = auth;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<UserView> search(UUID adminPublicId, String query) {
        requireAdmin(adminPublicId);
        PageRequest page = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "id"));
        List<User> found = (query == null || query.isBlank())
                ? users.findAllBy(page)
                : users.findByEmailContainingIgnoreCase(query.trim(), page);
        return found.stream().map(UserAdminService::toView).toList();
    }

    @Transactional
    public void setStatus(UUID adminPublicId, UUID targetPublicId, AccountStatus status) {
        User admin = requireAdmin(adminPublicId);
        User target = findTarget(admin, targetPublicId);
        Instant now = Instant.now();
        switch (status) {
            case DISABLED -> {
                target.disable();
                refreshTokens.revokeAllForUser(target.getId(), now);
                audit.record(admin.getId(), "USER_DISABLED", "USER", targetPublicId.toString(), null);
            }
            case ACTIVE -> {
                target.enable();
                audit.record(admin.getId(), "USER_ENABLED", "USER", targetPublicId.toString(), null);
            }
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STATUS",
                    "Statut attendu : ACTIVE ou DISABLED. La suppression passe par son propre endpoint.");
        }
    }

    /** Programme la suppression : délai de 30 jours, sessions révoquées, purge ensuite par le job quotidien. */
    @Transactional
    public void scheduleDeletion(UUID adminPublicId, UUID targetPublicId) {
        User admin = requireAdmin(adminPublicId);
        User target = findTarget(admin, targetPublicId);
        if (target.getRole() == Role.ADMIN) {
            throw new ApiException(HttpStatus.CONFLICT, "CANNOT_DELETE_ADMIN", "Retirez d'abord le rôle administrateur.");
        }
        Instant now = Instant.now();
        target.requestDeletion(now.plus(DELETION_DELAY));
        refreshTokens.revokeAllForUser(target.getId(), now);
        audit.record(admin.getId(), "USER_DELETION_SCHEDULED", "USER", targetPublicId.toString(), null);
    }

    private User findTarget(User admin, UUID targetPublicId) {
        User target = users.findByPublicId(targetPublicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Élément introuvable."));
        if (target.getId().equals(admin.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_TARGET_SELF", "Vous ne pouvez pas agir sur votre propre compte.");
        }
        return target;
    }

    private User requireAdmin(UUID adminPublicId) {
        User user = auth.currentUser(adminPublicId);
        if (user.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ADMIN_REQUIRED", "Action réservée aux administrateurs.");
        }
        return user;
    }

    private static UserView toView(User user) {
        return new UserView(user.getPublicId(), user.getEmail(), user.isEmailVerified(),
                user.getRole().name(), user.getStatus().name(), user.getCreatedAt());
    }
}
