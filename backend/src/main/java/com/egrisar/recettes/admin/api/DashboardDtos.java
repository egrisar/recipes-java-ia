package com.egrisar.recettes.admin.api;

import java.time.Instant;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record Counters(long pendingIngredients, long pendingUnits, long reportedComments,
                           long usersTotal, long usersDisabled, long usersPendingDeletion, long publicRecipes) {
    }

    public record AuditEntry(String action, String targetType, String targetId, Instant createdAt) {
    }

    public record Dashboard(Counters counters, List<AuditEntry> recentActivity) {
    }
}
