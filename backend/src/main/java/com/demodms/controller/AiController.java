package com.demodms.controller;

import com.demodms.security.SecurityUtils;
import com.demodms.service.AuditService;
import com.demodms.service.ai.RagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Tag(name = "AI Hub", description = "KI-Funktionen (RAG, Chat) mit Zero-Hallucination-Risk")
public class AiController {

    private final RagService ragService;
    private final AuditService auditService;

    @PostMapping("/query")
    @Operation(summary = "Stellt eine Frage an die KI basierend auf zugreifbaren Dokumenten")
    public ResponseEntity<Map<String, String>> query(@RequestBody Map<String, String> request) {
        String userQuery = request.get("query");
        if (userQuery == null || userQuery.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Query darf nicht leer sein."));
        }

        UUID userId = SecurityUtils.getCurrentUserId();
        
        // Audit Log für Compliance
        auditService.log(userId, "AI_QUERY", "SYSTEM", null, Map.of("query", userQuery), null);

        // RAG Query
        String answer = ragService.query(userQuery, userId);

        return ResponseEntity.ok(Map.of(
            "query", userQuery,
            "answer", answer
        ));
    }
}
