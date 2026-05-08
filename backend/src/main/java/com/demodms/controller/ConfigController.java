package com.demodms.controller;

import com.demodms.service.ConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
@Tag(name = "Config", description = "System-Konfiguration (z.B. KI-Modelle & API Keys)")
public class ConfigController {

    private final ConfigService configService;

    @GetMapping("/openrouter")
    @Operation(summary = "Aktuelle OpenRouter Einstellungen abrufen (Maskiert)")
    public ResponseEntity<Map<String, String>> getOpenRouterConfig() {
        String key = configService.getConfig("OPENROUTER_API_KEY", "");
        String model = configService.getConfig("OPENROUTER_MODEL", "google/gemini-2.0-flash-lite:preview");

        String maskedKey = key.isEmpty() ? "" : key.substring(0, Math.min(6, key.length())) + "...";

        return ResponseEntity.ok(Map.of(
            "model", model,
            "apiKey", maskedKey,
            "status", key.isEmpty() ? "MISSING_KEY" : "CONFIGURED"
        ));
    }

    @PostMapping("/openrouter")
    @Operation(summary = "OpenRouter Einstellungen speichern")
    // @PreAuthorize("hasRole('ADMIN')") -- Normalerweise würde man das hier absichern
    public ResponseEntity<Void> setOpenRouterConfig(@RequestBody Map<String, String> request) {
        if (request.containsKey("apiKey") && !request.get("apiKey").isEmpty()) {
            configService.setConfig("OPENROUTER_API_KEY", request.get("apiKey"));
        }
        if (request.containsKey("model") && !request.get("model").isEmpty()) {
            configService.setConfig("OPENROUTER_MODEL", request.get("model"));
        }
        return ResponseEntity.ok().build();
    }
}
