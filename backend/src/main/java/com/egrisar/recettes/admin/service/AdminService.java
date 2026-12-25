package com.egrisar.recettes.admin.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.admin.api.AdminDtos.PendingItem;
import com.egrisar.recettes.admin.audit.AuditService;
import com.egrisar.recettes.auth.domain.Role;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.referential.domain.Ingredient;
import com.egrisar.recettes.referential.domain.ReferenceStatus;
import com.egrisar.recettes.referential.domain.Unit;
import com.egrisar.recettes.referential.persistence.IngredientRepository;
import com.egrisar.recettes.referential.persistence.UnitRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final AuthService auth;
    private final IngredientRepository ingredients;
    private final UnitRepository units;
    private final AuditService audit;

    public AdminService(AuthService auth, IngredientRepository ingredients, UnitRepository units, AuditService audit) {
        this.auth = auth;
        this.ingredients = ingredients;
        this.units = units;
        this.audit = audit;
    }

    /** Vérifie le rôle ADMIN sur la base, pour chaque action (le jeton ne fait pas foi). */
    private User requireAdmin(UUID adminPublicId) {
        User user = auth.currentUser(adminPublicId);
        if (user.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ADMIN_REQUIRED", "Action réservée aux administrateurs.");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public List<PendingItem> pendingReferences(UUID adminPublicId) {
        requireAdmin(adminPublicId);
        List<PendingItem> items = new ArrayList<>();
        ingredients.findByStatus(ReferenceStatus.PENDING)
                .forEach(i -> items.add(new PendingItem("INGREDIENT", i.getId(), i.getName(), null)));
        units.findByStatus(ReferenceStatus.PENDING)
                .forEach(u -> items.add(new PendingItem("UNIT", u.getId(), u.getName(), u.getSymbol())));
        return items;
    }

    /** Valide (APPROVED) ou refuse (REJECTED) un ingrédient ou une unité proposés. */
    @Transactional
    public void decideIngredient(UUID adminPublicId, Long id, ReferenceStatus decision) {
        User admin = requireAdmin(adminPublicId);
        requireDecision(decision);
        Ingredient ingredient = ingredients.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Élément introuvable."));
        ingredient.changeStatus(decision);
        audit.record(admin.getId(), "REFERENCE_" + decision.name(), "INGREDIENT", String.valueOf(id), null);
    }

    @Transactional
    public void decideUnit(UUID adminPublicId, Long id, ReferenceStatus decision) {
        User admin = requireAdmin(adminPublicId);
        requireDecision(decision);
        Unit unit = units.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Élément introuvable."));
        unit.changeStatus(decision);
        audit.record(admin.getId(), "REFERENCE_" + decision.name(), "UNIT", String.valueOf(id), null);
    }

    private static void requireDecision(ReferenceStatus decision) {
        if (decision != ReferenceStatus.APPROVED && decision != ReferenceStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DECISION", "Décision attendue : APPROVED ou REJECTED.");
        }
    }
}
