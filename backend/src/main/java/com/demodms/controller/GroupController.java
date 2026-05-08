package com.demodms.controller;

import com.demodms.model.UserGroup;
import com.demodms.security.SecurityUtils;
import com.demodms.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
@Tag(name = "Groups", description = "Gruppenverwaltung")
public class GroupController {

    private final GroupService groupService;

    @GetMapping
    @Operation(summary = "Alle Gruppen auflisten")
    public ResponseEntity<List<Map<String, Object>>> list() {
        return ResponseEntity.ok(groupService.getAll().stream().map(this::toMap).toList());
    }

    @PostMapping
    @Operation(summary = "Gruppe erstellen")
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, String> body) {
        UserGroup g = groupService.create(body.get("name"), body.get("description"), SecurityUtils.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(g));
    }

    @PostMapping("/{id}/members")
    @Operation(summary = "Mitglied hinzufügen")
    public ResponseEntity<Void> addMember(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        groupService.addMember(id, UUID.fromString(body.get("userId")), SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/members/{userId}")
    @Operation(summary = "Mitglied entfernen")
    public ResponseEntity<Void> removeMember(@PathVariable UUID id, @PathVariable UUID userId) {
        groupService.removeMember(id, userId, SecurityUtils.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Gruppe löschen")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        groupService.delete(id, SecurityUtils.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> toMap(UserGroup g) {
        return Map.of("id", g.getId(), "name", g.getName(),
            "description", g.getDescription() != null ? g.getDescription() : "", "createdAt", g.getCreatedAt().toString());
    }
}
