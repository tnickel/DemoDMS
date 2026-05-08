package com.demodms.service;

import com.demodms.util.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests für AuthService – Registrierung, Login, Token-Validierung.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class AuthServiceTest {

    @Autowired private AuthService authService;

    @Test
    @DisplayName("Registrierung erstellt User und gibt ihn zurück")
    void registerSuccess() {
        var user = authService.register("authtest", "auth@test.de", "password123");
        assertNotNull(user.getId());
        assertEquals("authtest", user.getUsername());
        assertTrue(user.getIsActive());
    }

    @Test
    @DisplayName("Doppelter Username wird abgelehnt")
    void duplicateUsername() {
        authService.register("duplicate", "dup1@test.de", "pass123");
        assertThrows(ApiException.class, () ->
            authService.register("duplicate", "dup2@test.de", "pass123"));
    }

    @Test
    @DisplayName("Doppelte Email wird abgelehnt")
    void duplicateEmail() {
        authService.register("user1", "same@test.de", "pass123");
        assertThrows(ApiException.class, () ->
            authService.register("user2", "same@test.de", "pass123"));
    }

    @Test
    @DisplayName("Login gibt gültiges JWT zurück")
    void loginSuccess() {
        authService.register("logintest", "login@test.de", "mypassword");
        String token = authService.login("logintest", "mypassword");

        assertNotNull(token);
        assertTrue(token.contains(".")); // JWT hat 3 Teile mit Punkten
    }

    @Test
    @DisplayName("Login mit falschem Passwort wird abgelehnt")
    void loginWrongPassword() {
        authService.register("wrongpw", "wrong@test.de", "correct");
        assertThrows(ApiException.class, () ->
            authService.login("wrongpw", "incorrect"));
    }

    @Test
    @DisplayName("Token-Validierung gibt korrekte User-ID zurück")
    void validateToken() {
        var user = authService.register("tokentest", "token@test.de", "pass");
        String token = authService.login("tokentest", "pass");

        var userId = authService.validateToken(token);
        assertEquals(user.getId(), userId);
    }

    @Test
    @DisplayName("Ungültiges Token wird abgelehnt")
    void invalidToken() {
        assertThrows(ApiException.class, () ->
            authService.validateToken("invalid.token.here"));
    }
}
