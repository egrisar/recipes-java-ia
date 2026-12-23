package com.egrisar.recettes.carnet.api;

import java.util.List;
import java.util.UUID;

import com.egrisar.recettes.carnet.api.CarnetDtos.NoteRequest;
import com.egrisar.recettes.carnet.api.CarnetDtos.NoteResponse;
import com.egrisar.recettes.carnet.service.CarnetService;
import com.egrisar.recettes.recipe.api.RecipeDtos.RecipeSummary;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CarnetController {

    private final CarnetService carnet;

    public CarnetController(CarnetService carnet) {
        this.carnet = carnet;
    }

    @PutMapping("/api/v1/recipes/{id}/preference")
    public ResponseEntity<Void> markPreferred(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        carnet.setPreferred(subject(jwt), id, true);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/recipes/{id}/preference")
    public ResponseEntity<Void> unmarkPreferred(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        carnet.setPreferred(subject(jwt), id, false);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/recipes/preferred")
    public List<RecipeSummary> preferred(@AuthenticationPrincipal Jwt jwt) {
        return carnet.preferred(subject(jwt));
    }

    @GetMapping("/api/v1/recipes/{id}/note")
    public NoteResponse note(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return carnet.note(subject(jwt), id);
    }

    @PutMapping("/api/v1/recipes/{id}/note")
    public NoteResponse saveNote(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                 @Valid @RequestBody NoteRequest request) {
        return carnet.saveNote(subject(jwt), id, request.content());
    }

    @DeleteMapping("/api/v1/recipes/{id}/note")
    public ResponseEntity<Void> deleteNote(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        carnet.deleteNote(subject(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
