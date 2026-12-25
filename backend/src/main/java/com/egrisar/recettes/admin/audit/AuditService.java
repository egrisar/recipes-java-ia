package com.egrisar.recettes.admin.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Enregistre chaque action d'administration. Appelé dans la transaction de l'action elle-même :
 * l'action et sa trace réussissent ou échouent ensemble.
 */
@Service
public class AuditService {

    private final AuditLogRepository logs;

    public AuditService(AuditLogRepository logs) {
        this.logs = logs;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Long actorUserId, String action, String targetType, String targetId, String details) {
        logs.save(new AuditLog(actorUserId, action, targetType, targetId, details));
    }
}
