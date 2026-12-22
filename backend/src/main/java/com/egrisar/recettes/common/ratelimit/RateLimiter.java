package com.egrisar.recettes.common.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.egrisar.recettes.common.error.ApiException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Limitation de débit à fenêtre fixe, en mémoire.
 * Suffisant pour le développement et une instance unique. Une infrastructure partagée
 * (Redis ou équivalent) sera nécessaire si l'application passe à plusieurs instances.
 */
@Component
public class RateLimiter {

    private record Window(Instant start, int count) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public void consume(String key, int maxAttempts, Duration window) {
        Instant now = Instant.now();
        Window updated = windows.compute(key, (k, current) -> {
            if (current == null || now.isAfter(current.start().plus(window))) {
                return new Window(now, 1);
            }
            return new Window(current.start(), current.count() + 1);
        });
        if (updated.count() > maxAttempts) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Trop de tentatives. Réessayez plus tard.");
        }
    }
}
