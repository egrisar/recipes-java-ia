package com.egrisar.recettes.referential.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.common.text.TextNormalizer;
import com.egrisar.recettes.referential.api.ReferentialDtos.CategoryResponse;
import com.egrisar.recettes.referential.api.ReferentialDtos.ReferenceItem;
import com.egrisar.recettes.referential.domain.Ingredient;
import com.egrisar.recettes.referential.domain.ReferenceStatus;
import com.egrisar.recettes.referential.domain.Unit;
import com.egrisar.recettes.referential.persistence.CategoryRepository;
import com.egrisar.recettes.referential.persistence.IngredientRepository;
import com.egrisar.recettes.referential.persistence.UnitRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferentialService {

    private static final int MAX_RESULTS = 50;
    private static final long NO_VIEWER = -1L;

    /** Résultat d'une création : l'élément, et s'il vient d'être créé (201) ou existait déjà (200). */
    public record CreateResult(ReferenceItem item, boolean created) {
    }

    private final CategoryRepository categories;
    private final IngredientRepository ingredients;
    private final UnitRepository units;
    private final AuthService auth;

    public ReferentialService(CategoryRepository categories, IngredientRepository ingredients,
                              UnitRepository units, AuthService auth) {
        this.categories = categories;
        this.ingredients = ingredients;
        this.units = units;
        this.auth = auth;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> activeCategories() {
        return categories.findByActiveTrueOrderBySortOrderAscNameAsc().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getSortOrder()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReferenceItem> searchIngredients(UUID viewer, String query, int limit) {
        long viewerId = viewerId(viewer);
        String pattern = query == null || query.isBlank() ? "%" : "%" + TextNormalizer.normalize(query) + "%";
        int size = Math.min(Math.max(limit, 1), MAX_RESULTS);
        return ingredients.search(viewerId, pattern, PageRequest.of(0, size)).stream()
                .map(i -> new ReferenceItem(i.getId(), i.getName(), null, i.getStatus().name()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReferenceItem> visibleUnits(UUID viewer) {
        return units.visibleTo(viewerId(viewer)).stream()
                .map(u -> new ReferenceItem(u.getId(), u.getName(), u.getSymbol(), u.getStatus().name()))
                .toList();
    }

    /**
     * Propose un ingrédient. Un doublon approuvé renvoie l'existant ; un doublon en attente
     * du même membre aussi. Un doublon en attente d'un autre membre, ou rejeté, est refusé.
     */
    @Transactional
    public CreateResult createIngredient(UUID viewer, String name) {
        User user = verifiedMember(viewer);
        String normalized = TextNormalizer.normalize(name);
        Optional<Ingredient> existing = ingredients.findByNormalizedName(normalized);
        if (existing.isPresent()) {
            Ingredient found = existing.get();
            boolean usable = found.isActive() && (found.getStatus() == ReferenceStatus.APPROVED
                    || (found.getStatus() == ReferenceStatus.PENDING
                        && user.getId().equals(found.getCreatedByUserId())));
            if (usable) {
                return new CreateResult(new ReferenceItem(found.getId(), found.getName(), null,
                        found.getStatus().name()), false);
            }
            throw duplicate(found.getStatus());
        }
        Ingredient created = ingredients.save(new Ingredient(name.trim(), normalized,
                ReferenceStatus.PENDING, user.getId()));
        return new CreateResult(new ReferenceItem(created.getId(), created.getName(), null,
                created.getStatus().name()), true);
    }

    @Transactional
    public CreateResult createUnit(UUID viewer, String name, String symbol) {
        User user = verifiedMember(viewer);
        String normalized = TextNormalizer.normalize(name);
        Optional<Unit> existing = units.findByNormalizedName(normalized);
        if (existing.isPresent()) {
            Unit found = existing.get();
            boolean usable = found.isActive() && (found.getStatus() == ReferenceStatus.APPROVED
                    || (found.getStatus() == ReferenceStatus.PENDING
                        && user.getId().equals(found.getCreatedByUserId())));
            if (usable) {
                return new CreateResult(new ReferenceItem(found.getId(), found.getName(), found.getSymbol(),
                        found.getStatus().name()), false);
            }
            throw duplicate(found.getStatus());
        }
        Unit created = units.save(new Unit(name.trim(), symbol == null || symbol.isBlank() ? null : symbol.trim(),
                normalized, ReferenceStatus.PENDING, user.getId()));
        return new CreateResult(new ReferenceItem(created.getId(), created.getName(), created.getSymbol(),
                created.getStatus().name()), true);
    }

    private User verifiedMember(UUID viewer) {
        if (viewer == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "Connexion requise.");
        }
        User user = auth.currentUser(viewer);
        if (!user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Vérifiez votre adresse e-mail pour proposer un élément.");
        }
        return user;
    }

    private long viewerId(UUID viewer) {
        return viewer == null ? NO_VIEWER : auth.currentUser(viewer).getId();
    }

    private static ApiException duplicate(ReferenceStatus status) {
        if (status == ReferenceStatus.REJECTED) {
            return new ApiException(HttpStatus.CONFLICT, "REFERENCE_REJECTED",
                    "Cet élément a été refusé et ne peut pas être proposé à nouveau.");
        }
        return new ApiException(HttpStatus.CONFLICT, "REFERENCE_ALREADY_EXISTS",
                "Cet élément est déjà proposé et en cours de validation.");
    }
}
