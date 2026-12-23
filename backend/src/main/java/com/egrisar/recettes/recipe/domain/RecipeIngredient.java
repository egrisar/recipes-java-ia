package com.egrisar.recettes.recipe.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "recipe_ingredients")
public class RecipeIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(name = "ingredient_id", nullable = false)
    private Long ingredientId;

    @Column(precision = 10, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_id")
    private Long unitId;

    @Column(length = 200)
    private String note;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected RecipeIngredient() {
    }

    public RecipeIngredient(Recipe recipe, Long ingredientId, BigDecimal quantity, Long unitId,
                            String note, int displayOrder) {
        this.recipe = recipe;
        this.ingredientId = ingredientId;
        this.quantity = quantity;
        this.unitId = unitId;
        this.note = note;
        this.displayOrder = displayOrder;
    }

    public Long getIngredientId() {
        return ingredientId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public Long getUnitId() {
        return unitId;
    }

    public String getNote() {
        return note;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
