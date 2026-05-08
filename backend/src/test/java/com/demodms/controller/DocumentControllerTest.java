package com.demodms.controller;

import com.demodms.dto.LoginRequest;
import com.demodms.dto.RegisterRequest;
import com.demodms.dto.TokenResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
class DocumentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        // User registrieren und einloggen für Token
        String username = "docuser_" + UUID.randomUUID().toString().substring(0,8);
        RegisterRequest reg = new RegisterRequest(username, username + "@test.de", "password123");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)));

        LoginRequest login = new LoginRequest(username, "password123");
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
            .andReturn();
        
        TokenResponse res = objectMapper.readValue(result.getResponse().getContentAsString(), TokenResponse.class);
        this.token = "Bearer " + res.token();
    }

    @Test
    @DisplayName("Dokument hochladen - Erfolg")
    void uploadDocument() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", 
            MediaType.APPLICATION_PDF_VALUE, "PDF Content".getBytes());

        mockMvc.perform(multipart("/api/documents")
                .file(file)
                .param("title", "Test PDF")
                .param("description", "Meine Beschreibung")
                .header("Authorization", token))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Test PDF"));
    }

    @Test
    @DisplayName("Dokumentliste abrufen")
    void listDocuments() throws Exception {
        mockMvc.perform(get("/api/documents")
                .header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("Dokument sperren (GoBD)")
    void lockDocument() throws Exception {
        // Erst eins hochladen
        MockMultipartFile file = new MockMultipartFile("file", "lock.txt", "text/plain", "content".getBytes());
        MvcResult res = mockMvc.perform(multipart("/api/documents")
                .file(file).param("title", "ToLock").header("Authorization", token))
            .andExpect(status().isCreated())
            .andReturn();
        
        String body = res.getResponse().getContentAsString();
        String id = objectMapper.readTree(body).get("id").asText();

        mockMvc.perform(patch("/api/documents/" + id + "/lock")
                .header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.revisionSafe").value(true));
    }

    @Test
    @DisplayName("Löschen eines gesperrten Dokuments wird abgelehnt")
    void deleteLockedDocumentFails() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "safe.txt", "text/plain", "content".getBytes());
        MvcResult res = mockMvc.perform(multipart("/api/documents")
                .file(file).param("title", "LockedDoc").header("Authorization", token))
            .andReturn();
        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(patch("/api/documents/" + id + "/lock").header("Authorization", token));

        mockMvc.perform(delete("/api/documents/" + id)
                .header("Authorization", token))
            .andExpect(status().isForbidden());
    }
}
