package com.egrisar.recettes.health;

import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Routes techniques du lot 1 : vérifient que l'API répond et que la validation fonctionne.
 */
@RestController
@RequestMapping("/api/v1")
public class PingController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("message", "pong");
    }

    @PostMapping("/ping")
    public PingResponse echo(@Valid @RequestBody PingRequest request) {
        return new PingResponse(request.message());
    }

    public record PingRequest(@NotBlank @Size(max = 100) String message) {
    }

    public record PingResponse(String message) {
    }
}
