package com.egrisar.recettes.recipe.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.egrisar.recettes.common.text.TextNormalizer;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "recipes")
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "search_name", nullable = false, length = 150)
    private String searchName;

    @Column(length = 2000)
    private String description;

    @Column(name = "photo_key")
    private String photoKey;

    @Column(nullable = false)
    private boolean preferred;

    @Column(name = "preparation_minutes")
    private Integer preparationMinutes;

    @Column(name = "cooking_minutes")
    private Integer cookingMinutes;

    @Column(name = "resting_minutes")
    private Integer restingMinutes;

    @Column(nullable = false)
    private int servings;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Difficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Visibility visibility;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "recipe_categories", joinColumns = @JoinColumn(name = "recipe_id"))
    @Column(name = "category_id", nullable = false)
    private Set<Long> categoryIds = new HashSet<>();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<RecipeIngredient> ingredients = new ArrayList<>();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<RecipeStep> steps = new ArrayList<>();

    protected Recipe() {
    }

    public Recipe(UUID publicId, Long ownerUserId) {
        Instant now = Instant.now();
        this.publicId = publicId;
        this.ownerUserId = ownerUserId;
        this.visibility = Visibility.PRIVATE;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Remplace tout le contenu de la recette (les collections orphelines sont supprimées). */
    public void replaceContent(String name, String description, Integer preparationMinutes,
                               Integer cookingMinutes, Integer restingMinutes, int servings,
                               Difficulty difficulty, Set<Long> categories,
                               List<RecipeIngredient> lines, List<RecipeStep> stepList) {
        this.name = name;
        this.searchName = TextNormalizer.normalize(name);
        this.description = description;
        this.preparationMinutes = preparationMinutes;
        this.cookingMinutes = cookingMinutes;
        this.restingMinutes = restingMinutes;
        this.servings = servings;
        this.difficulty = difficulty;
        this.categoryIds.clear();
        this.categoryIds.addAll(categories);
        this.ingredients.clear();
        this.ingredients.addAll(lines);
        this.steps.clear();
        this.steps.addAll(stepList);
        this.updatedAt = Instant.now();
    }

    /** Publication : PRIVATE, UNLISTED (lien, membres vérifiés) ou PUBLIC. */
    public void changeVisibility(Visibility visibility) {
        this.visibility = visibility;
        this.updatedAt = Instant.now();
    }

    public void changePreferred(boolean preferred) {
        this.preferred = preferred;
        this.updatedAt = Instant.now();
    }

    public boolean isPreferred() {
        return preferred;
    }

    public void changePhoto(String photoKey) {
        this.photoKey = photoKey;
        this.updatedAt = Instant.now();
    }

    public String getPhotoKey() {
        return photoKey;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getOwnerUserId() {
        return ownerUserId;
    }

    public String getName() {
        return name;
    }

    public String getSearchName() {
        return searchName;
    }

    public String getDescription() {
        return description;
    }

    public Integer getPreparationMinutes() {
        return preparationMinutes;
    }

    public Integer getCookingMinutes() {
        return cookingMinutes;
    }

    public Integer getRestingMinutes() {
        return restingMinutes;
    }

    public int getServings() {
        return servings;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Set<Long> getCategoryIds() {
        return categoryIds;
    }

    public List<RecipeIngredient> getIngredients() {
        return ingredients;
    }

    public List<RecipeStep> getSteps() {
        return steps;
    }
}
