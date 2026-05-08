package com.demodms.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Zentrale Konfigurationsklasse für App-spezifische Einstellungen.
 */
@Configuration
@ConfigurationProperties(prefix = "app")
@Getter @Setter
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Storage storage = new Storage();

    @Getter @Setter
    public static class Jwt {
        private String secret;
        private long expirationMs = 86400000; // 24h
    }

    @Getter @Setter
    public static class Storage {
        private String path = "./storage";
    }
}
