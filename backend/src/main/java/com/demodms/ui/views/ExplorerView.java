package com.demodms.ui.views;

import com.demodms.model.Document;
import com.demodms.model.Folder;
import com.demodms.model.User;
import com.demodms.repository.FolderRepository;
import com.demodms.service.DocumentService;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.UiSession;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.Button;
import com.demodms.ui.widgets.DataTable;
import com.demodms.ui.widgets.FolderTree;
import com.demodms.ui.widgets.TextInput;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ExplorerView extends Widget {

    private final ThymeleafRenderer renderer;
    private final DocumentService documentService;
    private final FolderRepository folderRepository;
    
    private final FolderTree folderTree;
    private final DataTable dataTable;
    
    private UUID selectedFolderId = null;
    
    // Neuer Ordner UI
    private final TextInput newFolderNameInput;
    private final TextInput newFolderAiInput;
    private final Button createFolderButton;
    
    // Edit Ordner UI
    private final TextInput editFolderNameInput;
    private final TextInput editFolderAiInput;
    private final Button saveFolderButton;
    private final Button deleteFolderButton;

    public ExplorerView(String id, ThymeleafRenderer renderer, DocumentService documentService, FolderRepository folderRepository) {
        super(id);
        this.renderer = renderer;
        this.documentService = documentService;
        this.folderRepository = folderRepository;
        
        this.folderTree = new FolderTree(id + "-folders", renderer);
        this.folderTree.setOnFolderSelected(this::onFolderSelected);
        
        this.dataTable = new DataTable(id + "-docs", renderer);
        this.dataTable.setColumns(List.of("ID", "Titel", "Typ", "Größe", "Aktion"));
        
        this.newFolderNameInput = new TextInput(id + "-newFolderName", renderer);
        this.newFolderNameInput.setLabel("Ordnername");
        
        this.newFolderAiInput = new TextInput(id + "-newFolderAi", renderer);
        this.newFolderAiInput.setLabel("KI-Instruktionen (Welche Doks?)");
        
        this.createFolderButton = new Button(id + "-createFolder", renderer, "Ordner erstellen");
        this.createFolderButton.setCssClass("btn-success w-100");
        this.createFolderButton.setIcon("bi bi-folder-plus");
        this.createFolderButton.setFormId(id + "-create-form");
        this.createFolderButton.setOnClickPayloadListener(this::createFolder);
        
        // Edit Ordner
        this.editFolderNameInput = new TextInput(id + "-editFolderName", renderer);
        this.editFolderNameInput.setLabel("Ordnername");
        
        this.editFolderAiInput = new TextInput(id + "-editFolderAi", renderer);
        this.editFolderAiInput.setLabel("KI-Instruktionen");
        
        this.saveFolderButton = new Button(id + "-saveFolder", renderer, "Änderungen speichern");
        this.saveFolderButton.setCssClass("btn-primary");
        this.saveFolderButton.setFormId(id + "-edit-form");
        this.saveFolderButton.setOnClickPayloadListener(this::saveFolder);
        
        this.deleteFolderButton = new Button(id + "-deleteFolder", renderer, "Ordner löschen");
        this.deleteFolderButton.setCssClass("btn-outline-danger ms-2");
        this.deleteFolderButton.setIcon("bi bi-trash");
        this.deleteFolderButton.setOnClickListener(this::deleteFolder);
    }

    @Override
    public void setUiSession(UiSession uiSession) {
        super.setUiSession(uiSession);
        uiSession.registerWidget(folderTree);
        uiSession.registerWidget(dataTable);
        uiSession.registerWidget(newFolderNameInput);
        uiSession.registerWidget(newFolderAiInput);
        uiSession.registerWidget(createFolderButton);
        uiSession.registerWidget(editFolderNameInput);
        uiSession.registerWidget(editFolderAiInput);
        uiSession.registerWidget(saveFolderButton);
        uiSession.registerWidget(deleteFolderButton);
        loadData();
    }

    private void loadData() {
        // Lade alle Ordner (nur für Demo, in echt paginiert / lazy)
        List<Folder> folders = folderRepository.findAll();
        folderTree.setFolders(folders);
        
        // Dokumentenanzahl pro Ordner laden
        Map<UUID, Long> counts = new HashMap<>();
        for (Folder f : folders) {
            counts.put(f.getId(), documentService.countByFolder(f.getId()));
        }
        folderTree.setDocumentCounts(counts);
        
        // Root docs initial laden
        loadDocsForFolder(null);
    }

    private void onFolderSelected(UUID folderId) {
        this.selectedFolderId = folderId;
        if (folderId != null) {
            folderRepository.findById(folderId).ifPresent(f -> {
                editFolderNameInput.setValue(f.getName());
                editFolderAiInput.setValue(f.getAiInstructions() != null ? f.getAiInstructions() : "");
            });
        }
        loadDocsForFolder(folderId);
        markDirty(); // Explorer View selbst muss evt. nicht dirty sein, aber wir markieren es mal
        if (getUiSession() != null) getUiSession().pushUpdates();
    }
    
    private void createFolder(Map<String, Object> payload) {
        String name = "";
        String aiInst = "";
        
        if (payload != null && payload.containsKey("formData")) {
            Map<String, String> formData = (Map<String, String>) payload.get("formData");
            name = formData.get(newFolderNameInput.getId() + "-field");
            aiInst = formData.get(newFolderAiInput.getId() + "-field");
        }
        
        if (name == null || name.trim().isEmpty()) {
            // Fallback auf TextInput (falls der Browser den JS Fix doch geladen hat)
            name = newFolderNameInput.getValue();
            aiInst = newFolderAiInput.getValue();
        }
        
        if (name == null || name.trim().isEmpty()) return;
        
        Folder folder = new Folder();
        folder.setName(name.trim());
        if (aiInst != null) folder.setAiInstructions(aiInst.trim());
        
        User user = new User();
        user.setId(getUiSession().getUserId());
        folder.setCreatedBy(user);
        
        folderRepository.save(folder);
        
        newFolderNameInput.setValue("");
        newFolderAiInput.setValue("");
        loadData();
        markDirty();
        if (getUiSession() != null) getUiSession().pushUpdates();
    }
    
    private void saveFolder(Map<String, Object> payload) {
        if (selectedFolderId == null) return;
        
        String name = "";
        String aiInst = "";
        
        if (payload != null && payload.containsKey("formData")) {
            Map<String, String> formData = (Map<String, String>) payload.get("formData");
            name = formData.get(editFolderNameInput.getId() + "-field");
            aiInst = formData.get(editFolderAiInput.getId() + "-field");
        }
        
        if (name == null || name.trim().isEmpty()) {
            name = editFolderNameInput.getValue();
            aiInst = editFolderAiInput.getValue();
        }
        
        if (name == null || name.trim().isEmpty()) return;
        
        final String finalName = name.trim();
        final String finalAiInst = (aiInst != null) ? aiInst.trim() : null;
        
        folderRepository.findById(selectedFolderId).ifPresent(folder -> {
            folder.setName(finalName);
            if (finalAiInst != null) folder.setAiInstructions(finalAiInst);
            folderRepository.save(folder);
            loadData();
            markDirty();
            if (getUiSession() != null) getUiSession().pushUpdates();
        });
    }

    private void deleteFolder() {
        if (selectedFolderId == null) return;
        try {
            folderRepository.deleteById(selectedFolderId);
            selectedFolderId = null;
            loadData();
            markDirty();
            if (getUiSession() != null) getUiSession().pushUpdates();
        } catch (Exception e) {
            System.err.println("Ordner konnte nicht gelöscht werden: " + e.getMessage());
        }
    }

    private void loadDocsForFolder(UUID folderId) {
        List<Document> docs = documentService.getByFolder(folderId);
        List<List<String>> rows = new ArrayList<>();
        for (Document d : docs) {
            String downloadLink = "<a href='/api/documents/" + d.getId() + "/download' data-aguila-download='true' class='btn btn-sm btn-outline-primary me-2'><i class='bi bi-download'></i> Download</a>";
            String deleteBtn = "<button data-aguila-click='true' id='" + getId() + "-deleteDoc-" + d.getId() + "' class='btn btn-sm btn-outline-danger'><i class='bi bi-trash'></i> Löschen</button>";
            rows.add(List.of(
                d.getId().toString().substring(0, 8) + "...",
                d.getTitle(),
                d.getMimeType(),
                d.getSizeBytes() + " bytes",
                downloadLink + deleteBtn
            ));
        }
        dataTable.setRows(rows);
        dataTable.markDirty();
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("click".equals(eventType)) {
            String widgetId = (String) payload.get("widgetId");
            if (widgetId != null && widgetId.startsWith(getId() + "-deleteDoc-")) {
                String docIdStr = widgetId.substring((getId() + "-deleteDoc-").length());
                try {
                    UUID docId = UUID.fromString(docIdStr);
                    // Prüfe ob Dokument noch existiert (Events können doppelt kommen)
                    try {
                        documentService.getById(docId);
                    } catch (Exception notFound) {
                        // Bereits gelöscht – nur noch UI aktualisieren
                        if (selectedFolderId != null) {
                            loadDocsForFolder(selectedFolderId);
                            markDirty();
                        }
                        return;
                    }
                    documentService.delete(docId, getUiSession().getUserId());
                } catch (Exception e) {
                    System.err.println("Fehler beim Löschen des Dokuments: " + e.getMessage());
                }
                // UI immer aktualisieren nach Löschversuch
                if (selectedFolderId != null) {
                    loadDocsForFolder(selectedFolderId);
                    markDirty();
                }
            }
        }
    }

    @Override
    public String render() {
        // Wir können die render-Strings der children einfach in Variablen stecken
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("folderTreeHtml", folderTree.render());
        vars.put("dataTableHtml", dataTable.render());
        return "<div id=\"" + getId() + "\" class=\"row\">" +
               "<div class=\"col-md-3\">" +
               "  <div class=\"glass-panel mb-4\" style=\"padding: 1.5rem;\" id=\"" + getId() + "-create-form\">" +
               "    <h5 class=\"mb-3 text-info\"><i class=\"bi bi-folder-plus\"></i> Neuer Ordner</h5>" +
               "    <div class=\"mb-2\">" + newFolderNameInput.render() + "</div>" +
               "    <div class=\"mb-3\">" + newFolderAiInput.render() + "</div>" +
               "    <div class=\"d-grid\">" + createFolderButton.render() + "</div>" +
               "  </div>" +
               "  <div class=\"glass-panel\" style=\"padding: 1.5rem;\">" +
               "    <h5 class=\"mb-3\"><i class=\"bi bi-diagram-2 text-primary\"></i> Ordner-Struktur</h5>" +
               "    " + vars.get("folderTreeHtml") + 
               "  </div>" +
               "</div>" +
               "<div class=\"col-md-9\">" +
               
               (selectedFolderId != null ? 
               "  <div class=\"glass-panel mb-4\" style=\"padding: 1.5rem;\" id=\"" + getId() + "-edit-form\">" +
               "    <h5 class=\"mb-3 text-primary\"><i class=\"bi bi-pencil-square\"></i> Ordner bearbeiten</h5>" +
               "    <div class=\"row\">" +
               "      <div class=\"col-md-4\">" + editFolderNameInput.render() + "</div>" +
               "      <div class=\"col-md-8\">" + editFolderAiInput.render() + "</div>" +
               "    </div>" +
               "    <div class=\"mt-2\">" + saveFolderButton.render() + deleteFolderButton.render() + "</div>" +
               "  </div>" 
               : "") +
               
               "  <div class=\"glass-panel\" style=\"padding: 2rem;\">" +
               "    <h4 class=\"mb-4\"><i class=\"bi bi-files text-primary\"></i> Dokumente im Ordner</h4>" +
               "    " + vars.get("dataTableHtml") + 
               "  </div>" +
               "</div>" +
               "</div>";
    }
}
