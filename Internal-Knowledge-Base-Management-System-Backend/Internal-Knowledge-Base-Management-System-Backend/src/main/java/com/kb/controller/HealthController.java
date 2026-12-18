package com.kb.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Map;

@RestController
@Tag(name = "Health")
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Operation(summary = "API info")
    @GetMapping("/")
    public Map<String, String> root() {
        return Map.of("name", "Internal Knowledge Base API", "status", "running",
                "health", "/api/health", "swagger", "/swagger-ui.html");
    }

    @Operation(summary = "Public health check (database connectivity)")
    @GetMapping("/api/health")
    public ResponseEntity<Map<String, String>> health() {
        try (Connection c = dataSource.getConnection()) {
            if (c.isValid(2)) {
                return ResponseEntity.ok(Map.of("status", "ok", "database", "connected"));
            }
        } catch (Exception ignored) {
            // fall through
        }
        return ResponseEntity.status(503).body(Map.of("status", "error", "database", "disconnected"));
    }
}
