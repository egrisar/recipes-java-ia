package com.egrisar.recettes.auth.api;

import java.time.Duration;

import com.egrisar.recettes.auth.api.AuthDtos.AuthResponse;
import com.egrisar.recettes.auth.api.AuthDtos.ClientType;
import com.egrisar.recettes.auth.api.AuthDtos.ForgotPasswordRequest;
import com.egrisar.recettes.auth.api.AuthDtos.LoginRequest;
import com.egrisar.recettes.auth.api.AuthDtos.RefreshRequest;
import com.egrisar.recettes.auth.api.AuthDtos.RegisterRequest;
import com.egrisar.recettes.auth.api.AuthDtos.ResendVerificationRequest;
import com.egrisar.recettes.auth.api.AuthDtos.ResetPasswordRequest;
import com.egrisar.recettes.auth.api.AuthDtos.RestoreAccountRequest;
import com.egrisar.recettes.auth.api.AuthDtos.VerifyEmailRequest;
import com.egrisar.recettes.auth.config.AuthProperties;
import com.egrisar.recettes.auth.service.AuthService;
import com.egrisar.recettes.auth.service.TokenPair;
import com.egrisar.recettes.common.ratelimit.RateLimiter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    static final String REFRESH_COOKIE = "refresh_token";
    private static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthService auth;
    private final AuthProperties properties;
    private final RateLimiter rateLimiter;

    public AuthController(AuthService auth, AuthProperties properties, RateLimiter rateLimiter) {
        this.auth = auth;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        rateLimiter.consume("register:" + http.getRemoteAddr(), properties.registerPerHour(), Duration.ofHours(1));
        auth.register(request.email(), request.password());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        auth.verifyEmail(request.email(), request.code());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        auth.resendVerification(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenPair pair = auth.login(request.email(), request.password());
        return session(pair, request.client() == ClientType.WEB);
    }

    @PostMapping("/restore-account")
    public ResponseEntity<Void> restoreAccount(@Valid @RequestBody RestoreAccountRequest request) {
        auth.restoreAccount(request.email(), request.password());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String cookieToken,
            @RequestBody(required = false) RefreshRequest body) {
        boolean web = cookieToken != null;
        String token = web ? cookieToken : (body == null ? null : body.refreshToken());
        return session(auth.refresh(token), web);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String cookieToken,
            @RequestBody(required = false) RefreshRequest body) {
        String token = cookieToken != null ? cookieToken : (body == null ? null : body.refreshToken());
        auth.logout(token);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
                .build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        auth.requestPasswordReset(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        auth.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthResponse> session(TokenPair pair, boolean web) {
        if (web) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE,
                            refreshCookie(pair.refreshToken(), properties.refreshTokenTtl()).toString())
                    .body(new AuthResponse(pair.accessToken(), null, pair.expiresInSeconds()));
        }
        return ResponseEntity.ok(new AuthResponse(pair.accessToken(), pair.refreshToken(), pair.expiresInSeconds()));
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
