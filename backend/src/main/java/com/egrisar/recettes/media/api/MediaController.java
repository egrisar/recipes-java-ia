package com.egrisar.recettes.media.api;

import java.util.UUID;

import com.egrisar.recettes.account.api.AccountDtos.CountryResponse;
import com.egrisar.recettes.account.service.AccountService;
import com.egrisar.recettes.account.service.ProfilePhotoService;
import com.egrisar.recettes.recipe.service.RecipePhotoService;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

@RestController
public class MediaController {

    private final RecipePhotoService recipePhotos;
    private final ProfilePhotoService profilePhotos;
    private final AccountService accounts;

    public MediaController(RecipePhotoService recipePhotos, ProfilePhotoService profilePhotos,
                           AccountService accounts) {
        this.recipePhotos = recipePhotos;
        this.profilePhotos = profilePhotos;
        this.accounts = accounts;
    }

    @PutMapping("/api/v1/recipes/{id}/photo")
    public ResponseEntity<Void> setRecipePhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                               @RequestParam("file") MultipartFile file) {
        recipePhotos.setPhoto(subject(jwt), id, file);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/recipes/{id}/photo")
    public ResponseEntity<Void> removeRecipePhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        recipePhotos.removePhoto(subject(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/recipes/{id}/photo")
    public ResponseEntity<byte[]> recipePhoto(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                              @RequestParam(defaultValue = "full") String size) {
        return jpeg(recipePhotos.read(subject(jwt), id, "thumb".equals(size)));
    }

    @PutMapping("/api/v1/users/me/profile/photo")
    public ResponseEntity<Void> setProfilePhoto(@AuthenticationPrincipal Jwt jwt,
                                                @RequestParam("file") MultipartFile file) {
        profilePhotos.setPhoto(subject(jwt), file);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/users/me/profile/photo")
    public ResponseEntity<Void> removeProfilePhoto(@AuthenticationPrincipal Jwt jwt) {
        profilePhotos.removePhoto(subject(jwt));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/profiles/{pseudo}/photo")
    public ResponseEntity<byte[]> profilePhoto(@PathVariable String pseudo) {
        return jpeg(profilePhotos.publicThumb(pseudo));
    }

    @GetMapping("/api/v1/countries")
    public List<CountryResponse> countries() {
        return accounts.activeCountries();
    }

    private static ResponseEntity<byte[]> jpeg(byte[] content) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(content);
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
