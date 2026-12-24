package com.egrisar.recettes.account.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.account.api.AccountDtos.CountryResponse;
import com.egrisar.recettes.account.api.AccountDtos.ProfileResponse;
import com.egrisar.recettes.account.domain.Country;
import com.egrisar.recettes.account.domain.UserProfile;
import com.egrisar.recettes.account.persistence.CountryRepository;
import com.egrisar.recettes.account.persistence.UserProfileRepository;
import com.egrisar.recettes.community.persistence.FavoriteRepository;
import com.egrisar.recettes.auth.domain.AccountStatus;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.persistence.EmailVerificationCodeRepository;
import com.egrisar.recettes.auth.persistence.PasswordResetTokenRepository;
import com.egrisar.recettes.auth.persistence.RefreshTokenRepository;
import com.egrisar.recettes.auth.persistence.UserRepository;
import com.egrisar.recettes.common.error.ApiException;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    static final Duration DELETION_DELAY = Duration.ofDays(30);

    private final UserRepository users;
    private final UserProfileRepository profiles;
    private final CountryRepository countries;
    private final EmailVerificationCodeRepository codes;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final FavoriteRepository favorites;

    public AccountService(FavoriteRepository favorites, UserRepository users,
                          UserProfileRepository profiles,
                          CountryRepository countries,
                          EmailVerificationCodeRepository codes,
                          RefreshTokenRepository refreshTokens,
                          PasswordResetTokenRepository resetTokens,
                          PasswordEncoder passwordEncoder) {
        this.users = users;
        this.profiles = profiles;
        this.countries = countries;
        this.codes = codes;
        this.refreshTokens = refreshTokens;
        this.resetTokens = resetTokens;
        this.passwordEncoder = passwordEncoder;
        this.favorites = favorites;
    }

    /**
     * Crée ou met à jour le profil public. Réservé aux comptes dont l'e-mail est vérifié.
     */
    @Transactional
    public ProfileResponse updateProfile(UUID publicId, String pseudo, String biography, String countryCode) {
        User user = findByPublicId(publicId);
        if (!user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Vérifiez votre adresse e-mail pour modifier votre profil.");
        }
        if (profiles.existsByPseudoIgnoreCaseAndUserIdNot(pseudo, user.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "PSEUDO_TAKEN", "Ce pseudo est déjà utilisé.");
        }
        Long countryId = countryCode == null ? null : activeCountry(countryCode).getId();
        UserProfile profile = profiles.findById(user.getId())
                .map(existing -> {
                    existing.update(pseudo, biography, countryId);
                    return existing;
                })
                .orElseGet(() -> new UserProfile(user.getId(), pseudo, biography, countryId));
        profiles.save(profile);
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public ProfileResponse publicProfile(String pseudo) {
        return profiles.findByPseudoIgnoreCase(pseudo)
                .map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Profil introuvable."));
    }

    @Transactional(readOnly = true)
    public List<CountryResponse> activeCountries() {
        return countries.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> new CountryResponse(c.getCode(), c.getName()))
                .toList();
    }

    /** Profil de l'utilisateur, pour les opérations sur sa photo. Exige un profil existant. */
    @Transactional(readOnly = true)
    public UserProfile ownProfile(UUID publicId) {
        User user = findByPublicId(publicId);
        return profiles.findById(user.getId()).orElseThrow(() -> new ApiException(
                HttpStatus.CONFLICT, "PROFILE_REQUIRED", "Créez d'abord votre profil (pseudo) pour ajouter une photo."));
    }

    @Transactional
    public void requestDeletion(UUID publicId, String password) {
        Instant now = Instant.now();
        User user = findByPublicId(publicId);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Mot de passe incorrect.");
        }
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_NOT_ACTIVE", "Ce compte ne peut pas être supprimé.");
        }
        user.requestDeletion(now.plus(DELETION_DELAY));
        refreshTokens.revokeAllForUser(user.getId(), now);
    }

    /**
     * Anonymise les comptes dont le délai de suppression est échu. Retourne le nombre de comptes traités.
     */
    @Transactional
    public int purgeDueAccounts(Instant now) {
        List<User> due = users.findByStatusAndDeletionScheduledForBefore(AccountStatus.DELETION_PENDING, now);
        for (User user : due) {
            Long id = user.getId();
            profiles.deleteByUserId(id);
            codes.deleteByUserId(id);
            refreshTokens.deleteByUserId(id);
            resetTokens.deleteByUserId(id);
            favorites.deleteByUserId(id);
            user.anonymize(now);
        }
        return due.size();
    }

    private Country activeCountry(String code) {
        return countries.findByCodeAndActiveTrue(code).orElseThrow(() -> new ApiException(
                HttpStatus.BAD_REQUEST, "COUNTRY_UNAVAILABLE", "Pays inconnu."));
    }

    private ProfileResponse toResponse(UserProfile profile) {
        Optional<Country> country = profile.getCountryId() == null
                ? Optional.empty()
                : countries.findById(profile.getCountryId());
        return new ProfileResponse(profile.getPseudo(), profile.getBiography(),
                country.map(Country::getCode).orElse(null), country.map(Country::getName).orElse(null),
                profile.getPhotoKey() != null);
    }

    private User findByPublicId(UUID publicId) {
        return users.findByPublicId(publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND",
                        "Utilisateur introuvable."));
    }
}
