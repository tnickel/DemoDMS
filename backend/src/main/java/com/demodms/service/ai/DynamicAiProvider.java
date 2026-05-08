package com.demodms.service.ai;

import com.demodms.service.ConfigService;
import com.demodms.util.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Erstellt und cached ChatModels/EmbeddingModels basierend auf der DB-Config.
 * So kann der API-Key zur Laufzeit über das UI geändert werden, ohne Neustart.
 */
@Service
@RequiredArgsConstructor
public class DynamicAiProvider {

    private final ConfigService configService;
    private final Map<String, ChatModel> chatModelCache = new ConcurrentHashMap<>();
    private final Map<String, EmbeddingModel> embeddingModelCache = new ConcurrentHashMap<>();

    private static final String DEFAULT_BASE_URL = "https://openrouter.ai/api";

    public ChatModel getChatModel() {
        String apiKey = configService.getConfig("OPENROUTER_API_KEY", "");
        if (apiKey.isEmpty()) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "OPENROUTER_API_KEY_MISSING", "Der OpenRouter API-Key wurde noch nicht konfiguriert. Bitte in den Einstellungen hinterlegen.");
        }
        String model = configService.getConfig("OPENROUTER_MODEL", "google/gemini-2.0-flash-lite:preview");

        String cacheKey = apiKey + "|" + model;
        return chatModelCache.computeIfAbsent(cacheKey, k -> {
            OpenAiApi api = new OpenAiApi(DEFAULT_BASE_URL, apiKey);
            return new OpenAiChatModel(api, OpenAiChatOptions.builder()
                .withModel(model)
                .withTemperature(0.3)
                .build());
        });
    }

    public EmbeddingModel getEmbeddingModel() {
        String apiKey = configService.getConfig("OPENROUTER_API_KEY", "");
        if (apiKey.isEmpty()) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "OPENROUTER_API_KEY_MISSING", "Der OpenRouter API-Key wurde noch nicht konfiguriert.");
        }
        // Wir verwenden text-embedding-3-small (über OpenRouter zu OpenAI) als Standard für Vektoren
        // OpenRouter leitet dies an OpenAI weiter, wenn der Key Guthaben hat.
        String cacheKey = apiKey + "|embedding";
        return embeddingModelCache.computeIfAbsent(cacheKey, k -> {
            OpenAiApi api = new OpenAiApi(DEFAULT_BASE_URL, apiKey);
            return new OpenAiEmbeddingModel(api, MetadataMode.EMBED, OpenAiEmbeddingOptions.builder()
                .withModel("text-embedding-3-small")
                .build());
        });
    }
}
