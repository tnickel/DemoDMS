package com.demodms.ui.engine;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

public abstract class Widget {

    @Getter
    private final String id;
    
    @Setter @Getter
    protected UiSession uiSession;
    
    @Getter @Setter
    private boolean dirty = true; // Neu erstellte Widgets sind "dirty" und müssen gerendert werden

    public Widget(String id) {
        this.id = id;
    }

    /**
     * Wird aufgerufen, wenn ein Event vom Client für dieses Widget eintrifft.
     */
    public abstract void handleEvent(String eventType, Map<String, Object> payload);

    /**
     * Rendert das Widget als HTML-String (meist via Thymeleaf).
     */
    public abstract String render();

    public void markDirty() {
        this.dirty = true;
    }
}
