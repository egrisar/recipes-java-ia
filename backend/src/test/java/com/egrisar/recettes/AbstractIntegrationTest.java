package com.egrisar.recettes;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base commune des tests d'intégration : un PostgreSQL éphémère partagé par la JVM de test.
 * Nécessite un moteur Docker en fonctionnement.
 */
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> "secret-de-test-au-moins-trente-deux-caracteres");
        // Les tests partagent une même adresse IP et créent beaucoup de comptes : limite relevée.
        registry.add("app.auth.register-per-hour", () -> "100000");
    }
}
