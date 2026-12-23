package com.egrisar.recettes.recipe.domain;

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
@Table(name = "recipe_steps")
public class RecipeStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(nullable = false, length = 2000)
    private String instruction;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected RecipeStep() {
    }

    public RecipeStep(Recipe recipe, String instruction, int displayOrder) {
        this.recipe = recipe;
        this.instruction = instruction;
        this.displayOrder = displayOrder;
    }

    public String getInstruction() {
        return instruction;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
