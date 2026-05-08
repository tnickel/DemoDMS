package com.demodms.ui.views;

import com.demodms.service.DocumentService;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.UiSession;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.Button;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardView extends Widget {

    private final ThymeleafRenderer renderer;
    private final DocumentService documentService;
    private final List<Widget> children = new ArrayList<>();
    
    private int totalDocuments = 0;

    public DashboardView(String id, ThymeleafRenderer renderer, DocumentService documentService) {
        super(id);
        this.renderer = renderer;
        this.documentService = documentService;
        
        // Add a refresh button
        Button refreshBtn = new Button(id + "-refresh", renderer, "Aktualisieren");
        refreshBtn.setIcon("bi bi-arrow-clockwise");
        refreshBtn.setCssClass("btn-outline-primary mb-3");
        refreshBtn.setOnClickListener(this::loadData);
        children.add(refreshBtn);
    }

    @Override
    public void setUiSession(UiSession uiSession) {
        super.setUiSession(uiSession);
        // Register children to the session
        for (Widget child : children) {
            uiSession.registerWidget(child);
        }
        loadData();
    }

    private void loadData() {
        // Zähle Dokumente (fürs Demo einfach alle zählen, oder per Service eine Count-Methode aufrufen)
        // Hier holen wir einfach die Root-Dokumente als Beispiel
        totalDocuments = documentService.getByFolder(null).size();
        markDirty();
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        // Self events
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("totalDocuments", totalDocuments);
        vars.put("children", children);
        return renderer.renderFragment("widgets", "dashboardView", vars);
    }
}
