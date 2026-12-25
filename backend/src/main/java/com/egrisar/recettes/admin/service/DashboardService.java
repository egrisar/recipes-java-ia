package com.egrisar.recettes.admin.service;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.admin.api.DashboardDtos.AuditEntry;
import com.egrisar.recettes.admin.api.DashboardDtos.Counters;
import com.egrisar.recettes.admin.api.DashboardDtos.Dashboard;
import com.egrisar.recettes.admin.audit.AuditLogRepository;
import com.egrisar.recettes.auth.domain.AccountStatus;
import com.egrisar.recettes.auth.domain.Role;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.persistence.UserRepository;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.community.persistence.CommentReportRepository;
import com.egrisar.recettes.recipe.domain.Visibility;
import com.egrisar.recettes.recipe.persistence.RecipeRepository;
import com.egrisar.recettes.referential.domain.ReferenceStatus;
import com.egrisar.recettes.referential.persistence.IngredientRepository;
import com.egrisar.recettes.referential.persistence.UnitRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tableau de bord (S7.1) : compteurs de suivi et dernières actions d'administration. */
@Service
public class DashboardService {

    private final AuthService auth;
    private final IngredientRepository ingredients;
    private final UnitRepository units;
    private final CommentReportRepository reports;
    private final UserRepository users;
    private final RecipeRepository recipes;
    private final AuditLogRepository audit;

    public DashboardService(AuthService auth, IngredientRepository ingredients, UnitRepository units,
                            CommentReportRepository reports, UserRepository users, RecipeRepository recipes,
                            AuditLogRepository audit) {
        this.auth = auth;
        this.ingredients = ingredients;
        this.units = units;
        this.reports = reports;
        this.users = users;
        this.recipes = recipes;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard(UUID adminPublicId) {
        User admin = auth.currentUser(adminPublicId);
        if (admin.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ADMIN_REQUIRED", "Action réservée aux administrateurs.");
        }
        Counters counters = new Counters(
                ingredients.countByStatus(ReferenceStatus.PENDING),
                units.countByStatus(ReferenceStatus.PENDING),
                reports.findReportedCommentIds().size(),
                users.count(),
                users.countByStatus(AccountStatus.DISABLED),
                users.countByStatus(AccountStatus.DELETION_PENDING),
                recipes.countByVisibility(Visibility.PUBLIC));
        List<AuditEntry> recent = audit.findTop20ByOrderByCreatedAtDesc().stream()
                .map(a -> new AuditEntry(a.getAction(), a.getTargetType(), a.getTargetId(), a.getCreatedAt()))
                .toList();
        return new Dashboard(counters, recent);
    }
}
