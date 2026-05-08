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
class GroupControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String token;

    @BeforeEach
    void setUp() throws Exception {
        String username = "groupctrl_" + UUID.randomUUID().toString().substring(0,8);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RegisterRequest(username, username+"@test.de", "password123"))));
        MvcResult res = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(username, "password123")))).andReturn();
        this.token = "Bearer " + objectMapper.readValue(res.getResponse().getContentAsString(), TokenResponse.class).token();
    }

    @Test
    @DisplayName("Gruppe erstellen über API")
    void createGroup() throws Exception {
        mockMvc.perform(post("/api/groups")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("name", "APIGruppe", "description", "Desc")))
                .header("Authorization", token))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("APIGruppe"));
    }

    @Test
    @DisplayName("Gruppen auflisten")
    void listGroups() throws Exception {
        mockMvc.perform(get("/api/groups").header("Authorization", token))
            .andExpect(status().isOk());
    }
}
