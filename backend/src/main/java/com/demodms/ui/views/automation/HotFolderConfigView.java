package com.demodms.ui.views.automation;

import com.demodms.model.Folder;
import com.demodms.model.HotFolder;
import com.demodms.repository.FolderRepository;
import com.demodms.repository.HotFolderRepository;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.UiSession;
import com.demodms.ui.engine.Widget;
import com.demodms.ui.widgets.Button;
import com.demodms.ui.widgets.DataTable;
import com.demodms.ui.widgets.SelectBox;
import com.demodms.ui.widgets.TextInput;
import com.demodms.ui.widgets.ToggleSwitch;

import java.util.*;

public class HotFolderConfigView extends Widget {

    private final ThymeleafRenderer renderer;
    private final HotFolderRepository hotFolderRepository;
    private final FolderRepository folderRepository;
    
    private final DataTable dataTable;
    private final Button refreshButton;

    // Edit Mode Widgets
    private boolean isEditMode = false;
    private HotFolder editingFolder = null;
    private final Button backButton;
    private final Button saveButton;
    private final TextInput metadataKeyInput;
    private final SelectBox operatorSelect;
    private final TextInput expectedValueInput;
    private final SelectBox targetFolderSelect;
    
    // AI Autopilot
    private final ToggleSwitch autopilotToggle;
    
    // For rendering the rule list
    private List<Map<String, Object>> currentRules = new ArrayList<>();

    public HotFolderConfigView(String id, ThymeleafRenderer renderer, HotFolderRepository hotFolderRepository, FolderRepository folderRepository) {
        super(id);
        this.renderer = renderer;
        this.hotFolderRepository = hotFolderRepository;
        this.folderRepository = folderRepository;
        
        this.refreshButton = new Button(id + "-refresh", renderer, "Aktualisieren");
        this.refreshButton.setIcon("bi bi-arrow-clockwise");
        this.refreshButton.setCssClass("btn-outline-primary mb-3");
        this.refreshButton.setOnClickListener(this::loadData);
        
        this.dataTable = new DataTable(id + "-table", renderer);
        this.dataTable.setColumns(List.of("Name", "Pfad", "Agent Pipeline", "Aktionen"));
        
        // Edit Mode Widgets
        this.backButton = new Button(id + "-back", renderer, "Zurück zur Übersicht");
        this.backButton.setIcon("bi bi-arrow-left");
        this.backButton.setCssClass("btn-outline-secondary mb-3");
        this.backButton.setOnClickListener(() -> {
            isEditMode = false;
            markDirty();
            if (getUiSession() != null) getUiSession().pushUpdates();
        });

        this.metadataKeyInput = new TextInput(id + "-metadataKey", renderer);
        this.metadataKeyInput.setLabel("Metadaten-Feld (z.B. dokumenten_typ)");
        
        this.operatorSelect = new SelectBox(id + "-operator", renderer, "Bedingung");
        Map<String, String> ops = new LinkedHashMap<>();
        ops.put("EQUALS", "Ist gleich (==)");
        ops.put("CONTAINS", "Enthält");
        this.operatorSelect.setOptions(ops);
        this.operatorSelect.setValue("EQUALS");

        this.expectedValueInput = new TextInput(id + "-expectedValue", renderer);
        this.expectedValueInput.setLabel("Erwarteter Wert (z.B. Rechnung)");
        
        this.targetFolderSelect = new SelectBox(id + "-targetFolder", renderer, "Verschieben in Ordner");
        
        this.saveButton = new Button(id + "-save", renderer, "Regel hinzufügen");
        this.saveButton.setCssClass("btn-success");
        this.saveButton.setIcon("bi bi-plus-circle");
        this.saveButton.setOnClickListener(this::addRule);
        
        // Autopilot
        this.autopilotToggle = new ToggleSwitch(id + "-autopilot", renderer, "KI Autopilot aktivieren (agorum core style)");
        this.autopilotToggle.setCssClass("mt-4 mb-3 text-primary fw-bold fs-5");
        this.autopilotToggle.setOnChangeListener(this::onAutopilotChanged);
    }

    @Override
    public void setUiSession(UiSession uiSession) {
        super.setUiSession(uiSession);
        uiSession.registerWidget(refreshButton);
        uiSession.registerWidget(dataTable);
        
        uiSession.registerWidget(backButton);
        uiSession.registerWidget(metadataKeyInput);
        uiSession.registerWidget(operatorSelect);
        uiSession.registerWidget(expectedValueInput);
        uiSession.registerWidget(targetFolderSelect);
        uiSession.registerWidget(saveButton);
        uiSession.registerWidget(autopilotToggle);
        
        loadData();
    }

    private void loadData() {
        List<HotFolder> folders = hotFolderRepository.findAll();
        List<List<String>> rows = new ArrayList<>();
        for (HotFolder f : folders) {
            String actions = "<button class='btn btn-sm btn-primary' data-aguila-click='true' id='" + getId() + "' data-action='edit' data-folder-id='" + f.getId() + "'><i class='bi bi-pencil'></i> Regeln bearbeiten</button>";
            rows.add(List.of(
                f.getName(),
                f.getPath(),
                f.getAgentPipeline(),
                actions
            ));
        }
        dataTable.setRows(rows);
        dataTable.markDirty();
        markDirty();
    }
    
    private void loadFoldersForSelect() {
        Map<String, String> folderOptions = new LinkedHashMap<>();
        folderRepository.findAll().forEach(f -> folderOptions.put(f.getId().toString(), f.getName()));
        targetFolderSelect.setOptions(folderOptions);
    }

    private void editFolder(UUID folderId) {
        hotFolderRepository.findById(folderId).ifPresent(f -> {
            this.editingFolder = f;
            this.isEditMode = true;
            this.currentRules = new ArrayList<>();
            
            if (f.getRules() != null && f.getRules().containsKey("rules")) {
                Object r = f.getRules().get("rules");
                if (r instanceof List) {
                    this.currentRules.addAll((List<Map<String, Object>>) r);
                }
            }
            
            boolean isAuto = false;
            if (f.getRules() != null && f.getRules().containsKey("is_ai_autopilot")) {
                Object autoObj = f.getRules().get("is_ai_autopilot");
                if (autoObj instanceof Boolean) isAuto = (Boolean) autoObj;
            }
            this.autopilotToggle.setChecked(isAuto);
            
            loadFoldersForSelect();
            markDirty();
            if (getUiSession() != null) getUiSession().pushUpdates();
        });
    }

    private void onAutopilotChanged(boolean checked) {
        if (editingFolder != null) {
            Map<String, Object> rules = editingFolder.getRules();
            if (rules == null) rules = new HashMap<>();
            rules.put("is_ai_autopilot", checked);
            editingFolder.setRules(rules);
            hotFolderRepository.save(editingFolder);
            this.autopilotToggle.setChecked(checked); // Update UI state
            markDirty();
            if (getUiSession() != null) getUiSession().pushUpdates();
        }
    }

    private void addRule() {
        if (editingFolder == null) return;
        
        String mk = metadataKeyInput.getValue();
        String op = operatorSelect.getValue();
        String ev = expectedValueInput.getValue();
        String tf = targetFolderSelect.getValue();
        
        if (mk == null || mk.isEmpty() || ev == null || ev.isEmpty() || tf == null || tf.isEmpty()) {
            // Validierung fehlgeschlagen
            return;
        }

        Map<String, Object> newRule = new HashMap<>();
        newRule.put("metadataKey", mk);
        newRule.put("operator", op);
        newRule.put("value", ev);
        newRule.put("targetFolderId", tf);
        
        currentRules.add(newRule);
        
        saveRulesToDb();
        
        // Reset Inputs
        metadataKeyInput.setValue("");
        expectedValueInput.setValue("");
        targetFolderSelect.setValue("");
        
        markDirty();
        if (getUiSession() != null) getUiSession().pushUpdates();
    }
    
    private void removeRule(int index) {
        if (index >= 0 && index < currentRules.size()) {
            currentRules.remove(index);
            saveRulesToDb();
            markDirty();
            if (getUiSession() != null) getUiSession().pushUpdates();
        }
    }
    
    private void saveRulesToDb() {
        if (editingFolder != null) {
            Map<String, Object> rulesMap = new HashMap<>();
            rulesMap.put("rules", currentRules);
            editingFolder.setRules(rulesMap);
            hotFolderRepository.save(editingFolder);
        }
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("click".equals(eventType) && payload != null && payload.containsKey("dataset")) {
            Map<String, String> dataset = (Map<String, String>) payload.get("dataset");
            
            // Edit-Button aus Datentabelle
            if ("edit".equals(dataset.get("action")) && dataset.containsKey("folderId")) {
                editFolder(UUID.fromString(dataset.get("folderId")));
                return;
            }
        }
        
        // Löschen-Button aus der Regel-Liste (id: <viewId>-del-<index>)
        if ("click".equals(eventType) && payload != null && payload.containsKey("widgetId")) {
            String wId = (String) payload.get("widgetId");
            if (wId.startsWith(getId() + "-del-")) {
                try {
                    int idx = Integer.parseInt(wId.substring((getId() + "-del-").length()));
                    removeRule(idx);
                } catch (Exception e) {}
            }
        }
    }

    @Override
    public String render() {
        if (isEditMode && editingFolder != null) {
            return renderEditMode();
        } else {
            return renderListMode();
        }
    }
    
    private String renderListMode() {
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
    
    private String renderEditMode() {
        boolean isAuto = autopilotToggle.isChecked();
        
        StringBuilder rulesHtml = new StringBuilder("<div class=\"list-group mb-4\">");
        if (currentRules.isEmpty()) {
            rulesHtml.append("<div class=\"list-group-item text-muted\" style=\"background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1);\">Noch keine Regeln definiert.</div>");
        } else {
            for (int i = 0; i < currentRules.size(); i++) {
                Map<String, Object> rule = currentRules.get(i);
                
                String targetFolderName = "Unbekannt";
                if (rule.get("targetFolderId") != null) {
                    try {
                        UUID fid = UUID.fromString((String) rule.get("targetFolderId"));
                        Folder folder = folderRepository.findById(fid).orElse(null);
                        if (folder != null) targetFolderName = folder.getName();
                    } catch(Exception e){}
                }
                
                rulesHtml.append("<div class=\"list-group-item d-flex justify-content-between align-items-center\" style=\"background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); margin-bottom: 5px; border-radius: 8px;\">")
                         .append("<div>")
                         .append("<strong class=\"text-info\">WENN</strong> <code>").append(rule.get("metadataKey")).append("</code> ")
                         .append("<em>").append(rule.get("operator")).append("</em> ")
                         .append("\"").append(rule.get("value")).append("\"<br/>")
                         .append("<span class=\"text-success\"><strong>DANN</strong> verschiebe nach: <i class='bi bi-folder'></i> ").append(targetFolderName).append("</span>")
                         .append("</div>")
                         .append("<button class=\"btn btn-sm btn-outline-danger\" data-aguila-click=\"true\" id=\"").append(getId()).append("-del-").append(i).append("\"><i class=\"bi bi-trash\"></i> Löschen</button>")
                         .append("</div>");
            }
        }
        rulesHtml.append("</div>");

        StringBuilder html = new StringBuilder();
        html.append("<div id=\"").append(getId()).append("\" class=\"glass-panel\" style=\"padding: 2rem;\">");
        html.append("<div class=\"d-flex justify-content-between align-items-center mb-4\">");
        html.append("<div>");
        html.append("<h2 style=\"margin:0;\"><i class=\"bi bi-robot text-primary me-2\"></i>Regel-Editor: ").append(editingFolder.getName()).append("</h2>");
        html.append("<p class=\"text-muted mt-2\">Konfiguriere das Dokumenten-Routing für diesen Hot-Folder.</p>");
        html.append("</div>");
        html.append("<div>").append(backButton.render()).append("</div>");
        html.append("</div>");
        
        html.append("<hr style=\"border-color: rgba(255,255,255,0.1);\">");
        
        // Autopilot Toggle Sektion
        html.append("<div style=\"background: rgba(6, 182, 212, 0.05); border: 1px solid rgba(6, 182, 212, 0.2); padding: 1.5rem; border-radius: 12px; margin-bottom: 2rem;\">");
        html.append("<div class=\"d-flex align-items-center gap-3\">");
        html.append("<div style=\"font-size: 2.5rem; color: #06b6d4;\"><i class=\"bi bi-magic\"></i></div>");
        html.append("<div>");
        html.append(autopilotToggle.render());
        html.append("<p class=\"text-muted\" style=\"margin:0; font-size: 0.95rem;\">Wenn der Autopilot aktiv ist, klassifiziert die KI das Dokument automatisch anhand des Kontexts in das am besten passende Verzeichnis. Du musst keine manuellen WENN/DANN-Bedingungen mehr schreiben.</p>");
        html.append("</div>");
        html.append("</div>");
        html.append("</div>");

        if (isAuto) {
            // Autopilot ist aktiv
            html.append("<div class=\"text-center py-5\" style=\"background: rgba(16, 185, 129, 0.05); border: 1px dashed rgba(16, 185, 129, 0.3); border-radius: 12px;\">");
            html.append("<i class=\"bi bi-check-circle-fill text-success\" style=\"font-size: 3rem; opacity: 0.8;\"></i>");
            html.append("<h4 class=\"mt-3 text-success\">KI-Autopilot ist aktiv!</h4>");
            html.append("<p class=\"text-muted mx-auto\" style=\"max-width: 600px;\">Alle Dokumente in diesem Hot-Folder werden nun vom <strong>Agorum-Style Smart Assistant</strong> analysiert. Die KI extrahiert den Text, vergleicht ihn mit allen verfügbaren Ordnern im DMS und sortiert das Dokument völlig autonom ein.</p>");
            html.append("</div>");
        } else {
            // Manuelle Regeln
            html.append("<h4><i class=\"bi bi-list-check me-2\"></i>Bestehende Regeln</h4>");
            html.append(rulesHtml.toString());
            
            html.append("<h4 class=\"mt-5\"><i class=\"bi bi-plus-square-dotted me-2\"></i>Neue Regel hinzufügen</h4>");
            html.append("<div class=\"card\" style=\"background: rgba(0,0,0,0.2); border: 1px solid rgba(255,255,255,0.05);\"><div class=\"card-body\">");
            html.append("<div class=\"row g-3 align-items-end\">");
            html.append("<div class=\"col-md-3\">").append(metadataKeyInput.render()).append("</div>");
            html.append("<div class=\"col-md-3\">").append(operatorSelect.render()).append("</div>");
            html.append("<div class=\"col-md-3\">").append(expectedValueInput.render()).append("</div>");
            html.append("<div class=\"col-md-3\">").append(targetFolderSelect.render()).append("</div>");
            html.append("</div>");
            html.append("<div class=\"mt-4 text-end\">").append(saveButton.render()).append("</div>");
            html.append("</div></div>");
        }
        
        html.append("</div>");
        return html.toString();
    }
}
