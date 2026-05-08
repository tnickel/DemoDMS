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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
class FolderControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        String username = "folderuser_" + UUID.randomUUID().toString().substring(0,8);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(username, username+"@test.de", "password123"))));
        MvcResult res = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(username, "password123")))).andReturn();
        this.token = "Bearer " + objectMapper.readValue(res.getResponse().getContentAsString(), TokenResponse.class).token();
    }

    @Test
    @DisplayName("Root-Ordner erstellen")
    void createRootFolder() throws Exception {
        mockMvc.perform(post("/api/folders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "Neuer Ordner")))
                .header("Authorization", token))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Neuer Ordner"));
    }

    @Test
    @DisplayName("Unterordner erstellen")
    void createSubFolder() throws Exception {
        MvcResult rootRes = mockMvc.perform(post("/api/folders").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Root\"}"))
            .andExpect(status().isCreated())
            .andReturn();
        String rootId = objectMapper.readTree(rootRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/folders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "Sub", "parentId", rootId)))
                .header("Authorization", token))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Sub"));
    }

    @Test
    @DisplayName("Ordnerliste abrufen")
    void listFolders() throws Exception {
        mockMvc.perform(get("/api/folders").header("Authorization", token))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Ordner umbenennen")
    void renameFolder() throws Exception {
        MvcResult res = mockMvc.perform(post("/api/folders").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Old\"}"))
            .andExpect(status().isCreated())
            .andReturn();
        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(put("/api/folders/" + id).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"New\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("New"));
    }
}
