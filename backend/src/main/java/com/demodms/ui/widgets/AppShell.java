package com.demodms.ui.widgets;

import com.demodms.ui.engine.ThymeleafRenderer;
import com.demodms.ui.engine.Widget;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

public class AppShell extends Widget {

    private final ThymeleafRenderer renderer;
    
    @Getter
    private String activeView = "dashboard";
    
    @Getter @Setter
    private Widget mainView;

    public AppShell(String id, ThymeleafRenderer renderer) {
        super(id);
        this.renderer = renderer;
    }

    public void setActiveView(String viewName, Widget viewWidget) {
        this.activeView = viewName;
        this.mainView = viewWidget;
        
        // Register the main view in the session
        if (uiSession != null && mainView != null) {
            uiSession.registerWidget(mainView);
        }
        markDirty();
    }

    @Override
    public void handleEvent(String eventType, Map<String, Object> payload) {
        if ("click".equals(eventType)) {
            String widgetId = (String) payload.get("widgetId");
            if ("nav-dashboard".equals(widgetId)) {
                // Hier müsste eigentlich die View Factory aufgerufen werden, 
                // aber für das Demo rufen wir einen Callback auf oder die UiSession regelt es.
                // Wir feuern ein spezielles Event, das UiEngineWebSocketHandler abfängt,
                // oder wir halten die Views als Referenz.
            }
        }
    }

    @Override
    public String render() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("id", getId());
        vars.put("activeView", activeView);
        vars.put("mainView", mainView);
        return renderer.renderFragment("widgets", "appShell", vars);
    }
}
