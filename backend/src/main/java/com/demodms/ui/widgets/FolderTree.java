package com.demodms.ui.widgets;

import com.demodms.model.Folder;
import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class FolderTree extends Widget {

    private final ThymeleafRenderer renderer;
    
    @Getter @Setter
    private List<Folder> folders = new ArrayList<>();
    
    @Getter @Setter
    private UUID activeFolderId;
    
    @Getter @Setter
    private Map<UUID, Long> documentCounts = new HashMap<>();
    
    @Setter
    private Consumer<UUID> onFolderSelected;

    public FolderTree(String id, ThymeleafRenderer renderer) {
        super(id);
        this.renderer = renderer;
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("click".equals(eventType)) {
            String widgetId = (String) payload.get("widgetId");
            if (widgetId != null && widgetId.startsWith(getId() + "-folder-")) {
                String uuidStr = widgetId.substring((getId() + "-folder-").length());
                UUID selectedId = UUID.fromString(uuidStr);
                this.activeFolderId = selectedId;
                markDirty();
                if (onFolderSelected != null) {
                    onFolderSelected.accept(selectedId);
                }
            }
        }
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("folders", folders);
        vars.put("activeFolderId", activeFolderId);
        vars.put("documentCounts", documentCounts);
        return renderer.renderFragment("widgets", "folderTree", vars);
    }
}
