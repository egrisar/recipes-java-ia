package com.egrisar.recettes.account.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Objets échangés par les endpoints de profil et de suppression de compte.
 */
public final class AccountDtos {

    private AccountDtos() {
    }

    public record ProfileRequest(
            @NotBlank @Pattern(regexp = "[\\p{L}\\p{N}_.\\-]{3,30}") String pseudo,
            @Size(max = 500) String biography) {
    }

    public record ProfileResponse(String pseudo, String biography) {
    }

    public record DeleteAccountRequest(@NotBlank @Size(max = 128) String password) {
    }
}
