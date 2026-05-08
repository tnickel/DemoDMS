package com.demodms.service;

import com.demodms.model.User;
import com.demodms.util.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class UserServiceTest {

    @Autowired private UserService userService;
    @Autowired private AuthService authService;

    @Test
    @DisplayName("User nach ID abrufen - Erfolg")
    void getUserByIdSuccess() {
        User user = authService.register("findme", "find@test.de", "pass");
        User found = userService.getById(user.getId());
        assertEquals("findme", found.getUsername());
    }

    @Test
    @DisplayName("User nach ID abrufen - Nicht gefunden")
    void getUserByIdNotFound() {
        assertThrows(ApiException.class, () -> userService.getById(UUID.randomUUID()));
    }

    @Test
    @DisplayName("User deaktivieren")
    void deactivateUser() {
        User user = authService.register("deactivate", "deact@test.de", "pass");
        userService.deactivate(user.getId());
        User found = userService.getById(user.getId());
        assertFalse(found.getIsActive());
    }
}
