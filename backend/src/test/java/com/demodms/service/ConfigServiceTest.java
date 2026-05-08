package com.demodms.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(com.demodms.config.TestVectorStoreConfig.class)
@Transactional
class ConfigServiceTest {

    @Autowired private ConfigService configService;

    @Test
    @DisplayName("Konfiguration lesen mit Default-Wert")
    void getConfigDefault() {
        String value = configService.getConfig("NON_EXISTENT", "default_val");
        assertEquals("default_val", value);
    }

    @Test
    @DisplayName("Konfiguration setzen und lesen")
    void setAndGetConfig() {
        configService.setConfig("TEST_KEY", "test_value");
        String value = configService.getConfig("TEST_KEY", "wrong");
        assertEquals("test_value", value);
    }

    @Test
    @DisplayName("Konfiguration überschreiben")
    void overrideConfig() {
        configService.setConfig("OVERRIDE", "v1");
        configService.setConfig("OVERRIDE", "v2");
        assertEquals("v2", configService.getConfig("OVERRIDE", "v1"));
    }
}
