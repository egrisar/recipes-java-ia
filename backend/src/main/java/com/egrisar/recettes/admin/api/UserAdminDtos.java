package com.egrisar.recettes.admin.api;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public final class UserAdminDtos {

    private UserAdminDtos() {
    }

    public record UserView(UUID id, String email, boolean emailVerified, String role, String status, Instant createdAt) {
    }

    /** ACTIVE (réactiver) ou DISABLED (suspendre). La suppression passe par un autre endpoint. */
    public record StatusRequest(@NotNull com.egrisar.recettes.auth.domain.AccountStatus status) {
    }
}
