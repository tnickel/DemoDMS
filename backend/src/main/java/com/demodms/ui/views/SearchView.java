package com.demodms.ui.views;

import com.demodms.model.Document;
import com.demodms.service.DocumentService;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.UiSession;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.DataTable;
import com.demodms.ui.widgets.TextInput;
import com.demodms.ui.widgets.Button;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchView extends Widget {

    private final ThymeleafRenderer renderer;
    private final DocumentService documentService;
    private final List<Widget> children = new ArrayList<>();
    
    private final TextInput searchInput;
    private final Button searchButton;
    private final DataTable resultsTable;
    private String lastQuery = "";

    public SearchView(String id, ThymeleafRenderer renderer, DocumentService documentService) {
        super(id);
        this.renderer = renderer;
        this.documentService = documentService;
        
        // Suchfeld
        this.searchInput = new TextInput(id + "-query", renderer);
        searchInput.setPlaceholder("Dokumenttitel suchen...");
        searchInput.setLabel("Suchbegriff");
        children.add(searchInput);
        
        // Such-Button
        this.searchButton = new Button(id + "-searchBtn", renderer, "Suchen");
        searchButton.setIcon("bi bi-search");
        searchButton.setCssClass("btn-primary");
        searchButton.setFormId(id + "-search-form");
        searchButton.setOnClickPayloadListener(this::doSearch);
        children.add(searchButton);
        
        // Ergebnis-Tabelle
        this.resultsTable = new DataTable(id + "-results", renderer);
        resultsTable.setColumns(List.of("ID", "Titel", "Ordner", "Typ", "Größe", "Aktion"));
        resultsTable.setRows(new ArrayList<>());
        children.add(resultsTable);
    }

    @Override
    public void setUiSession(UiSession uiSession) {
        super.setUiSession(uiSession);
        for (Widget child : children) {
            uiSession.registerWidget(child);
        }
    }
    
    private void doSearch(Map<String, Object> payload) {
        String query = "";
        
        if (payload != null && payload.containsKey("formData")) {
            Map<String, String> formData = (Map<String, String>) payload.get("formData");
            query = formData.getOrDefault(searchInput.getId() + "-field", "");
        }
        
        if (query == null || query.trim().isEmpty()) {
            query = searchInput.getValue();
        }
        
        if (query == null || query.trim().isEmpty()) return;
        
        lastQuery = query.trim();
        
        // Suche über alle Dokumente (Titel-Match)
        List<Document> allDocs = documentService.getByFolder(null);
        // Auch alle Ordner-Dokumente durchsuchen
        List<Document> searchResults = new ArrayList<>();
        
        // Einfache Titelsuche über alle Dokumente
        try {
            var allDocsList = new ArrayList<>(allDocs);
            // Lade alle Dokumente aus der DB
            var repo = getDocumentRepository();
            if (repo != null) {
                allDocsList.clear();
                allDocsList.addAll(repo);
            }
            
            String lowerQuery = lastQuery.toLowerCase();
            for (Document d : allDocsList) {
                if (d.getTitle() != null && d.getTitle().toLowerCase().contains(lowerQuery)) {
                    searchResults.add(d);
                }
            }
        } catch (Exception e) {
            System.err.println("Suchfehler: " + e.getMessage());
        }
        
        // Ergebnisse in die Tabelle
        List<List<String>> rows = new ArrayList<>();
        for (Document d : searchResults) {
            String folderName = d.getFolder() != null ? d.getFolder().getName() : "(kein Ordner)";
            String downloadLink = "<a href='/api/documents/" + d.getId() + "/download' data-aguila-download='true' class='btn btn-sm btn-outline-primary'><i class='bi bi-download'></i> Download</a>";
            rows.add(List.of(
                d.getId().toString().substring(0, 8) + "...",
                d.getTitle(),
                folderName,
                d.getMimeType() != null ? d.getMimeType() : "-",
                d.getSizeBytes() + " bytes",
                downloadLink
            ));
        }
        resultsTable.setRows(rows);
        resultsTable.markDirty();
        markDirty();
        if (getUiSession() != null) getUiSession().pushUpdates();
    }
    
    private List<Document> getDocumentRepository() {
        return documentService.searchAll();
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        // Events von Children werden direkt behandelt
    }

    @Override
    public String render() {
        return "<div id=\"" + getId() + "\" class=\"glass-panel\">" +
               "  <h2 class=\"mb-4\"><i class=\"bi bi-search me-2\"></i>Dokumentensuche</h2>" +
               "  <div class=\"row mb-4\" id=\"" + getId() + "-search-form\">" +
               "    <div class=\"col-md-8\">" + searchInput.render() + "</div>" +
               "    <div class=\"col-md-4 d-flex align-items-end\">" + searchButton.render() + "</div>" +
               "  </div>" +
               "  <div>" +
               "    <h5 class=\"mb-3\"><i class=\"bi bi-list-ul me-2\"></i>Ergebnisse" +
               (lastQuery.isEmpty() ? "" : " für \"" + lastQuery + "\"") +
               "    </h5>" +
               "    " + resultsTable.render() +
               "  </div>" +
               "</div>";
    }
}
