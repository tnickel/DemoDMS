package com.demodms.mcp;

import com.demodms.model.Document;
import com.demodms.service.AclService;
import com.demodms.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Definiert Tools, die vom LLM oder externen MCP-Clients (zukünftig) genutzt werden können.
 * Alle Tools MÜSSEN intern die ACL-Regeln durchsetzen (Zero-Hallucination-Risk).
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class DmsMcpTools {

    private final AclService aclService;
    private final DocumentService documentService;

    // Record für die Eingabe des Tools
    public record FolderQueryRequest(UUID userId, UUID folderId) {}

    @Bean
    @Description("Listet alle Dokumente in einem bestimmten Ordner auf, sofern der Benutzer Zugriff hat.")
    public Function<FolderQueryRequest, String> listDocumentsInFolder() {
        return request -> {
            log.info("Tool Aufruf: listDocumentsInFolder für Ordner {}", request.folderId());
            // 1. ACL Prüfung
            if (request.folderId() != null && !aclService.hasPermission(request.userId(), request.folderId(), com.demodms.model.AclObjectType.FOLDER, com.demodms.model.AclPermission.READ)) {
                return "Zugriff verweigert: Sie haben keine Leserechte für diesen Ordner.";
            }
            
            // 2. Dokumente abrufen
            List<Document> docs = documentService.getByFolder(request.folderId());
            
            // 3. Nochmals einzeln filtern (falls es Dokumenten-spezifische Deny-Regeln gibt)
            String result = docs.stream()
                .filter(d -> aclService.hasPermission(request.userId(), d.getId(), com.demodms.model.AclObjectType.DOCUMENT, com.demodms.model.AclPermission.READ))
                .map(d -> String.format("- %s (ID: %s, Typ: %s)", d.getTitle(), d.getId(), d.getMimeType()))
                .collect(Collectors.joining("\n"));
                
            return result.isEmpty() ? "Keine Dokumente gefunden oder keine Berechtigung." : result;
        };
    }
}
