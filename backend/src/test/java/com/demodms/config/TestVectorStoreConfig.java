package com.demodms.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.io.File;

@TestConfiguration
public class TestVectorStoreConfig {

    @Bean
    @Primary
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
        // Nutzt den in-memory SimpleVectorStore für Unit-Tests
        return new SimpleVectorStore(embeddingModel);
    }
}
