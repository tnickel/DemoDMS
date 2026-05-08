package com.demodms.ui.views;

import com.demodms.model.Document;
import com.demodms.model.Folder;
import com.demodms.repository.FolderRepository;
import com.demodms.service.DocumentService;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.UiSession;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.DataTable;
import com.demodms.ui.widgets.FolderTree;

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

    public ExplorerView(String id, ThymeleafRenderer renderer, DocumentService documentService, FolderRepository folderRepository) {
        super(id);
        this.renderer = renderer;
        this.documentService = documentService;
        this.folderRepository = folderRepository;
        
        this.folderTree = new FolderTree(id + "-folders", renderer);
        this.folderTree.setOnFolderSelected(this::onFolderSelected);
        
        this.dataTable = new DataTable(id + "-docs", renderer);
        this.dataTable.setColumns(List.of("ID", "Titel", "Typ", "Größe", "Aktion"));
    }

    @Override
    public void setUiSession(UiSession uiSession) {
        super.setUiSession(uiSession);
        uiSession.registerWidget(folderTree);
        uiSession.registerWidget(dataTable);
        loadData();
    }

    private void loadData() {
        // Lade alle Ordner (nur für Demo, in echt paginiert / lazy)
        List<Folder> folders = folderRepository.findAll();
        folderTree.setFolders(folders);
        
        // Root docs initial laden
        loadDocsForFolder(null);
    }

    private void onFolderSelected(UUID folderId) {
        loadDocsForFolder(folderId);
        markDirty(); // Explorer View selbst muss evt. nicht dirty sein, aber wir markieren es mal
    }

    private void loadDocsForFolder(UUID folderId) {
        List<Document> docs = documentService.getByFolder(folderId);
        List<List<String>> rows = new ArrayList<>();
        for (Document d : docs) {
            String downloadLink = "<a href='/api/documents/" + d.getId() + "/download' data-aguila-download='true' class='btn btn-sm btn-outline-primary'><i class='bi bi-download'></i> Download</a>";
            rows.add(List.of(
                d.getId().toString().substring(0, 8) + "...",
                d.getTitle(),
                d.getMimeType(),
                d.getSizeBytes() + " bytes",
                downloadLink
            ));
        }
        dataTable.setRows(rows);
        dataTable.markDirty();
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        // Event wird von Child-Widgets gehandelt
    }

    @Override
    public String render() {
        // Wir können die render-Strings der children einfach in Variablen stecken
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("folderTreeHtml", folderTree.render());
        vars.put("dataTableHtml", dataTable.render());
        // Temporär: Ein direktes HTML Fragment für den Explorer
        return "<div id=\"" + getId() + "\" class=\"row\">" +
               "<div class=\"col-md-3\">" + vars.get("folderTreeHtml") + "</div>" +
               "<div class=\"col-md-9\">" + vars.get("dataTableHtml") + "</div>" +
               "</div>";
    }
}
