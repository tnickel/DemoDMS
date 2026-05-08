package com.demodms.controller;

import com.demodms.dto.*;
import com.demodms.model.User;
import com.demodms.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Authentifizierung")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Neuen Benutzer registrieren")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest req) {
        User user = authService.register(req.username(), req.email(), req.password());
        return ResponseEntity.ok(Map.of(
            "id", user.getId(), "username", user.getUsername(), "email", user.getEmail()));
    }

    @PostMapping("/login")
    @Operation(summary = "Anmelden und JWT erhalten")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        String token = authService.login(req.username(), req.password());
        return ResponseEntity.ok(new TokenResponse(token, Map.of("username", req.username())));
    }
}
