package com.egrisar.recettes.auth.api;

import java.util.UUID;

import com.egrisar.recettes.account.api.AccountDtos.DeleteAccountRequest;
import com.egrisar.recettes.account.api.AccountDtos.ProfileRequest;
import com.egrisar.recettes.account.api.AccountDtos.ProfileResponse;
import com.egrisar.recettes.account.service.AccountService;
import com.egrisar.recettes.auth.api.AuthDtos.MeResponse;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final AuthService auth;
    private final AccountService accounts;

    public UserController(AuthService auth, AccountService accounts) {
        this.auth = auth;
        this.accounts = accounts;
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        User user = auth.currentUser(subject(jwt));
        return new MeResponse(user.getPublicId().toString(), user.getEmail(),
                user.isEmailVerified(), user.getRole().name());
    }

    @PutMapping("/me/profile")
    public ProfileResponse updateProfile(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody ProfileRequest request) {
        return accounts.updateProfile(subject(jwt), request.pseudo(), request.biography(), request.countryCode());
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteAccount(@AuthenticationPrincipal Jwt jwt,
                                              @Valid @RequestBody DeleteAccountRequest request) {
        accounts.requestDeletion(subject(jwt), request.password());
        return ResponseEntity.accepted().build();
    }

    private static UUID subject(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
