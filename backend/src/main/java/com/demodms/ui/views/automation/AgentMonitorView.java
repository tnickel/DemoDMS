package com.demodms.ui.views.automation;

import com.demodms.model.AgentAuditLog;
import com.demodms.repository.AgentAuditLogRepository;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.UiSession;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.Button;
import com.demodms.ui.widgets.DataTable;
import org.springframework.data.domain.Sort;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AgentMonitorView extends Widget {

    private final ThymeleafRenderer renderer;
    private final AgentAuditLogRepository agentAuditLogRepository;
    
    private final DataTable dataTable;
    private final Button refreshButton;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
                                                                        .withZone(ZoneId.systemDefault());

    public AgentMonitorView(String id, ThymeleafRenderer renderer, AgentAuditLogRepository agentAuditLogRepository) {
        super(id);
        this.renderer = renderer;
        this.agentAuditLogRepository = agentAuditLogRepository;
        
        this.refreshButton = new Button(id + "-refresh", renderer, "Aktualisieren");
        this.refreshButton.setIcon("bi bi-arrow-clockwise");
        this.refreshButton.setCssClass("btn-outline-primary mb-3");
        this.refreshButton.setOnClickListener(this::loadData);
        
        this.dataTable = new DataTable(id + "-table", renderer);
        this.dataTable.setColumns(List.of("Zeit", "Agent", "Aktion", "Status", "Dauer", "Details"));
    }

    @Override
    public void setUiSession(UiSession uiSession) {
        super.setUiSession(uiSession);
        uiSession.registerWidget(refreshButton);
        uiSession.registerWidget(dataTable);
        loadData();
    }

    private void loadData() {
        List<AgentAuditLog> logs = agentAuditLogRepository.findAll(Sort.by(Sort.Direction.DESC, "timestamp"));
        List<List<String>> rows = new ArrayList<>();
        
        for (AgentAuditLog log : logs) {
            String details = log.getErrorMessage() != null ? log.getErrorMessage() : 
                             (log.getExtractedMetadata() != null ? "Metadaten extrahiert" : "-");
                             
            String statusHtml = "success".equals(log.getStatus()) 
                                ? "<span class=\"badge bg-success\">Erfolg</span>" 
                                : "<span class=\"badge bg-danger\">Fehler</span>";
                                
            rows.add(List.of(
                FORMATTER.format(log.getTimestamp()),
                log.getAgentName(),
                log.getActionType(),
                statusHtml,
                log.getProcessingDurationMs() + " ms",
                details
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
               "<h2><i class=\"bi bi-activity me-2\"></i>Agenten Monitor</h2>" +
               "<p class=\"text-muted\">Live-Protokoll aller autonomen KI-Aktionen.</p>" +
               vars.get("refreshButtonHtml") +
               vars.get("dataTableHtml") +
               "</div>";
    }
}
