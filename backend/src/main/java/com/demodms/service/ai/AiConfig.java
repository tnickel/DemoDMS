package com.demodms.service.ai;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * Konfiguration, die Delegator-Beans für Spring AI bereitstellt.
 * Dies verhindert Startup-Fehler, da der echte API-Key erst beim
 * ersten Aufruf (und nicht beim Booten) geladen wird.
 */
@Configuration
public class AiConfig {

    @Bean
    @Primary
    public ChatModel chatModel(DynamicAiProvider provider) {
        return new ChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                return provider.getChatModel().call(prompt);
            }

            @Override
            public ChatOptions getDefaultOptions() {
                return provider.getChatModel().getDefaultOptions();
            }
        };
    }

    @Bean
    @Primary
    public EmbeddingModel embeddingModel(DynamicAiProvider provider) {
        return new EmbeddingModel() {
            @Override
            public EmbeddingResponse call(EmbeddingRequest request) {
                return provider.getEmbeddingModel().call(request);
            }

            @Override
            public float[] embed(String text) {
                return provider.getEmbeddingModel().embed(text);
            }

            @Override
            public float[] embed(org.springframework.ai.document.Document document) {
                return provider.getEmbeddingModel().embed(document);
            }

            @Override
            public int dimensions() {
                // OpenAI Standard
                return 1536;
            }
        };
    }
}
