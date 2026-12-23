package com.egrisar.recettes.carnet.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Note personnelle : une seule par utilisateur et par recette, invisible pour les autres. */
@Entity
@Table(name = "personal_notes")
public class PersonalNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "recipe_id", nullable = false)
    private Long recipeId;

    @Column(nullable = false, length = 5000)
    private String content;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PersonalNote() {
    }

    public PersonalNote(Long userId, Long recipeId, String content) {
        Instant now = Instant.now();
        this.userId = userId;
        this.recipeId = recipeId;
        this.content = content;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void changeContent(String content) {
        this.content = content;
        this.updatedAt = Instant.now();
    }

    public String getContent() {
        return content;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
