package com.egrisar.recettes.admin.audit;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    java.util.List<AuditLog> findTop20ByOrderByCreatedAtDesc();
}
