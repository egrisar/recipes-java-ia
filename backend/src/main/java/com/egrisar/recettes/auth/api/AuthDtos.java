package com.egrisar.recettes.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Objets échangés par les endpoints d'authentification.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public enum ClientType {
        WEB,
        MOBILE
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 128) String password) {
    }

    public record VerifyEmailRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = "\\d{6}") String code) {
    }

    public record ResendVerificationRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password,
            ClientType client) {
    }

    public record RefreshRequest(String refreshToken) {
    }

    public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Size(max = 200) String token,
            @NotBlank @Size(min = 12, max = 128) String newPassword) {
    }

    public record RestoreAccountRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password) {
    }

    /**
     * Pour le Web, le refresh token n'est jamais renvoyé dans le corps : il est dans un cookie HttpOnly.
     */
    public record AuthResponse(String accessToken, String refreshToken, long expiresInSeconds) {
    }

    public record MeResponse(String id, String email, boolean emailVerified, String role) {
    }
}
