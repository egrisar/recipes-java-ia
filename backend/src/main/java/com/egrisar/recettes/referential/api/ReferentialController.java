package com.egrisar.recettes.referential.api;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.referential.api.ReferentialDtos.CategoryResponse;
import com.egrisar.recettes.referential.api.ReferentialDtos.NameRequest;
import com.egrisar.recettes.referential.api.ReferentialDtos.ReferenceItem;
import com.egrisar.recettes.referential.api.ReferentialDtos.UnitRequest;
import com.egrisar.recettes.referential.service.ReferentialService;
import com.egrisar.recettes.referential.service.ReferentialService.CreateResult;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ReferentialController {

    private final ReferentialService referentials;

    public ReferentialController(ReferentialService referentials) {
        this.referentials = referentials;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return referentials.activeCategories();
    }

    @GetMapping("/ingredients")
    public List<ReferenceItem> ingredients(@AuthenticationPrincipal Jwt jwt,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(defaultValue = "20") int limit) {
        return referentials.searchIngredients(viewer(jwt), q, limit);
    }

    @PostMapping("/ingredients")
    public ResponseEntity<ReferenceItem> createIngredient(@AuthenticationPrincipal Jwt jwt,
                                                          @Valid @RequestBody NameRequest request) {
        return respond(referentials.createIngredient(viewer(jwt), request.name()));
    }

    @GetMapping("/units")
    public List<ReferenceItem> units(@AuthenticationPrincipal Jwt jwt) {
        return referentials.visibleUnits(viewer(jwt));
    }

    @PostMapping("/units")
    public ResponseEntity<ReferenceItem> createUnit(@AuthenticationPrincipal Jwt jwt,
                                                    @Valid @RequestBody UnitRequest request) {
        return respond(referentials.createUnit(viewer(jwt), request.name(), request.symbol()));
    }

    private static ResponseEntity<ReferenceItem> respond(CreateResult result) {
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.item());
    }

    /** Null pour un visiteur non connecté (les lectures sont publiques). */
    private static UUID viewer(Jwt jwt) {
        return jwt == null ? null : UUID.fromString(jwt.getSubject());
    }
}
