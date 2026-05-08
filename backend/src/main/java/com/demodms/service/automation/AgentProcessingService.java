package com.demodms.service.automation;

import com.demodms.model.HotFolder;
import com.demodms.service.DocumentService;
import com.demodms.service.ai.DocumentParserService;
import com.demodms.service.ai.DynamicAiProvider;
import com.demodms.service.automation.events.HotFolderFileDetectedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.event.EventListener;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AgentProcessingService {

    private final AgentAuditService agentAuditService;
    private final DocumentParserService documentParserService;
    private final DynamicAiProvider aiProvider;
    private final DocumentService documentService;
    private final com.demodms.service.AclService aclService;
    private final ObjectMapper objectMapper;

    @Async
    @EventListener
    @Retryable(
        retryFor = Exception.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 2000, multiplier = 2)
    )
    public void processHotFolderFile(HotFolderFileDetectedEvent event) throws Exception {
        HotFolder hotFolder = event.getHotFolder();
        Path file = event.getFile();
        String agentName = hotFolder.getAgentPipeline();
        long startTime = System.currentTimeMillis();

        agentAuditService.logAction(agentName, "file_detected", hotFolder.getId(), null, 
                file.toString(), null, null, "success", null, 0, hotFolder.getOwnerUserId());

        try {
            // 1. Text extrahieren
            String text = documentParserService.extractText(new FileInputStream(file.toFile()), file.getFileName().toString());
            
            agentAuditService.logAction(agentName, "text_extracted", hotFolder.getId(), null, 
                file.toString(), null, null, "success", null, (int)(System.currentTimeMillis() - startTime), hotFolder.getOwnerUserId());

            // 2. Metadaten via LLM extrahieren
            org.springframework.ai.chat.model.ChatModel chatModel = aiProvider.getChatModel();
            ChatClient chatClient = ChatClient.builder(chatModel).build();
            String prompt = "Extrahiere strukturierte Metadaten aus dem folgenden Dokumententext. " +
                            "Antworte AUSSCHLIESSLICH mit einem JSON-Objekt. " +
                            "Text:\n" + text;
                            
            String jsonResponse = chatClient.prompt().user(prompt).call().content();
            
            // Clean up markdown markers if any (```json ... ```)
            if (jsonResponse.startsWith("```json")) {
                jsonResponse = jsonResponse.substring(7, jsonResponse.length() - 3).trim();
            } else if (jsonResponse.startsWith("```")) {
                jsonResponse = jsonResponse.substring(3, jsonResponse.length() - 3).trim();
            }
            
            Map<String, Object> metadata = objectMapper.readValue(jsonResponse, Map.class);
            
            agentAuditService.logAction(agentName, "metadata_extracted", hotFolder.getId(), null, 
                file.toString(), null, metadata, "success", null, (int)(System.currentTimeMillis() - startTime), hotFolder.getOwnerUserId());

            // 3. Klassifizierung
            UUID targetFolderId = hotFolder.getTargetFolderId();
            if (hotFolder.getRules() != null && hotFolder.getRules().containsKey("rules")) {
                Object rulesObj = hotFolder.getRules().get("rules");
                if (rulesObj instanceof java.util.List) {
                    java.util.List<Map<String, Object>> ruleList = (java.util.List<Map<String, Object>>) rulesObj;
                    for (Map<String, Object> rule : ruleList) {
                        String key = (String) rule.get("metadataKey");
                        String operator = (String) rule.get("operator");
                        String expectedValue = (String) rule.get("value");
                        String targetFolderStr = (String) rule.get("targetFolderId");
                        
                        if (key != null && metadata.containsKey(key)) {
                            String actualValue = String.valueOf(metadata.get(key));
                            boolean matches = false;
                            
                            if ("EQUALS".equalsIgnoreCase(operator) && actualValue.equalsIgnoreCase(expectedValue)) {
                                matches = true;
                            } else if ("CONTAINS".equalsIgnoreCase(operator) && actualValue.toLowerCase().contains(expectedValue.toLowerCase())) {
                                matches = true;
                            }
                            
                            if (matches && targetFolderStr != null && !targetFolderStr.isEmpty()) {
                                targetFolderId = UUID.fromString(targetFolderStr);
                                log.info("Regel hat gegriffen: {} {} {} -> Verschiebe nach {}", key, operator, expectedValue, targetFolderId);
                                break; // Erste zutreffende Regel gewinnt
                            }
                        }
                    }
                }
            }

            // 4. In DMS importieren
            byte[] fileBytes = Files.readAllBytes(file);
            String mimeType = Files.probeContentType(file);
            if (mimeType == null) mimeType = "application/octet-stream";
            
            var document = documentService.create(
                file.getFileName().toString(), 
                "Automatisch durch HotFolder verarbeitet",
                fileBytes,
                mimeType,
                file.getFileName().toString(),
                hotFolder.getOwnerUserId(),
                targetFolderId
            );

            // Explizite Rechte an den Besitzer vergeben (wichtig, falls Target-Folder null ist)
            aclService.grantPermission(document.getId(), com.demodms.model.AclObjectType.DOCUMENT, hotFolder.getOwnerUserId(), com.demodms.model.AclPrincipalType.USER, com.demodms.model.AclPermission.ADMIN);
            aclService.grantPermission(document.getId(), com.demodms.model.AclObjectType.DOCUMENT, hotFolder.getOwnerUserId(), com.demodms.model.AclPrincipalType.USER, com.demodms.model.AclPermission.READ);
            aclService.grantPermission(document.getId(), com.demodms.model.AclObjectType.DOCUMENT, hotFolder.getOwnerUserId(), com.demodms.model.AclPrincipalType.USER, com.demodms.model.AclPermission.WRITE);
            aclService.grantPermission(document.getId(), com.demodms.model.AclObjectType.DOCUMENT, hotFolder.getOwnerUserId(), com.demodms.model.AclPrincipalType.USER, com.demodms.model.AclPermission.DELETE);

            agentAuditService.logAction(agentName, "classified_and_moved", hotFolder.getId(), document.getId(), 
                file.toString(), document.getFilePath(), metadata, "success", null, (int)(System.currentTimeMillis() - startTime), hotFolder.getOwnerUserId());

            // 5. Aufräumen (Datei löschen)
            Files.deleteIfExists(file);

        } catch (Exception e) {
            agentAuditService.logAction(agentName, "error", hotFolder.getId(), null, 
                file.toString(), null, null, "error", e.getMessage(), (int)(System.currentTimeMillis() - startTime), hotFolder.getOwnerUserId());
            throw e; // Rethrow für @Retryable
        }
    }

    /**
     * Fallback, wenn alle Retries fehlschlagen (Dead-Letter)
     */
    @Recover
    public void recover(Exception e, HotFolderFileDetectedEvent event) {
        log.error("Dead-Letter: Verarbeitung von Datei {} fehlgeschlagen nach Retries.", event.getFile(), e);
        agentAuditService.logAction(event.getHotFolder().getAgentPipeline(), "dead_letter", event.getHotFolder().getId(), null, 
                event.getFile().toString(), null, null, "error", "Final failure: " + e.getMessage(), 0, event.getHotFolder().getOwnerUserId());
    }
}
