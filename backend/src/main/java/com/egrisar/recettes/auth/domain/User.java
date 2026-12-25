package com.egrisar.recettes.auth.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccountStatus status;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deletion_scheduled_for")
    private Instant deletionScheduledFor;

    protected User() {
    }

    public User(String email, String passwordHash) {
        Instant now = Instant.now();
        this.publicId = UUID.randomUUID();
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = Role.USER;
        this.status = AccountStatus.ACTIVE;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void markEmailVerified(Instant now) {
        this.emailVerifiedAt = now;
        this.updatedAt = now;
    }

    public void changePasswordHash(String passwordHash, Instant now) {
        this.passwordHash = passwordHash;
        this.updatedAt = now;
    }

    /** Suppression différée : le compte est inaccessible jusqu'à la purge ou la restauration. */
    public void requestDeletion(Instant scheduledFor) {
        this.status = AccountStatus.DELETION_PENDING;
        this.deletionScheduledFor = scheduledFor;
        this.updatedAt = Instant.now();
    }

    /** Suspension par l'administrateur : connexion et renouvellement refusés. */
    public void disable() {
        this.status = AccountStatus.DISABLED;
        this.updatedAt = Instant.now();
    }

    /** Réactivation par l'administrateur (depuis une suspension). */
    public void enable() {
        this.status = AccountStatus.ACTIVE;
        this.deletionScheduledFor = null;
        this.updatedAt = Instant.now();
    }

    public void cancelDeletion() {
        this.status = AccountStatus.ACTIVE;
        this.deletionScheduledFor = null;
        this.updatedAt = Instant.now();
    }

    /** Anonymisation définitive : plus aucune donnée identifiante ne subsiste. */
    public void anonymize(Instant now) {
        this.email = "supprime-" + publicId + "@invalid";
        this.passwordHash = "!";
        this.role = Role.USER;
        this.status = AccountStatus.DELETED;
        this.deletionScheduledFor = null;
        this.deletedAt = now;
        this.updatedAt = now;
    }

    public void grantAdmin() {
        this.role = Role.ADMIN;
        this.updatedAt = Instant.now();
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public Instant getEmailVerifiedAt() {
        return emailVerifiedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDeletionScheduledFor() {
        return deletionScheduledFor;
    }
}
