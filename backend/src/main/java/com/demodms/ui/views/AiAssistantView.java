package com.demodms.ui.views;

import com.demodms.service.ConfigService;
import com.demodms.service.ai.RagService;
import com.demodms.security.SecurityUtils;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.Button;
import com.demodms.ui.widgets.TextInput;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class AiAssistantView extends Widget {

    private final ThymeleafRenderer renderer;
    private final ConfigService configService;
    private final RagService ragService;

    private final TextInput apiKeyInput;
    private final TextInput modelInput;
    private final Button saveConfigBtn;
    
    private final TextInput chatInput;
    private final Button sendChatBtn;
    
    private String statusMessage = null;
    private boolean isError = false;
    
    private final List<Map<String, String>> chatHistory = new ArrayList<>();

    public AiAssistantView(String id, ThymeleafRenderer renderer, ConfigService configService, RagService ragService) {
        super(id);
        this.renderer = renderer;
        this.configService = configService;
        this.ragService = ragService;

        // Config Section
        String currentKey = configService.getConfig("OPENROUTER_API_KEY", "");
        String maskedKey = currentKey.isEmpty() ? "" : currentKey.substring(0, Math.min(6, currentKey.length())) + "...";
        
        apiKeyInput = new TextInput(id + "-apikey", renderer);
        apiKeyInput.setLabel("OpenRouter API Key");
        apiKeyInput.setPlaceholder("sk-or-v1-...");
        apiKeyInput.setValue(maskedKey);
        
        modelInput = new TextInput(id + "-model", renderer);
        modelInput.setLabel("Modell");
        modelInput.setPlaceholder("google/gemini-2.0-flash-lite:preview");
        modelInput.setValue(configService.getConfig("OPENROUTER_MODEL", "google/gemini-2.0-flash-lite:preview"));
        
        saveConfigBtn = new Button(id + "-save-config", renderer, "Konfiguration speichern");
        saveConfigBtn.setCssClass("btn-primary btn-sm mb-4");
        saveConfigBtn.setFormId(id + "-config-form");
        saveConfigBtn.setOnClickPayloadListener(this::saveConfigPayload);

        // Chat Section
        chatInput = new TextInput(id + "-chat-input", renderer);
        chatInput.setPlaceholder("Stelle eine Frage zu deinen Dokumenten...");
        sendChatBtn = new Button(id + "-chat-send", renderer, "Fragen");
        sendChatBtn.setIcon("bi bi-send");
        sendChatBtn.setOnClickListener(this::sendChat);
    }

    @Override
    public void setUiSession(com.demodms.ui.engine.UiSession uiSession) {
        super.setUiSession(uiSession);
        uiSession.registerWidget(apiKeyInput);
        uiSession.registerWidget(modelInput);
        uiSession.registerWidget(saveConfigBtn);
        uiSession.registerWidget(chatInput);
        uiSession.registerWidget(sendChatBtn);
    }

    private void saveConfigPayload(Map<String, Object> payload) {
        statusMessage = null;
        isError = false;
        
        Map<String, String> formData = (Map<String, String>) payload.get("formData");
        if (formData == null) {
            log.warn("Keine Form-Daten empfangen!");
            return;
        }
        
        String newKey = formData.get(apiKeyInput.getId() + "-field");
        String newModel = formData.get(modelInput.getId() + "-field");
        
        if (newModel != null && !newModel.isBlank()) {
            configService.setConfig("OPENROUTER_MODEL", newModel);
            modelInput.setValue(newModel);
        }
        
        if (newKey != null && !newKey.isBlank() && !newKey.contains("...")) {
            if (newKey.length() < 10) {
                isError = true;
                statusMessage = "API-Key ist zu kurz!";
            } else {
                configService.setConfig("OPENROUTER_API_KEY", newKey);
                apiKeyInput.setValue(newKey.substring(0, Math.min(6, newKey.length())) + "...");
                statusMessage = "Erfolgreich gespeichert!";
            }
        } else if (newKey != null && newKey.contains("...")) {
            statusMessage = "Modell gespeichert (Key blieb unverändert).";
        }
        
        log.info("KI-Konfiguration über Form-Payload aktualisiert");
        markDirty();
    }

    private void sendChat() {
        String query = chatInput.getValue();
        if (query == null || query.isBlank()) return;
        
        chatHistory.add(Map.of("role", "user", "text", query));
        chatInput.setValue("");
        chatInput.markDirty();
        markDirty();
        
        // UI Update sofort pushen für "Lade..." Gefühl
        getUiSession().pushUpdates();
        
        try {
            String answer = ragService.query(query, getUiSession().getUserId());
            chatHistory.add(Map.of("role", "bot", "text", answer));
        } catch (Exception e) {
            log.error("Fehler bei RAG Query", e);
            chatHistory.add(Map.of("role", "bot", "text", "Fehler: " + e.getMessage()));
        }
        markDirty();
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("apiKeyInputHtml", apiKeyInput.render());
        vars.put("modelInputHtml", modelInput.render());
        vars.put("saveConfigBtnHtml", saveConfigBtn.render());
        vars.put("chatInputHtml", chatInput.render());
        vars.put("sendChatBtnHtml", sendChatBtn.render());
        vars.put("chatHistory", chatHistory);
        
        vars.put("statusMessage", statusMessage);
        vars.put("isError", isError);
        vars.put("configFormId", getId() + "-config-form");
        
        return renderer.renderFragment("widgets", "aiAssistantView", vars);
    }
}
