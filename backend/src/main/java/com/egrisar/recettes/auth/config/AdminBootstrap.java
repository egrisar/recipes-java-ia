package com.egrisar.recettes.auth.config;

import java.util.Locale;

import com.egrisar.recettes.auth.persistence.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Attribue le rôle ADMIN au compte désigné par ADMIN_BOOTSTRAP_EMAIL, s'il existe.
 * Aucun mot de passe n'est stocké : le compte doit être créé normalement.
 */
@Component
public class AdminBootstrap {

    private final UserRepository users;
    private final String adminEmail;

    public AdminBootstrap(UserRepository users, @Value("${app.admin.bootstrap-email:}") String adminEmail) {
        this.users = users;
        this.adminEmail = adminEmail;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void promote() {
        if (adminEmail == null || adminEmail.isBlank()) {
            return;
        }
        users.findByEmail(adminEmail.trim().toLowerCase(Locale.ROOT))
                .ifPresent(user -> user.grantAdmin());
    }
}
