package com.egrisar.recettes.sync.api;

import java.util.UUID;

import com.egrisar.recettes.sync.api.SyncDtos.Snapshot;
import com.egrisar.recettes.sync.service.SyncService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sync")
public class SyncController {

    private final SyncService sync;

    public SyncController(SyncService sync) {
        this.sync = sync;
    }

    @GetMapping("/snapshot")
    public Snapshot snapshot(@AuthenticationPrincipal Jwt jwt) {
        return sync.snapshot(UUID.fromString(jwt.getSubject()));
    }
}
