package com.egrisar.recettes.auth.api;

import java.util.UUID;

import com.egrisar.recettes.auth.api.AuthDtos.MeResponse;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.service.AuthService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final AuthService auth;

    public UserController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        User user = auth.currentUser(UUID.fromString(jwt.getSubject()));
        return new MeResponse(user.getPublicId().toString(), user.getEmail(),
                user.isEmailVerified(), user.getRole().name());
    }
}
