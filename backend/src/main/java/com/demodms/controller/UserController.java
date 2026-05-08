package com.demodms.controller;

import com.demodms.model.User;
import com.demodms.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Benutzerverwaltung")
public class UserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Alle Benutzer auflisten")
    public ResponseEntity<List<Map<String, Object>>> list() {
        return ResponseEntity.ok(userService.getAll().stream().map(this::toMap).toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Benutzer-Details")
    public ResponseEntity<Map<String, Object>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(toMap(userService.getById(id)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Benutzer deaktivieren")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        userService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> toMap(User u) {
        return Map.of("id", u.getId(), "username", u.getUsername(),
            "email", u.getEmail(), "active", u.getIsActive(), "createdAt", u.getCreatedAt().toString());
    }
}
