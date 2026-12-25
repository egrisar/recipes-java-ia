package com.egrisar.recettes.referential.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "units")
public class Unit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(name = "normalized_name", nullable = false, unique = true, length = 60)
    private String normalizedName;

    @Column(length = 20)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReferenceStatus status;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_by_user_id")
    private Long createdByUserId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Unit() {
    }

    public Unit(String name, String symbol, String normalizedName, ReferenceStatus status, Long createdByUserId) {
        this.name = name;
        this.symbol = symbol;
        this.normalizedName = normalizedName;
        this.status = status;
        this.active = true;
        this.createdByUserId = createdByUserId;
        this.createdAt = Instant.now();
    }

    /** Validation ou refus par un administrateur. */
    public void changeStatus(ReferenceStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getNormalizedName() {
        return normalizedName;
    }

    public ReferenceStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return active;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }
}
