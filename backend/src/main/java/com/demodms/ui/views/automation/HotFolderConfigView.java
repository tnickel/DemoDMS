package com.demodms.ui.views.automation;

import com.demodms.model.HotFolder;
import com.demodms.repository.HotFolderRepository;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.UiSession;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.Button;
import com.demodms.ui.widgets.DataTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HotFolderConfigView extends Widget {

    private final ThymeleafRenderer renderer;
    private final HotFolderRepository hotFolderRepository;
    
    private final DataTable dataTable;
    private final Button refreshButton;

    public HotFolderConfigView(String id, ThymeleafRenderer renderer, HotFolderRepository hotFolderRepository) {
        super(id);
        this.renderer = renderer;
        this.hotFolderRepository = hotFolderRepository;
        
        this.refreshButton = new Button(id + "-refresh", renderer, "Aktualisieren");
        this.refreshButton.setIcon("bi bi-arrow-clockwise");
        this.refreshButton.setCssClass("btn-outline-primary mb-3");
        this.refreshButton.setOnClickListener(this::loadData);
        
        this.dataTable = new DataTable(id + "-table", renderer);
        this.dataTable.setColumns(List.of("Name", "Pfad", "Agent Pipeline", "Aktiv"));
    }

    @Override
    public void setUiSession(UiSession uiSession) {
        super.setUiSession(uiSession);
        uiSession.registerWidget(refreshButton);
        uiSession.registerWidget(dataTable);
        loadData();
    }

    private void loadData() {
        List<HotFolder> folders = hotFolderRepository.findAll();
        List<List<String>> rows = new ArrayList<>();
        for (HotFolder f : folders) {
            rows.add(List.of(
                f.getName(),
                f.getPath(),
                f.getAgentPipeline(),
                f.getActive() ? "Ja" : "Nein"
            ));
        }
        dataTable.setRows(rows);
        dataTable.markDirty();
        markDirty();
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("refreshButtonHtml", refreshButton.render());
        vars.put("dataTableHtml", dataTable.render());
        
        return "<div id=\"" + getId() + "\" class=\"glass-panel\">" +
               "<h2><i class=\"bi bi-folder-symlink me-2\"></i>Hot Folders Konfiguration</h2>" +
               "<p class=\"text-muted\">Verwalte überwachte Verzeichnisse für die automatische Agenten-Verarbeitung.</p>" +
               vars.get("refreshButtonHtml") +
               vars.get("dataTableHtml") +
               "</div>";
    }
}
