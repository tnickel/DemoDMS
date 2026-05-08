package com.demodms.service.ai;

import com.demodms.model.Document;
import com.demodms.service.AclService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service für Retrieval-Augmented Generation (RAG).
 * Implementiert die "Zero-Hallucination-Risk" Logik durch strikte ACL-Filterung
 * auf Vektor-Ebene.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RagService {

    private final VectorStore vectorStore;
    private final DynamicAiProvider aiProvider;
    private final AclService aclService;

    /**
     * Indexiert einen extrahierten Text in der Vektordatenbank.
     */
    public void indexDocument(Document dmsDocument, String extractedText) {
        if (extractedText == null || extractedText.isBlank()) {
            log.warn("Kein Text zum Indexieren für Dokument {}", dmsDocument.getId());
            return;
        }

        // 1. Text in Chunks aufteilen (ca. 800 Tokens pro Chunk)
        TokenTextSplitter splitter = new TokenTextSplitter(800, 400, 5, 10000, true);
        
        // 2. Chunks in Spring AI Document-Format mappen und Metadaten anhängen
        List<org.springframework.ai.document.Document> chunks = splitter.apply(List.of(new org.springframework.ai.document.Document(extractedText)));
        
        for (org.springframework.ai.document.Document chunk : chunks) {
            // KRITISCH: Metadaten für ACL-Filterung speichern!
            chunk.getMetadata().put("document_id", dmsDocument.getId().toString());
            if (dmsDocument.getFolder() != null) {
                chunk.getMetadata().put("folder_id", dmsDocument.getFolder().getId().toString());
            }
            chunk.getMetadata().put("title", dmsDocument.getTitle());
        }

        // 3. Vektorisieren und speichern
        vectorStore.add(chunks);
        log.info("Dokument {} erfolgreich indexiert ({} Chunks).", dmsDocument.getId(), chunks.size());
    }

    /**
     * Führt eine RAG-Abfrage durch. 
     * Sucht NUR in Dokumenten, für die der User Leserechte hat.
     */
    public String query(String userQuery, UUID userId) {
        // 1. Hole alle für den User sichtbaren Dokument-IDs
        List<UUID> accessibleDocIds = aclService.getAccessibleDocumentIds(userId);
        
        if (accessibleDocIds.isEmpty()) {
            return "Sie haben keine Berechtigung, Dokumente zu durchsuchen.";
        }

        // 2. Filter-Expression für pgvector bauen ("WHERE document_id IN (...)")
        List<String> idStrings = accessibleDocIds.stream().map(UUID::toString).toList();
        var filter = new FilterExpressionBuilder()
            .in("document_id", idStrings)
            .build();

        // 3. Vektorsuche mit Filter durchführen
        List<org.springframework.ai.document.Document> similarDocs = vectorStore.similaritySearch(
            SearchRequest.query(userQuery)
                .withTopK(5) // Top 5 relevanteste Chunks
                .withFilterExpression(filter)
        );

        if (similarDocs.isEmpty()) {
            return "Ich habe keine Informationen zu dieser Anfrage in Ihren freigegebenen Dokumenten gefunden.";
        }

        // 4. Kontext für das LLM zusammenbauen
        String context = similarDocs.stream()
            .map(doc -> "Dokument [" + doc.getMetadata().get("title") + "]:\n" + doc.getContent())
            .collect(Collectors.joining("\n\n"));

        // 5. LLM mit Kontext aufrufen
        ChatClient chatClient = ChatClient.builder(aiProvider.getChatModel()).build();
        
        return chatClient.prompt()
            .user(userQuery)
            .system("Du bist ein KI-Assistent für ein revisionssicheres Dokumentenmanagementsystem (DMS).\n" +
                    "Beantworte die Anfrage des Benutzers AUSSCHLIESSLICH basierend auf dem folgenden Dokumenten-Kontext.\n" +
                    "Wenn die Information nicht im Kontext steht, antworte exakt mit: 'Ich habe keine Informationen zu dieser Anfrage in Ihren freigegebenen Dokumenten gefunden.'\n" +
                    "Erfinde keine Informationen. Nenne immer die Quelle (Dokumententitel).\n\n" +
                    "KONTEXT:\n" + context)
            .call()
            .content();
    }
}
