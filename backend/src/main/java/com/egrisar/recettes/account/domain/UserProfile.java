package com.egrisar.recettes.account.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Profil public. Son identifiant est celui de l'utilisateur (relation 1-1).
 */
@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 30)
    private String pseudo;

    @Column(length = 500)
    private String biography;

    @Column(name = "country_id")
    private Long countryId;

    @Column(name = "photo_key")
    private String photoKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserProfile() {
    }

    public UserProfile(Long userId, String pseudo, String biography, Long countryId) {
        Instant now = Instant.now();
        this.userId = userId;
        this.pseudo = pseudo;
        this.biography = biography;
        this.countryId = countryId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(String pseudo, String biography, Long countryId) {
        this.pseudo = pseudo;
        this.biography = biography;
        this.countryId = countryId;
        this.updatedAt = Instant.now();
    }

    public void changePhoto(String photoKey) {
        this.photoKey = photoKey;
        this.updatedAt = Instant.now();
    }

    public Long getCountryId() {
        return countryId;
    }

    public String getPhotoKey() {
        return photoKey;
    }

    public Long getUserId() {
        return userId;
    }

    public String getPseudo() {
        return pseudo;
    }

    public String getBiography() {
        return biography;
    }
}
