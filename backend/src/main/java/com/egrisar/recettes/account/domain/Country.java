package com.egrisar.recettes.account.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "countries")
public class Country {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2, unique = true, columnDefinition = "char(2)")
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private boolean active;

    protected Country() {
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code.trim();
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
