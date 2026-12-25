package com.egrisar.recettes.referential.persistence;

import java.util.List;
import java.util.Optional;

import com.egrisar.recettes.referential.domain.Ingredient;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    Optional<Ingredient> findByNormalizedName(String normalizedName);

    List<Ingredient> findByStatus(com.egrisar.recettes.referential.domain.ReferenceStatus status);

    long countByStatus(com.egrisar.recettes.referential.domain.ReferenceStatus status);

    /** Ingrédients approuvés, plus les ingrédients en attente créés par le demandeur. */
    @Query("""
            select i from Ingredient i
            where i.active = true
              and (i.status = com.egrisar.recettes.referential.domain.ReferenceStatus.APPROVED
                   or (i.status = com.egrisar.recettes.referential.domain.ReferenceStatus.PENDING
                       and i.createdByUserId = :viewerId))
              and i.normalizedName like :pattern
            order by i.normalizedName
            """)
    List<Ingredient> search(@Param("viewerId") Long viewerId, @Param("pattern") String pattern, Pageable pageable);
}
