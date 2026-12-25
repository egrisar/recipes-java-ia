package com.egrisar.recettes.referential.persistence;

import java.util.List;
import java.util.Optional;

import com.egrisar.recettes.referential.domain.Unit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UnitRepository extends JpaRepository<Unit, Long> {

    Optional<Unit> findByNormalizedName(String normalizedName);

    List<Unit> findByStatus(com.egrisar.recettes.referential.domain.ReferenceStatus status);

    long countByStatus(com.egrisar.recettes.referential.domain.ReferenceStatus status);

    @Query("""
            select u from Unit u
            where u.active = true
              and (u.status = com.egrisar.recettes.referential.domain.ReferenceStatus.APPROVED
                   or (u.status = com.egrisar.recettes.referential.domain.ReferenceStatus.PENDING
                       and u.createdByUserId = :viewerId))
            order by u.normalizedName
            """)
    List<Unit> visibleTo(@Param("viewerId") Long viewerId);
}
