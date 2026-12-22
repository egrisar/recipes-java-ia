package com.egrisar.recettes.auth.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import com.egrisar.recettes.auth.config.AuthProperties;
import com.egrisar.recettes.auth.domain.AccountStatus;
import com.egrisar.recettes.auth.domain.EmailVerificationCode;
import com.egrisar.recettes.auth.domain.PasswordResetToken;
import com.egrisar.recettes.auth.domain.RefreshToken;
import com.egrisar.recettes.auth.domain.User;
import com.egrisar.recettes.auth.mail.AuthMailSender;
import com.egrisar.recettes.auth.persistence.EmailVerificationCodeRepository;
import com.egrisar.recettes.auth.persistence.PasswordResetTokenRepository;
import com.egrisar.recettes.auth.persistence.RefreshTokenRepository;
import com.egrisar.recettes.auth.persistence.UserRepository;
import com.egrisar.recettes.common.error.ApiException;
import com.egrisar.recettes.common.ratelimit.RateLimiter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final Duration PASSWORD_RESET_TTL = Duration.ofMinutes(30);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final EmailVerificationCodeRepository codes;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthMailSender mailSender;
    private final JwtService jwtService;
    private final AuthProperties properties;
    private final RateLimiter rateLimiter;
    private final String webBaseUrl;
    private final String dummyPasswordHash;

    public AuthService(UserRepository users,
                       EmailVerificationCodeRepository codes,
                       RefreshTokenRepository refreshTokens,
                       PasswordResetTokenRepository resetTokens,
                       PasswordEncoder passwordEncoder,
                       AuthMailSender mailSender,
                       JwtService jwtService,
                       AuthProperties properties,
                       RateLimiter rateLimiter,
                       @Value("${app.web.base-url}") String webBaseUrl) {
        this.users = users;
        this.codes = codes;
        this.refreshTokens = refreshTokens;
        this.resetTokens = resetTokens;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.jwtService = jwtService;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.webBaseUrl = webBaseUrl;
        // Hash factice : une connexion avec un e-mail inconnu prend le même temps qu'une connexion réelle.
        this.dummyPasswordHash = passwordEncoder.encode(randomToken());
    }

    /**
     * Inscription. La réponse est identique que le compte existe déjà ou non.
     */
    @Transactional
    public void register(String rawEmail, String password) {
        String email = normalizeEmail(rawEmail);
        if (users.findByEmail(email).isPresent()) {
            return;
        }
        User user = users.save(new User(email, passwordEncoder.encode(password)));
        sendNewVerificationCode(user);
    }

    /**
     * Vérification du code. Les échecs sont enregistrés malgré l'exception (noRollbackFor).
     */
    @Transactional(noRollbackFor = ApiException.class)
    public void verifyEmail(String rawEmail, String code) {
        Instant now = Instant.now();
        User user = users.findByEmail(normalizeEmail(rawEmail)).orElseThrow(AuthService::invalidCode);
        EmailVerificationCode stored = codes
                .findFirstByUserIdAndConsumedAtIsNullOrderByCreatedAtDesc(user.getId())
                .orElseThrow(AuthService::invalidCode);

        if (stored.isExpired(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CODE_EXPIRED",
                    "Le code a expiré. Demandez-en un nouveau.");
        }
        if (stored.getAttempts() >= MAX_CODE_ATTEMPTS) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
                    "Trop de tentatives. Demandez un nouveau code.");
        }
        if (!TokenHasher.sha256Hex(code).equals(stored.getCodeHash())) {
            stored.registerFailedAttempt();
            throw invalidCode();
        }
        stored.consume(now);
        user.markEmailVerified(now);
    }

    /**
     * Renvoi du code. Réponse identique que l'e-mail existe ou non.
     */
    @Transactional
    public void resendVerification(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        rateLimiter.consume("resend:" + email, 5, Duration.ofHours(1));
        users.findByEmail(email)
                .filter(user -> !user.isEmailVerified() && user.getStatus() == AccountStatus.ACTIVE)
                .ifPresent(this::sendNewVerificationCode);
    }

    @Transactional
    public TokenPair login(String rawEmail, String password) {
        String email = normalizeEmail(rawEmail);
        rateLimiter.consume("login:" + email, 10, Duration.ofMinutes(15));

        Optional<User> found = users.findByEmail(email);
        if (found.isEmpty()) {
            passwordEncoder.matches(password, dummyPasswordHash);
            throw invalidCredentials();
        }
        User user = found.get();
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw invalidCredentials();
        }
        if (user.getStatus() == AccountStatus.DELETION_PENDING) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_PENDING_DELETION",
                    "Ce compte est en cours de suppression. Vous pouvez le restaurer pendant 30 jours.");
        }
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_UNAVAILABLE", "Ce compte n'est pas disponible.");
        }
        return issueSession(user, UUID.randomUUID());
    }

    /**
     * Annule une suppression en attente, après vérification du mot de passe.
     */
    @Transactional
    public void restoreAccount(String rawEmail, String password) {
        String email = normalizeEmail(rawEmail);
        rateLimiter.consume("restore:" + email, 10, Duration.ofMinutes(15));
        User user = users.findByEmail(email).orElseThrow(AuthService::invalidCredentials);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw invalidCredentials();
        }
        if (user.getStatus() != AccountStatus.DELETION_PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_NOT_PENDING_DELETION",
                    "Ce compte n'est pas en cours de suppression.");
        }
        user.cancelDeletion();
    }

    /**
     * Rotation du refresh token. Si un token déjà révoqué est présenté, toute la session est révoquée.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public TokenPair refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw invalidRefresh();
        }
        Instant now = Instant.now();
        RefreshToken stored = refreshTokens.findByTokenHash(TokenHasher.sha256Hex(rawRefreshToken))
                .orElseThrow(AuthService::invalidRefresh);

        if (stored.isRevoked()) {
            refreshTokens.revokeFamily(stored.getFamilyId(), now);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED",
                    "Session révoquée : un jeton déjà utilisé a été présenté.");
        }
        if (stored.isExpired(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED", "La session a expiré.");
        }
        User user = users.findById(stored.getUserId()).orElseThrow(AuthService::invalidRefresh);
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw invalidRefresh();
        }
        stored.revoke(now);
        return issueSession(user, stored.getFamilyId());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHash(TokenHasher.sha256Hex(rawRefreshToken))
                .ifPresent(token -> token.revoke(Instant.now()));
    }

    /**
     * Demande de réinitialisation. Réponse identique que l'e-mail existe ou non.
     */
    @Transactional
    public void requestPasswordReset(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        rateLimiter.consume("forgot:" + email, 5, Duration.ofHours(1));
        users.findByEmail(email)
                .filter(user -> user.getStatus() == AccountStatus.ACTIVE)
                .ifPresent(user -> {
                    String token = randomToken();
                    resetTokens.save(new PasswordResetToken(user.getId(),
                            TokenHasher.sha256Hex(token), Instant.now().plus(PASSWORD_RESET_TTL)));
                    mailSender.sendPasswordReset(user.getEmail(),
                            webBaseUrl + "/reinitialiser-mot-de-passe?token=" + token);
                });
    }

    /**
     * Choix du nouveau mot de passe. Toutes les sessions de l'utilisateur sont révoquées.
     */
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        Instant now = Instant.now();
        PasswordResetToken stored = resetTokens.findByTokenHash(TokenHasher.sha256Hex(rawToken))
                .orElseThrow(AuthService::invalidResetToken);
        if (!stored.isUsable(now)) {
            throw invalidResetToken();
        }
        User user = users.findById(stored.getUserId()).orElseThrow(AuthService::invalidResetToken);
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw invalidResetToken();
        }
        user.changePasswordHash(passwordEncoder.encode(newPassword), now);
        stored.markUsed(now);
        refreshTokens.revokeAllForUser(user.getId(), now);
    }

    @Transactional(readOnly = true)
    public User currentUser(UUID publicId) {
        return users.findByPublicId(publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND",
                        "Utilisateur introuvable."));
    }

    private TokenPair issueSession(User user, UUID familyId) {
        Instant now = Instant.now();
        String refreshToken = randomToken();
        refreshTokens.save(new RefreshToken(user.getId(), familyId,
                TokenHasher.sha256Hex(refreshToken), now.plus(properties.refreshTokenTtl())));
        return new TokenPair(jwtService.createAccessToken(user), refreshToken,
                properties.accessTokenTtl().toSeconds());
    }

    private void sendNewVerificationCode(User user) {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        Instant expiresAt = Instant.now().plus(properties.verificationCodeTtl());
        codes.save(new EmailVerificationCode(user.getId(), TokenHasher.sha256Hex(code), expiresAt));
        mailSender.sendVerificationCode(user.getEmail(), code);
    }

    private static String normalizeEmail(String rawEmail) {
        return rawEmail.trim().toLowerCase(Locale.ROOT);
    }

    static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static ApiException invalidCode() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CODE", "Code de vérification invalide.");
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Identifiants incorrects.");
    }

    private static ApiException invalidRefresh() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session invalide.");
    }

    private static ApiException invalidResetToken() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN",
                "Lien de réinitialisation invalide ou expiré.");
    }
}
