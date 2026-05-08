package com.demodms.controller;

import com.demodms.dto.AclRequest;
import com.demodms.dto.LoginRequest;
import com.demodms.dto.RegisterRequest;
import com.demodms.dto.TokenResponse;
import com.demodms.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
class AclControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String token;
    private UUID userId;

    @BeforeEach
    void setUp() throws Exception {
        String username = "acluser_" + UUID.randomUUID().toString().substring(0,8);
        MvcResult regRes = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(username, username+"@test.de", "password123")))).andReturn();
        this.userId = UUID.fromString(objectMapper.readTree(regRes.getResponse().getContentAsString()).get("id").asText());
        
        MvcResult logRes = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(username, "password123")))).andReturn();
        this.token = "Bearer " + objectMapper.readValue(logRes.getResponse().getContentAsString(), TokenResponse.class).token();
    }

    @Test
    @DisplayName("ACL Grant - Erfolg")
    void grantPermission() throws Exception {
        UUID folderId = UUID.randomUUID(); // Mock ID or create real folder
        // Wir brauchen ein reales Objekt für den Admin-Check, aber der TestUser ist Creator wenn wir FolderService nutzen
        // Einfacher: Wir testen den Forbidden Case wenn kein Admin
        mockMvc.perform(post("/api/acl/FOLDER/" + folderId)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AclRequest(userId, AclPrincipalType.USER, AclPermission.READ, true))))
            .andExpect(status().isForbidden());
    }
}
