package com.demodms;

import com.demodms.service.ConfigService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("default") // Use real DB if running
public class CheckConfigTest {
    @Autowired
    private ConfigService configService;

    @Test
    void checkKey() {
        String key = configService.getConfig("OPENROUTER_API_KEY", "NOT_FOUND");
        System.out.println("CONFIG_CHECK_KEY: " + (key.equals("NOT_FOUND") ? "MISSING" : "PRESENT_LEN_" + key.length()));
        System.out.println("CONFIG_CHECK_MODEL: " + configService.getConfig("OPENROUTER_MODEL", "DEFAULT"));
    }
}
